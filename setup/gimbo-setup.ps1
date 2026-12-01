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
    [switch]$Auto
)
$ErrorActionPreference = 'Stop'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$Repo = 'Hiarni/Gimbo-Launcher'
$Pkg = 'dev.hiarni.gimbo.launcher'
$BridgePkg = 'dev.hiarni.gimbo.bridge'

function Say($t) { Write-Host $t }
function Ok($t) { Write-Host "  [OK] $t" -ForegroundColor Green }
function Warn($t) { Write-Host "  [!]  $t" -ForegroundColor Yellow }
function Fail($t) { Write-Host "  [X]  $t" -ForegroundColor Red; exit 1 }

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
    if (-not $Auto -and $Ip) {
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

$adbExe = Find-Adb
function A { & $adbExe -s $script:Target @args 2>&1 | ForEach-Object { "$_" } }
function Sh($c) { (A shell $c) -join "`n" }

# ===== Ohne IP: Geräte im Heimnetz selbst finden und alles einrichten =====
# Sucht im eigenen Netz (/24) nach offenem ADB-Port 5555, fragt jedes Gerät, was es ist, und ruft sich dann je Gerät
# selbst auf: Fire TV (Stick, Cube, Fire-TV-Fernseher) bekommt Gimbo, ein Android-TV-Fernseher die Home-Brücke.
function Find-Devices {
    $nets = @(Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
        Where-Object { $_.IPAddress -notmatch '^(127\.|169\.254\.)' -and $_.PrefixLength -ge 16 } |
        ForEach-Object { ($_.IPAddress -split '\.')[0..2] -join '.' } | Select-Object -Unique)
    $hits = @()
    foreach ($net in $nets) {
        $tries = foreach ($i in 1..254) {
            $c = New-Object Net.Sockets.TcpClient
            [pscustomobject]@{ Ip = "$net.$i"; Client = $c; Task = $c.ConnectAsync("$net.$i", 5555) }
        }
        Start-Sleep -Milliseconds 1200
        foreach ($t in $tries) {
            if ($t.Task.Status -eq 'RanToCompletion' -and $t.Client.Connected) { $hits += $t.Ip }
            $t.Client.Dispose()
        }
    }
    return $hits
}

function Get-Kind($target) {
    $s = { param($c) ((& $adbExe -s $target shell $c 2>&1) -join "`n").Trim() }
    if ((& $s 'pm list packages com.amazon.tv.launcher') -match 'com\.amazon\.tv\.launcher') { return 'launcher' }
    if ((& $s 'getprop ro.product.manufacturer') -match '^Amazon') { return 'launcher' }
    if ((& $s 'pm list features') -match 'android\.software\.leanback') { return 'bridge' }
    return $null
}

if (-not $Ip) {
    Say ''
    Say 'Suche Fire TV und Fernseher im Heimnetz ... / Searching your home network ...'
    $found = @(Find-Devices)
    if (-not $found) {
        Warn 'Kein Gerät mit eingeschaltetem ADB-Debugging gefunden.'
        Say  '      Fire TV: Einstellungen > Mein Fire TV > Entwickleroptionen > ADB-Debugging an.'
        $Ip = Read-Host 'IP-Adresse von Hand (Einstellungen > Mein Fire TV > Info > Netzwerk) / device IP'
    } else {
        $plan = @()
        foreach ($ip in $found) {
            $t = "${ip}:5555"
            & $adbExe connect $t | Out-Null
            $warned = $false
            for ($i = 0; $i -lt 40; $i++) {
                $st = (& $adbExe -s $t get-state 2>&1) -join ''
                if ($st -match '^device') { break }
                if (-not $warned -and $st -match 'unauthorized') { Warn "$ip`: am Fernseher ""Zulassen"" wählen (Haken bei ""Immer zulassen"")."; $warned = $true }
                Start-Sleep 2
                & $adbExe connect $t | Out-Null
            }
            if (((& $adbExe -s $t get-state 2>&1) -join '') -notmatch '^device') { Warn "$ip`: keine Freigabe, übersprungen"; continue }
            $kind = Get-Kind $t
            $name = ((& $adbExe -s $t shell 'getprop ro.product.model' 2>&1) -join '').Trim()
            if ($kind) { $plan += [pscustomobject]@{ Ip = $ip; Kind = $kind; Name = $name } }
        }
        # Die Brücke nützt nur mit einem Fire TV (Stick) im Haus
        if (-not ($plan | Where-Object Kind -eq 'launcher')) { $plan = @($plan | Where-Object Kind -ne 'bridge') }
        if (-not $plan) { Fail 'Gefundene Geräte sind weder Fire TV noch Android-TV-Fernseher.' }
        Say ''
        Say 'Gefunden / found:'
        foreach ($p in $plan) { Say ("  {0,-16} {1,-24} {2}" -f $p.Ip, $p.Name, $(if ($p.Kind -eq 'launcher') { 'Gimbo Launcher' } else { 'Home-Brücke + Kachel „Fire TV Stick“' })) }
        Say ''
        $go = Read-Host 'Enter = alles einrichten, n = abbrechen / Enter = set up all'
        if ($go -match '^[nN]') { exit 0 }
        $self = $PSCommandPath
        # Erst die Fire TVs (dort antwortet dann Gimbo), danach die Fernseher mit der Brücke
        foreach ($p in @($plan | Where-Object Kind -eq 'launcher') + @($plan | Where-Object Kind -eq 'bridge')) {
            Say ''
            Say "===== $($p.Name) ($($p.Ip)) ====="
            $args2 = @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', $self, $p.Ip, '-Adb', $adbExe)
            if ($p.Kind -eq 'bridge') { $args2 += '-Bridge' }
            if ($Fast) { $args2 += '-Fast' }
            & powershell @args2
        }
        Say ''
        Ok 'Alles eingerichtet. / All set.'
        exit 0
    }
}
$script:Target = if ($Ip -match ':\d+$') { $Ip } else { "${Ip}:5555" }

Say ''
Say "Verbinde mit $script:Target ... (am Fernseher ggf. 'USB-Debugging zulassen' bestätigen)"
& $adbExe connect $script:Target | Out-Null
for ($i = 0; $i -lt 30; $i++) {
    $state = (& $adbExe -s $script:Target get-state 2>&1) -join ''
    if ($state -match '^device') { break }
    if ($i -eq 0 -and $state -match 'unauthorized') { Warn 'Bitte am Fernseher "Zulassen" wählen (Haken bei "Immer zulassen").' }
    Start-Sleep 2
    & $adbExe connect $script:Target | Out-Null
}
if (((& $adbExe -s $script:Target get-state 2>&1) -join '') -notmatch '^device') {
    Fail 'Keine Verbindung. ADB-Debugging am Gerät eingeschaltet? (Mein Fire TV > Entwickleroptionen)'
}
$sdk = [int]((Sh 'getprop ro.build.version.sdk').Trim())
$model = (Sh 'getprop ro.product.model').Trim()
$fireos = (Sh 'getprop ro.build.version.name').Trim()
if (-not $fireos) { $fireos = 'Android ' + (Sh 'getprop ro.build.version.release').Trim() }
Ok "$model · $fireos · API $sdk"
if ($sdk -lt 22) { Fail 'Zu alt: Gimbo braucht mindestens Fire OS 5 (Android 5.1).' }

# --- APK besorgen ---
function Get-ReleaseApk($prefix) {
    $rel = Invoke-RestMethod "https://api.github.com/repos/$Repo/releases/latest" -UseBasicParsing
    $asset = $rel.assets | Where-Object { $_.name -like "$prefix*.apk" } | Select-Object -First 1
    if (-not $asset) { Fail "Keine $prefix-APK im neuesten Release gefunden." }
    $out = Join-Path $env:TEMP $asset.name
    Say "Lade $($asset.name) ($($rel.tag_name)) ..."
    Invoke-WebRequest $asset.browser_download_url -OutFile $out -UseBasicParsing
    return $out
}

if ($Bridge) {
    # ===== Home-Brücke auf einem Android-TV-Fernseher =====
    if (-not $Apk) { $Apk = Get-ReleaseApk 'Gimbo-TV-Home-Bridge' }
    Say 'Installiere die Home-Brücke ...'
    $r = (A install -r $Apk) -join ' '
    if ($r -notmatch 'Success') { Fail "Installation fehlgeschlagen: $r" }
    Ok 'Installiert'
    Sh "pm grant $BridgePkg android.permission.READ_LOGS" | Out-Null
    $svc = "$BridgePkg/$BridgePkg.BridgeService"
    $cur = (Sh 'settings get secure enabled_accessibility_services').Trim()
    if ($cur -eq 'null' -or -not $cur) { $new = $svc } elseif ($cur -notmatch [regex]::Escape($svc)) { $new = "${cur}:$svc" } else { $new = $cur }
    Sh "settings put secure enabled_accessibility_services $new" | Out-Null
    Sh 'settings put secure accessibility_enabled 1' | Out-Null
    $logs = (Sh "dumpsys package $BridgePkg") -match 'READ_LOGS: granted=true|android\.permission\.READ_LOGS'
    if ($logs) { Ok 'Eingangserkennung (Protokoll lesen)' } else { Warn 'Eingangserkennung nicht freigegeben' }
    if ((Sh 'settings get secure enabled_accessibility_services') -match [regex]::Escape($svc)) { Ok 'Bedienungshilfe aktiv' } else { Warn 'Bedienungshilfe nicht aktiv' }
    # Kachel „Fire TV Stick“ für die Startseite des Fernsehers (schaltet direkt auf den Eingang des Sticks)
    $stickOk = $false
    try {
        $rel = Invoke-RestMethod "https://api.github.com/repos/$Repo/releases/latest" -UseBasicParsing
        $asset = $rel.assets | Where-Object { $_.name -like 'Gimbo-TV-Stick-Tile*.apk' } | Select-Object -First 1
        if ($asset) {
            $stickApk = Join-Path $env:TEMP $asset.name
            Invoke-WebRequest $asset.browser_download_url -OutFile $stickApk -UseBasicParsing
            $stickOk = ((A install -r $stickApk) -join ' ') -match 'Success'
        }
    } catch {}
    if ($stickOk) { Ok 'Kachel „Fire TV Stick“ installiert (lässt sich zu den Lieblings-Apps hinzufügen)' } else { Warn 'Kachel „Fire TV Stick“ nicht installiert' }
    Sh "am start -n $BridgePkg/.SettingsActivity" | Out-Null
    Say ''
    Say 'Fertig. Am Fernseher ist jetzt die Gimbo Home-Brücke offen: Eingang und Stick wählt sie meist selbst, sonst dort wählen; mit „Home an den Stick schicken“ testen.'
    exit 0
}

# ===== Gimbo Launcher auf dem Fire TV =====
if (-not $Apk) { $Apk = Get-ReleaseApk 'Gimbo-Launcher' }
Say 'Installiere Gimbo ...'
$r = (A install -r $Apk) -join ' '
if ($r -notmatch 'Success') { Fail "Installation fehlgeschlagen: $r" }
Ok 'Installiert'

Say 'Setze Freigaben ...'
Sh "pm grant $Pkg android.permission.READ_LOGS" | Out-Null                         # Home-Taste erkennen
if ($sdk -ge 23) { Sh "appops set $Pkg SYSTEM_ALERT_WINDOW allow" | Out-Null }      # Einblendung über der Amazon-Startseite
Sh "appops set $Pkg GET_USAGE_STATS allow" | Out-Null                              # "Zuletzt genutzt"
if ($sdk -ge 26) { Sh "appops set $Pkg REQUEST_INSTALL_PACKAGES allow" | Out-Null } # Updates aus der App
else { Sh 'settings put secure install_non_market_apps 1' | Out-Null }             # dasselbe bis Fire OS 6
if ($sdk -ge 30) { Sh "appops set $Pkg MANAGE_EXTERNAL_STORAGE allow" | Out-Null }  # Sicherung nach Neuinstallation (Fire OS 8)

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
if ((Sh "dumpsys package $Pkg") -match 'READ_LOGS: granted=true|android\.permission\.READ_LOGS') { Ok 'Home-Taste (Protokoll lesen)' } else { Warn 'Home-Taste: Freigabe fehlt' }
function Op($op, $label) {
    $o = Sh "appops get $Pkg $op"
    if ($o -match 'allow') { Ok $label } else { Warn "$label`: $o" }
}
if ($sdk -ge 23) { Op 'SYSTEM_ALERT_WINDOW' 'Einblendung nach Home' }
if ((Sh 'appops help') -match 'appops|usage') { Op 'GET_USAGE_STATS' 'Zuletzt genutzt' } else { Warn 'Zuletzt genutzt: auf diesem Fire OS nicht freigebbar' }
if ($sdk -ge 26) { Op 'REQUEST_INSTALL_PACKAGES' 'Updates aus der App' }
if ($sdk -ge 30) { Op 'MANAGE_EXTERNAL_STORAGE' 'Sicherung nach Neuinstallation' }
Say ''
Say 'Fertig: Die Home-Taste öffnet jetzt den Gimbo Launcher. Updates holt er sich künftig selbst.'
