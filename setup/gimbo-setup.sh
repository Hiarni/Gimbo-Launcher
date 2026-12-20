#!/usr/bin/env bash
# Gimbo Launcher – Einrichtung per ADB in einem Schritt (macOS/Linux, auch Git Bash)
# Gimbo Launcher – one-step setup via ADB (macOS/Linux, Git Bash too)
#
#   bash gimbo-setup.sh                                ohne IP: Geräte im Heimnetz suchen und alles einrichten
#   bash gimbo-setup.sh <IP des Fire TV>               Gimbo einrichten oder aktualisieren
#   bash gimbo-setup.sh <IP> --fast                    dazu System-Animationen halbieren
#   bash gimbo-setup.sh <IP> --apk pfad/zur.apk        eigene APK statt der neuesten von GitHub
#   bash gimbo-setup.sh <IP des Fernsehers> --bridge   Home-Brücke auf einem Android-TV-Fernseher
#
# Direkt aus dem Netz: curl -fsSL https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.sh | bash -s <IP>
main() {
set -u
REPO=Hiarni/Gimbo-Launcher
PKG=dev.hiarni.gimbo.launcher
BRIDGE=dev.hiarni.gimbo.bridge
IP=""; APK=""; MODE=launcher; FAST=0; QUIET=0
while [ $# -gt 0 ]; do
  case "$1" in
    --apk) APK="${2:-}"; shift ;;
    --bridge) MODE=bridge ;;
    --fast) FAST=1 ;;
    --quiet) QUIET=1 ;;   # Aufruf aus der Gerätesuche: Schlusssatz nur einmal ganz am Ende
    *) IP="$1" ;;
  esac
  shift
done
ok()   { printf '  \033[32m[OK]\033[0m %s\n' "$*"; }
warn() { printf '  \033[33m[!]\033[0m  %s\n' "$*"; }
# Bei Fehlern die Verbindung freigeben: Fire OS erlaubt nur eine ADB-Verbindung
fail() { printf '  \033[31m[X]\033[0m  %s\n' "$*"; [ -n "${T:-}" ] && [ -n "${ADB:-}" ] && "$ADB" disconnect "$T" >/dev/null 2>&1; exit 1; }
# Strg+C: die genannten Verbindungen freigeben und wirklich am Signal enden. Nur so bricht auch ein wartender
# Gerätesuch-Lauf ab, statt mit dem nächsten Gerät weiterzumachen (bash setzt ihn sonst nach exit 130 fort).
quit_on() { for c in $1; do "$ADB" disconnect "$c" >/dev/null 2>&1; done; trap - INT TERM; kill -"$2" $$; }

ADB=${ADB:-$(command -v adb || true)}
[ -z "$ADB" ] && [ -x "$HOME/platform-tools/adb" ] && ADB="$HOME/platform-tools/adb"
if [ -z "$ADB" ]; then
  echo "ADB wurde nicht gefunden. / ADB not found."
  if [ -n "$IP" ]; then
    a=""; read -r -p "Offizielle Platform-Tools von Google nach ~/platform-tools laden (ca. 7 MB)? [j/N] " a < /dev/tty
    case "$a" in [jJyY]*) ;; *) fail "Ohne ADB geht es nicht: https://developer.android.com/tools/releases/platform-tools" ;; esac
  else
    echo "Lade die offiziellen Platform-Tools von Google (ca. 7 MB) ..."
  fi
  case "$(uname -s)" in Darwin) os=darwin ;; Linux) os=linux ;; *) os=windows ;; esac
  ptz=$(mktemp 2>/dev/null || echo "/tmp/pt-$$.zip")
  curl -fsSL "https://dl.google.com/android/repository/platform-tools-latest-$os.zip" -o "$ptz" && unzip -qo "$ptz" -d "$HOME"; rm -f "$ptz"
  ADB="$HOME/platform-tools/adb"
  [ -x "$ADB" ] || [ -x "$ADB.exe" ] || fail "ADB konnte nicht geladen werden (curl und unzip nötig): https://developer.android.com/tools/releases/platform-tools"
fi
TMPD=$(mktemp -d 2>/dev/null || echo /tmp)

