<#
  Gimbo Launcher – Einrichtung per ADB in einem Schritt (Windows)
  Gimbo Launcher – one-step setup via ADB (Windows)

  Aufruf / usage:
    Doppelklick auf Gimbo-Einrichtung.cmd                                  # alles automatisch (sucht die Geräte selbst)
    powershell -ExecutionPolicy Bypass -File gimbo-setup.ps1               # ebenso: ohne IP sucht das Skript im Heimnetz
    powershell -ExecutionPolicy Bypass -File gimbo-setup.ps1 <IP des Fire TV>
    powershell -ExecutionPolicy Bypass -File gimbo-setup.ps1 <IP> -Fast          # dazu System-Animationen halbieren
    powershell -ExecutionPolicy Bypass -File gimbo-setup.ps1 <IP> -Apk C:\pfad\Gimbo-Launcher.apk
    powershell -ExecutionPolicy Bypass -File gimbo-setup.ps1 <IP des Fernsehers> -Bridge   # Home-Brücke (Android-TV-Fernseher)

  Macht: verbinden, neueste APK von GitHub laden und installieren, alle Freigaben passend zur Fire-OS-Version setzen,
  vorab kompilieren, Gimbo starten und am Ende alles prüfen. Kann beliebig oft laufen (auch für Updates).
#>
param(
    [Parameter(Position = 0)][string]$Ip,
    [string]$Apk,
    [switch]$Bridge,
    [switch]$Fast,
    [string]$Adb,
    [switch]$Quiet   # Aufruf aus der Gerätesuche: Schlusssatz nur einmal ganz am Ende
)
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'   # Fortschrittsbalken macht Downloads in PowerShell 5.1 sehr langsam
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$Repo = 'Hiarni/Gimbo-Launcher'
$Pkg = 'dev.hiarni.gimbo.launcher'
$BridgePkg = 'dev.hiarni.gimbo.bridge'

function Say($t) { Write-Host $t }
function Ok($t) { Write-Host "  [OK] $t" -ForegroundColor Green }
function Warn($t) { Write-Host "  [!]  $t" -ForegroundColor Yellow }
# Freigeben übernimmt der finally-Block am Ende (läuft auch bei exit und Strg+C)
function Fail($t) {
    Write-Host "  [X]  $t" -ForegroundColor Red
    exit 1
}
# Jede hergestellte ADB-Verbindung; am Ende wieder getrennt, auch bei Abbruch. Fire OS erlaubt nur eine, sonst wäre der
# Fire TV für Handy-App oder neuen Versuch blockiert, bis der PC neu startet.
$script:Connected = New-Object System.Collections.ArrayList
function Connect-Adb($t) { if (-not $script:Connected.Contains($t)) { [void]$script:Connected.Add($t) }; AdbRun connect $t | Out-Null }

# --- ADB finden (oder auf Wunsch die offiziellen Platform-Tools von Google laden) ---
function Find-Adb {
    if ($Adb -and (Test-Path $Adb)) { return $Adb }
    $cmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $local = Join-Path $PSScriptRoot 'platform-tools\adb.exe'
    if (Test-Path $local) { return $local }
    foreach ($p in @("$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe", "$env:USERPROFILE\platform-tools\adb.exe")) {
        if (Test-Path $p) { return $p }
    }
    Say 'ADB wurde nicht gefunden. / ADB not found.'
    if ($Ip) {
        $a = Read-Host 'Offizielle Platform-Tools von Google laden (ca. 7 MB)? / Download Google platform-tools? [j/N]'
        if ($a -notmatch '^[jJyY]') { Fail 'Ohne ADB geht es nicht: https://developer.android.com/tools/releases/platform-tools' }
    } else {
        Say 'Lade die offiziellen Platform-Tools von Google (ca. 7 MB) ...'
    }
    $zip = Join-Path $env:TEMP 'platform-tools.zip'
    Invoke-WebRequest 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip' -OutFile $zip -UseBasicParsing
    Expand-Archive $zip -DestinationPath $PSScriptRoot -Force
    Remove-Item $zip
    return $local
}