# ===== Ohne IP: Geräte im Heimnetz selbst finden und alles einrichten =====
# Sucht im eigenen Netz (/24) nach offenem ADB-Port 5555, fragt jedes Gerät, was es ist, und ruft sich dann je Gerät
# selbst auf: Fire TV bekommt Gimbo, ein Android-TV-Fernseher die Home-Brücke.
local_nets() {
  {
    { ifconfig 2>/dev/null || ip -4 addr 2>/dev/null; } | grep -oE 'inet (addr:)?([0-9]+\.){3}[0-9]+'
    ipconfig 2>/dev/null | grep -oE 'IPv4[^:]*: *([0-9]+\.){3}[0-9]+'   # Git Bash unter Windows
  } | grep -oE '([0-9]+\.){3}[0-9]+' | grep -vE '^(127\.|169\.254\.|0\.)' | sed -E 's/\.[0-9]+$//' | sort -u
}
port_open() {
  # macOS-nc begrenzt den Verbindungsaufbau nur mit -G
  if command -v nc >/dev/null 2>&1 && [ "$(uname -s)" = Darwin ]; then nc -z -G 1 -w 1 "$1" 5555 >/dev/null 2>&1
  elif command -v nc >/dev/null 2>&1; then nc -z -w 1 "$1" 5555 >/dev/null 2>&1
  elif command -v timeout >/dev/null 2>&1; then timeout 1 bash -c "exec 3<>/dev/tcp/$1/5555" >/dev/null 2>&1
  else (exec 3<>"/dev/tcp/$1/5555") >/dev/null 2>&1; fi
}
if [ -z "$IP" ]; then
  echo; echo "Suche Fire TV und Fernseher im Heimnetz ... / Searching your home network ..."
  scan() { for net in $(local_nets); do for i in $(seq 1 254); do (port_open "$net.$i" && echo "$net.$i") & done; done; wait; }
  HITS=$(scan)
  if [ -z "$HITS" ]; then
    # Nicht gleich nach der IP fragen: meist ist ADB noch aus. Anleitung zeigen und von selbst weitersuchen.
    echo; warn "Noch kein Fire TV gefunden. / No Fire TV found yet."
    echo "      1. Fire TV und Computer im selben WLAN bzw. Heimnetz?"
    echo "      2. Am Fire TV: Einstellungen > Mein Fire TV > Entwickleroptionen > ADB-Debugging an."
    echo "         Keine Entwickleroptionen? Unter \"Info\" 7x auf den Gerätenamen drücken."
    echo "      3. Router: WLAN-Geräte dürfen untereinander kommunizieren (FRITZ!Box: WLAN > Sicherheit)."
    echo "      Ich suche alle paar Sekunden weiter - Fenster einfach offen lassen. / Still searching ..."
    end=$(( $(date +%s) + 300 ))
    while [ -z "$HITS" ] && [ "$(date +%s)" -lt "$end" ]; do sleep 3; HITS=$(scan); done
    if [ -n "$HITS" ]; then ok "Gefunden! / Found!"
    else read -r -p "Immer noch nichts. IP-Adresse des Fire TV (Mein Fire TV > Info > Netzwerk) / device IP: " IP < /dev/tty; fi
  fi
  if [ -n "$HITS" ]; then
    LAUNCH=""; BRIDGES=""; CONN=""
    trap 'quit_on "$CONN" INT' INT; trap 'quit_on "$CONN" TERM' TERM
    for h in $HITS; do
      t="$h:5555"; CONN="$CONN $t"; "$ADB" connect "$t" >/dev/null 2>&1 </dev/null; warned=0
      for i in $(seq 1 40); do
        st=$("$ADB" -s "$t" get-state 2>&1 </dev/null | tr -d '\r'); [ "$st" = device ] && break
        if echo "$st" | grep -qiE 'unauthori[sz]ed|authoriz'; then
          [ $warned = 0 ] && { warn "$h: Am Fernseher Haken bei \"Immer zulassen\" setzen und \"OK\" wählen."; warned=1; }
        elif [ "$i" -ge 3 ]; then break   # kein Android-Gerät (z. B. NAS) oder aus: nicht 80 s warten
        fi
        sleep 2; "$ADB" connect "$t" >/dev/null 2>&1 </dev/null
      done
      [ "$("$ADB" -s "$t" get-state 2>&1 </dev/null | tr -d '\r')" = device ] || { "$ADB" disconnect "$t" >/dev/null 2>&1; warn "$h: keine Freigabe, übersprungen"; continue; }
      name=$("$ADB" -s "$t" shell getprop ro.product.model 2>/dev/null </dev/null | tr -d '\r')
      if "$ADB" -s "$t" shell pm list packages com.amazon.tv.launcher 2>/dev/null </dev/null | grep -q com.amazon.tv.launcher \
        || "$ADB" -s "$t" shell getprop ro.product.manufacturer 2>/dev/null </dev/null | grep -q '^Amazon'; then
        LAUNCH="$LAUNCH $h"; printf '  %-16s %-24s Gimbo Launcher\n' "$h" "$name"
      # Brücke nur für Fernseher mit HDMI-Eingängen (nicht für Streaming-Boxen wie Shield oder Chromecast)
      elif "$ADB" -s "$t" shell pm list features 2>/dev/null </dev/null | grep -q android.software.leanback \
        && "$ADB" -s "$t" shell dumpsys tv_input 2>/dev/null </dev/null | grep -qi hdmi; then
        BRIDGES="$BRIDGES $h"; printf '  %-16s %-24s Home-Brücke + Kachel „Fire TV Stick“\n' "$h" "$name"
      else
        "$ADB" disconnect "$t" >/dev/null 2>&1   # weder Fire TV noch Fernseher: Verbindung nicht offen lassen
      fi
    done
    # Die Brücke nützt nur mit einem Fire TV (Stick) im Haus
    if [ -z "$LAUNCH" ]; then for h in $BRIDGES; do "$ADB" disconnect "$h:5555" >/dev/null 2>&1; done; BRIDGES=""; fi
    [ -z "$LAUNCH$BRIDGES" ] && fail "Gefundene Geräte sind weder Fire TV noch Android-TV-Fernseher (oder \"Zulassen\" fehlte). Einfach erneut starten."
    SELF="$0"; [ -f "$SELF" ] || { SELF="$TMPD/gimbo-setup.sh"; curl -fsSL "https://raw.githubusercontent.com/$REPO/main/setup/gimbo-setup.sh" -o "$SELF"; }
    EXTRA="--quiet"; [ "$FAST" = 1 ] && EXTRA="$EXTRA --fast"
    FAILED=""
    for h in $LAUNCH; do echo; echo "===== $h ====="; ADB="$ADB" bash "$SELF" "$h" $EXTRA </dev/null || FAILED="$FAILED $h"; done
    for h in $BRIDGES; do echo; echo "===== $h ====="; ADB="$ADB" bash "$SELF" "$h" --bridge --quiet </dev/null || FAILED="$FAILED $h"; done
    echo
    [ -n "$FAILED" ] && fail "Nicht fertig:$FAILED – Meldungen oben ansehen und einfach erneut starten."
    ok "Alles eingerichtet. / All set."
    echo; echo "Fertig! Drück am Fernseher die Home-Taste: Jetzt kommt Gimbo. / Done! Press Home on the TV."
    exit 0
  fi
fi
IP=$(printf '%s' "$IP" | tr -d ' \r')
[ -z "$IP" ] && fail "Keine IP-Adresse angegeben."
case "$IP" in *:*) T="$IP" ;; *) T="$IP:5555" ;; esac
A()  { "$ADB" -s "$T" "$@" 2>&1 </dev/null | tr -d '\r'; }
# Strg+C: Verbindung freigeben (Fire OS erlaubt nur eine ADB-Verbindung)
trap 'quit_on "$T" INT' INT; trap 'quit_on "$T" TERM' TERM
sh_() { A shell "$1"; }

echo
echo "Verbinde mit $T ... (am Fernseher ggf. 'USB-Debugging zulassen' bestätigen)"
"$ADB" connect "$T" >/dev/null 2>&1
warned=0
for i in $(seq 1 30); do
  st=$("$ADB" -s "$T" get-state 2>&1 </dev/null | tr -d '\r')
  [ "$st" = device ] && break
  if [ $warned = 0 ] && echo "$st" | grep -qiE 'unauthori[sz]ed|authoriz'; then warn 'Am Fernseher Haken bei "Immer zulassen" setzen und "OK" wählen.'; warned=1; fi
  sleep 2; "$ADB" connect "$T" >/dev/null 2>&1 </dev/null
done
[ "$("$ADB" -s "$T" get-state 2>&1 | tr -d '\r')" = device ] || fail "Keine Verbindung. ADB-Debugging am Gerät an (Mein Fire TV > Entwickleroptionen) und am Fernseher \"Zulassen\" gewählt?"
SDK=$(sh_ 'getprop ro.build.version.sdk')
MODEL=$(sh_ 'getprop ro.product.model')
FIREOS=$(sh_ 'getprop ro.build.version.name'); [ -z "$FIREOS" ] && FIREOS="Android $(sh_ 'getprop ro.build.version.release')"
ok "$MODEL · $FIREOS · API $SDK"
[ "$SDK" -lt 22 ] && fail "Zu alt: Gimbo braucht mindestens Fire OS 5 (Android 5.1)."