# Alles Weitere in try/finally: trap fängt nur Fehler, finally läuft auch bei Strg+C
try {
$adbExe = Find-Adb
if (-not $adbExe -or -not (Test-Path $adbExe)) { Fail 'ADB konnte nicht geladen werden.' }
# adb schreibt Meldungen wie "device unauthorized" nach stderr; mit 'Stop' würde PowerShell daran abbrechen
function AdbRun { $ErrorActionPreference = 'Continue'; & $adbExe @args 2>&1 | ForEach-Object { "$_" } }
function A { AdbRun -s $script:Target @args }
function Sh($c) { (A shell $c) -join "`n" }

# ===== Ohne IP: Geräte im Heimnetz selbst finden und alles einrichten =====
# Sucht im eigenen Netz (/24) nach offenem ADB-Port 5555, fragt jedes Gerät, was es ist, und ruft sich dann je Gerät
# selbst auf: Fire TV (Stick, Cube, Fire-TV-Fernseher) bekommt Gimbo, ein Android-TV-Fernseher die Home-Brücke.
function Find-Devices {
    if (Get-Command Get-NetIPAddress -ErrorAction SilentlyContinue) {
        $ips = @(Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue | ForEach-Object { $_.IPAddress })
    } else {
        $ips = @(ipconfig | Select-String -Pattern '(\d+\.){3}\d+' -AllMatches | ForEach-Object { $_.Matches.Value } | Where-Object { $_ -notmatch '^255\.' })
    }
    $nets = @($ips | Where-Object { $_ -notmatch '^(127\.|169\.254\.|0\.)' } |
        ForEach-Object { ($_ -split '\.')[0..2] -join '.' } | Select-Object -Unique)
    $hits = @()
    foreach ($net in $nets) {
        $tries = foreach ($i in 1..254) {
            $c = New-Object Net.Sockets.TcpClient
            [pscustomobject]@{ Ip = "$net.$i"; Client = $c; Task = $c.ConnectAsync("$net.$i", 5555) }
        }
        Start-Sleep -Milliseconds 1200
        foreach ($t in $tries) {
            if ($t.Task.Status -eq 'RanToCompletion' -and $t.Client.Connected) { $hits += $t.Ip }
            $t.Client.Close()
        }
    }
    return $hits
}

function Get-Kind($target) {
    $s = { param($c) ((AdbRun -s $target shell $c) -join "`n").Trim() }
    if ((& $s 'pm list packages com.amazon.tv.launcher') -match 'com\.amazon\.tv\.launcher') { return 'launcher' }
    if ((& $s 'getprop ro.product.manufacturer') -match '^Amazon') { return 'launcher' }
    # Brücke nur für Fernseher mit HDMI-Eingängen (nicht für Streaming-Boxen wie Shield oder Chromecast)
    if ((& $s 'pm list features') -match 'android\.software\.leanback' -and (& $s 'dumpsys tv_input') -match '(?i)hdmi') { return 'bridge' }
    return $null
}

if (-not $Ip) {
    Say ''
    Say 'Suche Fire TV und Fernseher im Heimnetz ... / Searching your home network ...'
    $found = @(Find-Devices)
    if (-not $found) {
        # Nicht gleich nach der IP fragen: meist ist ADB noch aus. Anleitung zeigen und von selbst weitersuchen.
        Say ''
        Warn 'Noch kein Fire TV gefunden. / No Fire TV found yet.'
        Say  '      1. Fire TV und PC im selben WLAN bzw. Heimnetz?'
        Say  '      2. Am Fire TV: Einstellungen > Mein Fire TV > Entwickleroptionen > ADB-Debugging an.'
        Say  '         Keine Entwickleroptionen? Unter "Info" 7x auf den Gerätenamen drücken.'
        Say  '      3. Router: WLAN-Geräte dürfen untereinander kommunizieren (FRITZ!Box: WLAN > Sicherheit).'
        Say  '      Ich suche alle paar Sekunden weiter - Fenster einfach offen lassen. / Still searching ...'
        $until = (Get-Date).AddMinutes(5)
        while (-not $found -and (Get-Date) -lt $until) { Start-Sleep 3; $found = @(Find-Devices) }
        if ($found) { Ok 'Gefunden! / Found!' }
        else { $Ip = Read-Host 'Immer noch nichts. IP-Adresse des Fire TV (Mein Fire TV > Info > Netzwerk) / device IP' }
    }
    if ($found) {
        $plan = @()
        foreach ($ip in $found) {
            $t = "${ip}:5555"
            Connect-Adb $t
            $warned = $false
            for ($i = 0; $i -lt 40; $i++) {
                $st = (AdbRun -s $t get-state) -join ''
                if ($st -match '^device') { break }
                if ($st -match 'unauthori[sz]ed|authoriz') {
                    if (-not $warned) { Warn "$ip`: Am Fernseher Haken bei ""Immer zulassen"" setzen und ""OK"" wählen."; $warned = $true }
                } elseif ($i -ge 2) { break }   # kein Android-Gerät (z. B. NAS) oder aus: nicht 80 s warten
                Start-Sleep 2
                Connect-Adb $t
            }
            if (((AdbRun -s $t get-state) -join '') -notmatch '^device') { AdbRun disconnect $t | Out-Null; Warn "$ip`: keine Freigabe, übersprungen"; continue }
            $kind = Get-Kind $t
            $name = ((AdbRun -s $t shell 'getprop ro.product.model') -join '').Trim()
            if ($kind) { $plan += [pscustomobject]@{ Ip = $ip; Kind = $kind; Name = $name } }
            else { AdbRun disconnect $t | Out-Null }   # weder Fire TV noch Fernseher: Verbindung nicht offen lassen
        }
        # Die Brücke nützt nur mit einem Fire TV (Stick) im Haus
        if (-not ($plan | Where-Object Kind -eq 'launcher')) {
            $plan | Where-Object Kind -eq 'bridge' | ForEach-Object { AdbRun disconnect "$($_.Ip):5555" | Out-Null }
            $plan = @($plan | Where-Object Kind -ne 'bridge')
        }
        if (-not $plan) { Fail 'Gefundene Geräte sind weder Fire TV noch Android-TV-Fernseher (oder "Zulassen" fehlte). Einfach erneut starten.' }
        Say ''
        Say 'Richte ein / setting up:'
        foreach ($p in $plan) { Say ("  {0,-16} {1,-24} {2}" -f $p.Ip, $p.Name, $(if ($p.Kind -eq 'launcher') { 'Gimbo Launcher' } else { 'Home-Brücke + Kachel „Fire TV Stick“' })) }
        $self = $PSCommandPath
        $failed = @()
        # Erst die Fire TVs (dort antwortet dann Gimbo), danach die Fernseher mit der Brücke
        foreach ($p in @($plan | Where-Object Kind -eq 'launcher') + @($plan | Where-Object Kind -eq 'bridge')) {
            Say ''
            Say "===== $($p.Name) ($($p.Ip)) ====="
            $args2 = @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', $self, $p.Ip, '-Adb', $adbExe, '-Quiet')
            if ($p.Kind -eq 'bridge') { $args2 += '-Bridge' }
            if ($Fast) { $args2 += '-Fast' }
            & powershell @args2
            if ($LASTEXITCODE -ne 0) { $failed += "$($p.Name) ($($p.Ip))" }
        }
        Say ''
        if ($failed) { Fail ("Nicht fertig: " + ($failed -join ', ') + ' - Meldungen oben ansehen und einfach erneut starten.') }
        Ok 'Alles eingerichtet. / All set.'
        Say ''
        Say 'Fertig! Drück am Fernseher die Home-Taste: Jetzt kommt Gimbo. / Done! Press Home on the TV.'
        exit 0
    }
}
$Ip = "$Ip".Trim()
if (-not $Ip) { Fail 'Keine IP-Adresse angegeben.' }
$script:Target = if ($Ip -match ':\d+$') { $Ip } else { "${Ip}:5555" }

Say ''
Say "Verbinde mit $script:Target ... (am Fernseher ggf. 'USB-Debugging zulassen' bestätigen)"
Connect-Adb $script:Target
$warned = $false
for ($i = 0; $i -lt 30; $i++) {
    $state = (AdbRun -s $script:Target get-state) -join ''
    if ($state -match '^device') { break }
    if (-not $warned -and $state -match 'unauthori[sz]ed|authoriz') { Warn 'Am Fernseher Haken bei "Immer zulassen" setzen und "OK" wählen.'; $warned = $true }
    Start-Sleep 2
    Connect-Adb $script:Target
}
if (((AdbRun -s $script:Target get-state) -join '') -notmatch '^device') {
    Fail 'Keine Verbindung. ADB-Debugging am Gerät an (Mein Fire TV > Entwickleroptionen) und am Fernseher "Zulassen" gewählt?'
}
$sdk = [int]((Sh 'getprop ro.build.version.sdk').Trim())
$model = (Sh 'getprop ro.product.model').Trim()
$fireos = (Sh 'getprop ro.build.version.name').Trim()
if (-not $fireos) { $fireos = 'Android ' + (Sh 'getprop ro.build.version.release').Trim() }
Ok "$model · $fireos · API $sdk"
if ($sdk -lt 22) { Fail 'Zu alt: Gimbo braucht mindestens Fire OS 5 (Android 5.1).' }

function Has-Logs($pkg) {
    $d = Sh "dumpsys package $pkg"
    if ($d -match 'READ_LOGS: granted=true') { return $true }
    return ($sdk -lt 23 -and $d -match '(?s)grantedPermissions:.*?android\.permission\.READ_LOGS')
}

# --- APK besorgen ---
# Öffentlicher Gimbo-Release-Schlüssel (ECDSA P-256), derselbe wie in Gimbo und der Handy-App. Nie austauschen.
$ReleaseKey = 'MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEY17IkfehibhVpfmGC4h0kt1b6QXaCzVynZzdr0Ibz7iSvvnkT+8VSGMuR5zUBccxXTsyIMCxtP+lw90BXVDVWg=='
$script:Notes = $null
$script:Signed = @()   # geladene Dateien mit gültiger Gimbo-Signatur: nur für sie darf eine alte Installation entfernt werden

# Release-Notizen über die GitHub-API: nur dort stehen die Gimbo-Signaturen (ein Abruf je Durchgang)
function Get-ReleaseNotes {
    if ($null -eq $script:Notes) {
        try { $script:Notes = [string](Invoke-RestMethod "https://api.github.com/repos/$Repo/releases/latest" -UseBasicParsing).body }
        catch { Fail "GitHub nicht erreichbar (Internet? Abruf-Limit, dann in einer Stunde erneut): $($_.Exception.Message)" }
    }
    return $script:Notes
}

# Am Ende der Notizen steht je Paket „<Name> <Signatur base64>“, signiert über „<Name>`n<sha256 klein>“ (sign-release.py am PC,
# Signatur als r||s). Windows prüft sie mit Bordmitteln (CNG): Schlüssel als ECCPUBLICBLOB „ECS1“, 32 Bytes, X, Y.
function Test-GimboSigned($file, $name) {
    $m = [regex]::Match((Get-ReleaseNotes), '(?m)^' + [regex]::Escape($name) + ' ([A-Za-z0-9+/]+={0,2})\s*$')
    if (-not $m.Success) { return $false }
    try {
        $sig = [Convert]::FromBase64String($m.Groups[1].Value)
        if ($sig.Length -ne 64) { return $false }
        $spki = [Convert]::FromBase64String($ReleaseKey)
        $blob = [byte[]](@(0x45, 0x43, 0x53, 0x31, 0x20, 0, 0, 0) + $spki[($spki.Length - 64)..($spki.Length - 1)])
        $ec = New-Object Security.Cryptography.ECDsaCng ([Security.Cryptography.CngKey]::Import($blob, [Security.Cryptography.CngKeyBlobFormat]::EccPublicBlob))
        $sha = (Get-FileHash $file -Algorithm SHA256).Hash.ToLowerInvariant()
        return $ec.VerifyData([Text.Encoding]::UTF8.GetBytes("$name`n$sha"), $sig, [Security.Cryptography.HashAlgorithmName]::SHA256)
    } catch { return $false }
}

# Die Dateien haben im neuesten Release feste Namen; installiert wird nur, was die Gimbo-Signatur trägt
function Get-ReleaseApk($name) {
    $notes = Get-ReleaseNotes
    $out = Join-Path $env:TEMP $name
    Say "Lade $name ..."
    try { Invoke-WebRequest "https://github.com/$Repo/releases/latest/download/$name" -OutFile $out -UseBasicParsing }
    catch { Fail "$name nicht geladen (Internet?): $($_.Exception.Message)" }
    if (-not (Test-GimboSigned $out $name)) {
        Remove-Item $out -ErrorAction SilentlyContinue
        Fail "$name trägt keine gültige Gimbo-Signatur und wird nicht installiert."
    }
    $script:Signed += $out
    return $out
}

# Seit 2.1.0 neuer Signierschlüssel: eine ältere Installation lässt sich nicht überschreiben, nur entfernen und neu installieren.
# Gimbo selbst nur mit frischer Sicherung (Einstellungen, Kacheln); die stellt Gimbo beim ersten Start von selbst wieder her.
# Sicherung jünger als ein Tag? Fire OS 5/6 kennt kein find -mmin; ohne stat (altes Fire OS 5) zählt die Datei allein
# shortcut: ohne stat wird auch eine alte Sicherung genommen, erst ändern, wenn das bei Fire OS 5 stört
# IFS leer: PowerShell 5.1 entfernt die Anführungszeichen um $f, so zerfällt „Sicherung (1).json“ trotzdem nicht
$BackupCheck = 'IFS=; for f in /sdcard/Download/Gimbo-Launcher-Sicherung*.json; do [ -f "$f" ] || continue; t=$(stat -c %Y "$f" 2>/dev/null) || { echo ok; break; }; [ $(( $(date +%s) - t )) -lt 86400 ] && echo ok; done'
function Install-Apk($apk, $pkg, [switch]$NeedsBackup) {
    $r = (A install -r $apk) -join ' '
    if ($r -notmatch 'INSTALL_FAILED_UPDATE_INCOMPATIBLE') { return $r }
    # Eine eigene Datei (-Apk) ohne Gimbo-Signatur ersetzt nie eine vorhandene Installation
    if ($script:Signed -notcontains $apk) { Fail "$pkg ist mit einem anderen Schlüssel installiert. Ohne -Apk erneut starten (lädt die signierte Version)." }
    if ($NeedsBackup -and -not (Sh $BackupCheck).Trim()) {
        Fail 'Gimbo ist noch mit dem alten Schlüssel installiert und muss einmal neu installiert werden. Erst am Fernseher in Gimbo: Zahnrad > System > Einstellungen sichern, dann diese Einrichtung erneut starten.'
    }
    Warn "Neuer Signierschlüssel: $pkg wird einmal entfernt und neu installiert"
    A uninstall $pkg | Out-Null
    return (A install -r $apk) -join ' '
}

if ($Bridge) {
    # ===== Home-Brücke auf einem Android-TV-Fernseher =====
    if (-not $Apk) { $Apk = Get-ReleaseApk 'Gimbo-TV-Home-Bridge.apk' }
    Say 'Installiere die Home-Brücke ...'
    $r = Install-Apk $Apk $BridgePkg
    if ($r -notmatch 'Success') { Fail "Installation fehlgeschlagen: $r" }
    Ok 'Installiert'
    Sh "pm grant $BridgePkg android.permission.READ_LOGS" | Out-Null
    $svc = "$BridgePkg/$BridgePkg.BridgeService"
    $cur = (Sh 'settings get secure enabled_accessibility_services').Trim()
    if ($cur -eq 'null' -or -not $cur) { $new = $svc } elseif ($cur -notmatch [regex]::Escape($svc)) { $new = "${cur}:$svc" } else { $new = $cur }
    Sh "settings put secure enabled_accessibility_services '$new'" | Out-Null
    Sh 'settings put secure accessibility_enabled 1' | Out-Null
    if (Has-Logs $BridgePkg) { Ok 'Eingangserkennung (Protokoll lesen)' } else { Warn 'Eingangserkennung nicht freigegeben' }
    if ((Sh 'settings get secure enabled_accessibility_services') -match [regex]::Escape($svc)) { Ok 'Bedienungshilfe aktiv' } else { Warn 'Bedienungshilfe nicht aktiv' }
    # Kachel „Fire TV Stick“ für die Startseite des Fernsehers (schaltet direkt auf den Eingang des Sticks)
    $stickOk = $false
    try {
        $stickApk = Join-Path $env:TEMP 'Gimbo-TV-Stick-Tile.apk'
        Invoke-WebRequest "https://github.com/$Repo/releases/latest/download/Gimbo-TV-Stick-Tile.apk" -OutFile $stickApk -UseBasicParsing
        if (Test-GimboSigned $stickApk 'Gimbo-TV-Stick-Tile.apk') {
            $script:Signed += $stickApk
            $stickOk = (Install-Apk $stickApk 'dev.hiarni.gimbo.stick') -match 'Success'
        }
    } catch {}
    if ($stickOk) { Ok 'Kachel „Fire TV Stick“ installiert (lässt sich zu den Lieblings-Apps hinzufügen)' } else { Warn 'Kachel „Fire TV Stick“ nicht installiert' }
    Sh "am start -n $BridgePkg/.SettingsActivity" | Out-Null
    AdbRun disconnect $script:Target | Out-Null   # Fire OS und manche Fernseher erlauben nur eine ADB-Verbindung
    Say ''
    Say 'Fertig. Am Fernseher ist jetzt die Gimbo Home-Brücke offen: Eingang und Stick wählt sie meist selbst, sonst dort wählen; mit „Home an den Stick schicken“ testen.'
    exit 0
}

# ===== Gimbo Launcher auf dem Fire TV =====
if (-not $Apk) { $Apk = Get-ReleaseApk 'Gimbo-Launcher.apk' }
Say 'Installiere Gimbo ...'
$r = Install-Apk $Apk $Pkg -NeedsBackup
if ($r -notmatch 'Success') { Fail "Installation fehlgeschlagen: $r" }
Ok 'Installiert'

Say 'Setze Freigaben ...'
Sh "pm grant $Pkg android.permission.READ_LOGS" | Out-Null                         # Home-Taste erkennen
if ($sdk -ge 23) { Sh "appops set $Pkg SYSTEM_ALERT_WINDOW allow" | Out-Null }      # Einblendung über der Amazon-Startseite
Sh "appops set $Pkg GET_USAGE_STATS allow" | Out-Null                              # "Zuletzt genutzt"
Sh "pm grant $Pkg android.permission.WRITE_SECURE_SETTINGS" | Out-Null             # Gimbo als Bildschirmschoner von Fire OS
if ($sdk -ge 26) { Sh "appops set $Pkg REQUEST_INSTALL_PACKAGES allow" | Out-Null } # Updates aus der App
else { Sh 'settings put secure install_non_market_apps 1' | Out-Null }             # dasselbe bis Fire OS 6
if ($sdk -ge 30) { Sh "appops set $Pkg MANAGE_EXTERNAL_STORAGE allow" | Out-Null }  # Sicherung nach Neuinstallation (Fire OS 8)
elseif ($sdk -ge 23) { Sh "pm grant $Pkg android.permission.READ_EXTERNAL_STORAGE" | Out-Null }  # dasselbe bis Fire OS 7

if ($sdk -ge 24) {
    Say 'Kompiliere vorab (schnellerer Start, dauert etwas) ...'
    Sh "cmd package compile -m speed -f $Pkg" | Out-Null
}
if ($Fast) {
    foreach ($k in 'window_animation_scale', 'transition_animation_scale', 'animator_duration_scale') { Sh "settings put global $k 0.5" | Out-Null }
    Ok 'System-Animationen halbiert (zurück: gleiche Befehle mit 1)'
}
Sh "am force-stop $Pkg" | Out-Null
Sh "am start -n $Pkg/.MainActivity" | Out-Null

Say ''
Say 'Prüfung:'
$v = (Sh "dumpsys package $Pkg | grep versionName").Trim() -replace 'versionName=', ''
Ok "Gimbo $v"
# Ab Android 6 als "READ_LOGS: granted=true", davor in der Liste "grantedPermissions"
if (Has-Logs $Pkg) { Ok 'Home-Taste (Protokoll lesen)' } else { Warn 'Home-Taste: Freigabe fehlt' }
function Op($op, $label) {
    $o = Sh "appops get $Pkg $op"
    if ($o -match 'allow') { Ok $label } else { Warn "$label`: $o" }
}
if ($sdk -ge 23) { Op 'SYSTEM_ALERT_WINDOW' 'Einblendung nach Home' }
$help = Sh 'appops help'
if ($help -match '(?i)usage|appops' -and $help -notmatch '(?i)not found|inaccessible') { Op 'GET_USAGE_STATS' 'Zuletzt genutzt' } else { Warn 'Zuletzt genutzt: auf diesem Fire OS nicht freigebbar' }
if ($sdk -ge 26) { Op 'REQUEST_INSTALL_PACKAGES' 'Updates aus der App' }
if ($sdk -ge 30) { Op 'MANAGE_EXTERNAL_STORAGE' 'Sicherung nach Neuinstallation' }
if ($sdk -ge 30) {
    if ((Sh "dumpsys package $Pkg") -match 'WRITE_SECURE_SETTINGS: granted=true') { Ok 'Ruhemodus als Bildschirmschoner' } else { Warn 'Ruhemodus als Bildschirmschoner: Freigabe fehlt' }
}
AdbRun disconnect $script:Target | Out-Null   # Fire OS erlaubt nur eine ADB-Verbindung (z. B. später für die Handy-App)
Say ''
if (-not $Quiet) { Say 'Fertig! Drück am Fernseher die Home-Taste: Jetzt kommt Gimbo. Updates holt er sich künftig selbst.' }
} catch {
    # Unerwarteter Abbruch (z. B. kein Internet): Meldung zeigen
    Write-Host "  [X]  $_" -ForegroundColor Red
    exit 1
} finally {
    foreach ($c in $script:Connected) { try { AdbRun disconnect $c | Out-Null } catch {} }
}