# Öffentlicher Gimbo-Release-Schlüssel (ECDSA P-256), derselbe wie in Gimbo und der Handy-App. Nie austauschen.
REL_KEY='MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEY17IkfehibhVpfmGC4h0kt1b6QXaCzVynZzdr0Ibz7iSvvnkT+8VSGMuR5zUBccxXTsyIMCxtP+lw90BXVDVWg=='
# In den Release-Notizen (nur über die GitHub-API, ein Abruf je Durchgang) steht je Paket „<Name> <Signatur base64>“,
# signiert über „<Name>\n<sha256 klein>“ (sign-release.py am PC, Signatur als r||s). Geprüft mit openssl (DER nötig).
gimbo_signed() {  # DATEI NAME
  command -v openssl >/dev/null 2>&1 || { warn "openssl fehlt, die Gimbo-Signatur lässt sich nicht prüfen" >&2; return 1; }
  [ -s "$TMPD/release.json" ] || curl -fsSL -H 'Accept: application/vnd.github+json' "https://api.github.com/repos/$REPO/releases/latest" -o "$TMPD/release.json" \
    || { warn "GitHub-API nicht erreichbar (Abruf-Limit? in einer Stunde erneut)" >&2; return 1; }
  local sig hex body sha d
  sig=$(grep -o "\\\\n$(printf '%s' "$2" | sed 's/[.]/\\./g') [A-Za-z0-9+/]*=*" "$TMPD/release.json" | head -1 | cut -d' ' -f2)
  [ -n "$sig" ] || return 1
  hex=$(printf '%s' "$sig" | openssl base64 -d -A | od -An -v -tx1 | tr -d ' \n')
  [ ${#hex} -eq 128 ] || return 1
  der_int() { local v=$1; while [ ${#v} -gt 2 ] && [ "${v:0:2}" = 00 ]; do v=${v:2}; done; case ${v:0:1} in [89a-f]) v=00$v ;; esac; printf '02%02x%s' $(( ${#v} / 2 )) "$v"; }
  body=$(der_int "${hex:0:64}")$(der_int "${hex:64:64}")
  d="$TMPD/sig"; mkdir -p "$d"
  printf "$(printf '30%02x%s' $(( ${#body} / 2 )) "$body" | sed 's/../\\x&/g')" > "$d/sig.der"
  { echo '-----BEGIN PUBLIC KEY-----'; printf '%s' "$REL_KEY" | fold -w 64; echo; echo '-----END PUBLIC KEY-----'; } > "$d/pub.pem"
  sha=$( (sha256sum "$1" 2>/dev/null || shasum -a 256 "$1") | cut -d' ' -f1)
  printf '%s\n%s' "$2" "$sha" > "$d/msg"
  openssl dgst -sha256 -verify "$d/pub.pem" -signature "$d/sig.der" "$d/msg" >/dev/null 2>&1
}

# Läuft in $(…): Fehler deshalb nach stderr und mit return 1, die Aufrufer brechen dann ab
# Die Dateien haben im neuesten Release feste Namen; installiert wird nur, was die Gimbo-Signatur trägt (bleibt dann in $TMPD)
release_apk() {
  echo "Lade $1.apk ..." >&2
  curl -fsSL "https://github.com/$REPO/releases/latest/download/$1.apk" -o "$TMPD/$1.apk" || { warn "$1.apk nicht geladen (Internet?)" >&2; return 1; }
  gimbo_signed "$TMPD/$1.apk" "$1.apk" || { rm -f "$TMPD/$1.apk"; warn "$1.apk trägt keine gültige Gimbo-Signatur und wird nicht installiert" >&2; return 1; }
  printf '%s' "$TMPD/$1.apk"
}
# READ_LOGS: nur echte Freigabe zählt (ab Android 6 „granted=true“, davor die Liste grantedPermissions)
has_logs() { sh_ "dumpsys package $1" | grep -q 'READ_LOGS: granted=true' || sh_ "dumpsys package $1" | sed -n '/grantedPermissions:/,/^ *[a-zA-Z]*:$/p' | grep -q 'android.permission.READ_LOGS'; }

# Seit 2.1.0 neuer Signierschlüssel: eine ältere Installation lässt sich nicht überschreiben, nur entfernen und neu installieren.
# Gimbo selbst nur mit frischer Sicherung (Einstellungen, Kacheln); die stellt Gimbo beim ersten Start von selbst wieder her.
# Sicherung jünger als ein Tag? Fire OS 5/6 kennt kein find -mmin; ohne stat (altes Fire OS 5) zählt die Datei allein
# shortcut: ohne stat wird auch eine alte Sicherung genommen, erst ändern, wenn das bei Fire OS 5 stört
BACKUP_CHECK='for f in /sdcard/Download/Gimbo-Launcher-Sicherung*.json; do [ -f "$f" ] || continue; t=$(stat -c %Y "$f" 2>/dev/null) || { echo ok; break; }; [ $(( $(date +%s) - t )) -lt 86400 ] && echo ok; done'
install_apk() {  # APK PAKET [backup]
  R=$(A install -r "$1"); echo "$R" | grep -q INSTALL_FAILED_UPDATE_INCOMPATIBLE || { echo "$R"; return; }
  # Eine eigene Datei (--apk) ohne Gimbo-Signatur ersetzt nie eine vorhandene Installation (geprüfte liegen in $TMPD)
  case "$1" in "$TMPD"/*) ;; *) warn "$2 ist mit einem anderen Schlüssel installiert: ohne --apk erneut starten" >&2; echo "$R"; return ;; esac
  if [ -n "${3:-}" ] && [ -z "$(sh_ "$BACKUP_CHECK")" ]; then
    # Läuft in $(…): Hinweis nach stderr, die Ausgabe ohne „Success“ beendet die Einrichtung
    warn "Gimbo ist noch mit dem alten Schlüssel installiert und muss einmal neu installiert werden." >&2
    echo "erst am Fernseher in Gimbo: Zahnrad > System > Einstellungen sichern, dann diese Einrichtung erneut starten"; return
  fi
  warn "Neuer Signierschlüssel: $2 wird einmal entfernt und neu installiert" >&2
  A uninstall "$2" >/dev/null; A install -r "$1"
}

if [ "$MODE" = bridge ]; then
  if [ -z "$APK" ]; then APK=$(release_apk Gimbo-TV-Home-Bridge) || fail "Home-Brücke nicht geladen"; fi
  echo "Installiere die Home-Brücke ..."
  R=$(install_apk "$APK" "$BRIDGE"); echo "$R" | grep -q Success || fail "Installation fehlgeschlagen: $(echo "$R" | tail -1)"
  ok "Installiert"
  sh_ "pm grant $BRIDGE android.permission.READ_LOGS" >/dev/null
  SVC="$BRIDGE/$BRIDGE.BridgeService"
  CUR=$(sh_ 'settings get secure enabled_accessibility_services')
  if [ -z "$CUR" ] || [ "$CUR" = null ]; then NEW="$SVC"; elif echo "$CUR" | grep -qF "$SVC"; then NEW="$CUR"; else NEW="$CUR:$SVC"; fi
  sh_ "settings put secure enabled_accessibility_services '$NEW'" >/dev/null
  sh_ "settings put secure accessibility_enabled 1" >/dev/null
  if has_logs "$BRIDGE"; then ok "Eingangserkennung (Protokoll lesen)"; else warn "Eingangserkennung nicht freigegeben"; fi
  sh_ 'settings get secure enabled_accessibility_services' | grep -qF "$SVC" && ok "Bedienungshilfe aktiv" || warn "Bedienungshilfe nicht aktiv"
  # Kachel „Fire TV Stick“ für die Startseite des Fernsehers (schaltet direkt auf den Eingang des Sticks)
  STICK_APK=$(release_apk Gimbo-TV-Stick-Tile 2>/dev/null) && install_apk "$STICK_APK" dev.hiarni.gimbo.stick | grep -q Success \
    && ok "Kachel „Fire TV Stick“ installiert (lässt sich zu den Lieblings-Apps hinzufügen)" || warn "Kachel „Fire TV Stick“ nicht installiert"
  sh_ "am start -n $BRIDGE/.SettingsActivity" >/dev/null
  "$ADB" disconnect "$T" >/dev/null 2>&1   # Fire OS und manche Fernseher erlauben nur eine ADB-Verbindung
  echo; echo "Fertig. Am Fernseher ist jetzt die Gimbo Home-Brücke offen: Eingang und Stick wählt sie meist selbst, sonst dort wählen; mit „Home an den Stick schicken“ testen."
  exit 0
fi

if [ -z "$APK" ]; then APK=$(release_apk Gimbo-Launcher) || fail "Gimbo nicht geladen"; fi
echo "Installiere Gimbo ..."
R=$(install_apk "$APK" "$PKG" backup); echo "$R" | grep -q Success || fail "Installation fehlgeschlagen: $(echo "$R" | tail -1)"
ok "Installiert"

echo "Setze Freigaben ..."
sh_ "pm grant $PKG android.permission.READ_LOGS" >/dev/null                          # Home-Taste erkennen
[ "$SDK" -ge 23 ] && sh_ "appops set $PKG SYSTEM_ALERT_WINDOW allow" >/dev/null       # Einblendung über der Amazon-Startseite
sh_ "appops set $PKG GET_USAGE_STATS allow" >/dev/null 2>&1                          # "Zuletzt genutzt" (fehlt "appops" auf sehr alten Geräten, bleibt die Reihe leer)
sh_ "pm grant $PKG android.permission.WRITE_SECURE_SETTINGS" >/dev/null 2>&1          # Gimbo als Bildschirmschoner von Fire OS
if [ "$SDK" -ge 26 ]; then sh_ "appops set $PKG REQUEST_INSTALL_PACKAGES allow" >/dev/null   # Updates aus der App
else sh_ "settings put secure install_non_market_apps 1" >/dev/null; fi                       # dasselbe bis Fire OS 6
if [ "$SDK" -ge 30 ]; then sh_ "appops set $PKG MANAGE_EXTERNAL_STORAGE allow" >/dev/null   # Sicherung nach Neuinstallation (Fire OS 8)
elif [ "$SDK" -ge 23 ]; then sh_ "pm grant $PKG android.permission.READ_EXTERNAL_STORAGE" >/dev/null; fi   # dasselbe bis Fire OS 7

if [ "$SDK" -ge 24 ]; then
  echo "Kompiliere vorab (schnellerer Start, dauert etwas) ..."
  sh_ "cmd package compile -m speed -f $PKG" >/dev/null
fi
if [ "$FAST" = 1 ]; then
  for k in window_animation_scale transition_animation_scale animator_duration_scale; do sh_ "settings put global $k 0.5" >/dev/null; done
  ok "System-Animationen halbiert (zurück: gleiche Befehle mit 1)"
fi
sh_ "am force-stop $PKG" >/dev/null
sh_ "am start -n $PKG/.MainActivity" >/dev/null

echo; echo "Prüfung:"
ok "Gimbo $(sh_ "dumpsys package $PKG" | grep -m1 versionName | sed 's/.*versionName=//')"
has_logs "$PKG" && ok "Home-Taste (Protokoll lesen)" || warn "Home-Taste: Freigabe fehlt"
op() { sh_ "appops get $PKG $1" | grep -q allow && ok "$2" || warn "$2: $(sh_ "appops get $PKG $1")"; }
[ "$SDK" -ge 23 ] && op SYSTEM_ALERT_WINDOW "Einblendung nach Home"
HELP=$(sh_ "appops help" 2>&1)
if echo "$HELP" | grep -qiE 'usage|appops' && ! echo "$HELP" | grep -qiE 'not found|inaccessible'; then op GET_USAGE_STATS "Zuletzt genutzt"; else warn "Zuletzt genutzt: auf diesem Fire OS nicht freigebbar"; fi
[ "$SDK" -ge 26 ] && op REQUEST_INSTALL_PACKAGES "Updates aus der App"
[ "$SDK" -ge 30 ] && op MANAGE_EXTERNAL_STORAGE "Sicherung nach Neuinstallation"
if [ "$SDK" -ge 30 ]; then sh_ "dumpsys package $PKG" | grep -q 'WRITE_SECURE_SETTINGS: granted=true' && ok "Ruhemodus als Bildschirmschoner" || warn "Ruhemodus als Bildschirmschoner: Freigabe fehlt"; fi
"$ADB" disconnect "$T" >/dev/null 2>&1   # Fire OS erlaubt nur eine ADB-Verbindung (z. B. später für die Handy-App)
[ "$QUIET" = 1 ] || { echo; echo "Fertig! Drück am Fernseher die Home-Taste: Jetzt kommt Gimbo. Updates holt er sich künftig selbst."; }
}

main "$@"
