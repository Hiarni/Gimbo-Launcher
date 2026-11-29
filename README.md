<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <b>Deutsch</b> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <a href="README.en.md">English</a>

<img src="docs/icon.png" width="112" alt="Gimbo Launcher">

# Gimbo Launcher

**Ruhige Startseite für Fire TV: Uhr, Wetter und deine Apps als Kacheln.**

[Download](../../releases/latest) · [Einrichten](#einrichten) · [Funktionen](#funktionen) · [Hintergründe](#hintergründe) · [Sprachen](#sprachen) · [Änderungen](CHANGELOG.md)

</div>

![Startseite](docs/start.png)

## Einrichten

Unter [Releases](../../releases/latest) die Datei `Gimbo-Launcher-vX.Y.Z.apk` laden und einmalig per ADB installieren
(am Fire TV *Entwickleroptionen › ADB-Debugging* einschalten):

```sh
adb connect <IP-des-Fire-TV>
adb install -r Gimbo-Launcher-vX.Y.Z.apk
adb shell pm grant dev.hiarni.gimbo.launcher android.permission.READ_LOGS
adb shell appops set dev.hiarni.gimbo.launcher SYSTEM_ALERT_WINDOW allow
adb shell appops set dev.hiarni.gimbo.launcher REQUEST_INSTALL_PACKAGES allow
adb shell appops set dev.hiarni.gimbo.launcher GET_USAGE_STATS allow
adb shell am force-stop dev.hiarni.gimbo.launcher
```

Danach öffnet die Home-Taste den Gimbo Launcher. Fire OS erlaubt keinen fremden Launcher, deshalb erkennt die App
den Start der Amazon-Startseite und legt sich sofort darüber. Nach Home lässt Fire OS fremde Apps erst nach
5 Sekunden nach vorne; bis dahin zeigt Gimbo eine Einblendung, die sich genauso bedienen lässt. Was man dort wählt,
öffnet sich und bleibt vorne.

**Updates** holt sich der Launcher selbst: Er sucht alle paar Stunden und direkt nach jedem Update bei GitHub nach einer neuen Version, oben rechts
erscheint dann „Update“. Ein Klick zeigt die Neuerungen, lädt und installiert sie; Fire OS fragt einmal zur
Bestätigung, danach startet der Launcher neu. Von Hand: Zahnrad › Info › Updates. Einstellungen und Kacheln bleiben
erhalten. Alternativ geht weiterhin `adb install -r` mit anschließendem `am force-stop`.

> Nur für Fire TV mit Fire OS. Geräte mit Vega OS können keine APKs installieren.

**Optional, für die Sicherung unter Fire OS 8:** Nach einer Neuinstallation darf die App eine ältere Sicherung im
Download-Ordner sonst nicht mehr lesen. Mit dieser Freigabe klappt das Wiederherstellen trotzdem:

```sh
adb shell appops set dev.hiarni.gimbo.launcher MANAGE_EXTERNAL_STORAGE allow
```

**Optional, für mehr Tempo:** Der Launcher bringt ein Startprofil mit, Fire OS kompiliert ihn damit nach jeder
Installation von selbst vorab, sobald der Fire TV im Standby ist. Der erste Befehl erledigt das sofort. Die drei weiteren
halbieren die System-Animationen des ganzen Fire TV (mit `1` statt `0.5` wieder Standard).

```sh
adb shell cmd package compile -m speed -f dev.hiarni.gimbo.launcher
adb shell settings put global window_animation_scale 0.5
adb shell settings put global transition_animation_scale 0.5
adb shell settings put global animator_duration_scale 0.5
```

## Funktionen

| | |
|---|---|
| **Kacheln** | Beliebige Apps, je Kachel Name, Farbe und Darstellung (Gimbo, Banner, Icon, Glas, eigenes Bild) |
| **Uhr & Wetter** | 15 Uhr- und 17 Wetter-Stile, frei kombinierbar, mit Stundenverlauf und bis zu 7 Tagen |
| **Hintergründe** | 13 zur Wahl, darunter Tageszeit nach dem echten Sonnenstand und ein eigenes Bild, mit Vorschau beim Aussuchen, siehe [Hintergründe](#hintergründe) |
| **Alles auf einen Blick** | Uhr, Wetter und Kacheln passen immer auf eine Seite und sind stufenlos skalierbar |
| **Alle Apps** | Alle installierten Apps, eigene Reihenfolge, Apps umbenennen, ausblenden und deinstallieren |
| **HDMI-Eingänge** | Auf Fire-TV-Fernsehern die Eingänge direkt wählen, umbenennen, ausblenden oder als Kachel ablegen, auf Wunsch ohne Anschlussnamen |
| **Weiterschauen** | Eigene Reihen für Jellyfin, Plex, Emby und Kodi, dazu „Zuletzt genutzt“ mit Apps wie Netflix oder Disney+; sortierbar und einzeln abschaltbar |
| **Ruhemodus** | Nach einer Weile ohne Eingabe nur noch Uhr und Wetter |
| **Sicherung** | Alle Einstellungen samt eigener Bilder als Datei im Download-Ordner |
| **Updates** | Neue Versionen direkt aus der App, automatisch gesucht oder von Hand |
| **10 Sprachen** | Alle Texte, Datum und Wortuhr in der gewählten Sprache, siehe [Sprachen](#sprachen) |

Bedienung: **☰** oder **OK lang** öffnet das Menü einer Kachel, das Zahnrad die Einstellungen.

<table>
<tr>
<td width="50%"><img src="docs/stile.png" alt="Uhr- und Wetter-Stil wählen"></td>
<td width="50%"><img src="docs/hintergruende.png" alt="Hintergrund wählen"></td>
</tr>
<tr>
<td width="50%"><img src="docs/alle-apps.png" alt="Alle Apps"></td>
<td width="50%"><img src="docs/bearbeiten.png" alt="Kachel bearbeiten"></td>
</tr>
<tr>
<td width="50%"><img src="docs/einstellungen.png" alt="Einstellungen"></td>
<td width="50%"><img src="docs/start-reihen.png" alt="Startseite mit Weiterschauen-Reihen"></td>
</tr>
</table>

## Hintergründe

![Hintergründe](docs/hintergruende-galerie.png)

Unter Zahnrad › Hintergrund. Beim Durchgehen zeigt der Launcher jeden Hintergrund sofort, OK übernimmt, Zurück
verwirft. **Tageszeit** folgt dem echten Sonnenstand am Wetter-Ort: Nacht mit Sternen, Morgendämmerung,
Sonnenaufgang, blauer Himmel, Sonnenuntergang und Abenddämmerung gehen weich ineinander über. **Folgt der Kachel**
nimmt die Farben der gewählten Kachel, **Schlicht** bleibt ruhig, dazu ein **eigenes Bild** (auf Wunsch
weichgezeichnet). Die Farbflächen treiben langsam und halten still, solange man die Fernbedienung benutzt.

## Weiterschauen

![Weiterschauen](docs/weiterschauen.png)

Jede Quelle bekommt eine eigene Reihe unter den Kacheln, mit „Weiterschauen“ und klein daneben der Quelle. Ab zwei Reihen gleitet die
Startseite beim Hinunterscrollen nach oben, Uhr und Wetter werden klein, und die Reihen lassen sich von oben nach unten
durchblättern. Einrichten unter Zahnrad › Weiterschauen; dort lassen sich die Reihen auch umsortieren und abschalten.

| Quelle | Einrichtung | Öffnet |
|---|---|---|
| **Jellyfin** | Server wird im Heimnetz gefunden, Anmeldung per Quick Connect oder Passwort (ab Jellyfin 10.8) | den Titel direkt in der Jellyfin-App |
| **Plex** | Code auf [plex.tv/link](https://plex.tv/link) eingeben, der Server wird automatisch gewählt | die Plex-App |
| **Emby** | Server wird im Heimnetz gefunden, Anmeldung mit Benutzer und Passwort | die Emby-App |
| **Kodi** | In Kodi *Einstellungen › Dienste › Steuerung › Fernsteuerung über HTTP* erlauben, dann Adresse und Port eintragen (meist `127.0.0.1:8080`) | Kodi und setzt die Wiedergabe fort |
| **Zuletzt genutzt** | Nichts weiter, die Freigabe ist in den Einrichtungsbefehlen oben enthalten | die App, zum Beispiel Netflix, Disney+ oder Prime Video |

Netflix, Disney+ und Prime Video bieten keine offene Schnittstelle für ihr „Weiterschauen“. „Zuletzt genutzt“ zeigt
deshalb die Apps selbst; ein Klick öffnet sie mit ihrer eigenen Weiterschauen-Liste. Die Kodi-Liste aktualisiert sich,
solange Kodi im Hintergrund läuft, sonst zeigt der Launcher den zuletzt bekannten Stand.

## HDMI-Eingänge

![HDMI-Eingänge](docs/eingaenge.png)

Auf Fernsehern mit eingebautem Fire TV erscheint oben rechts ein HDMI-Knopf. Er listet die Eingänge mit dem Namen,
den das Gerät über HDMI-CEC meldet (etwa „PlayStation 5“), und zeigt, ob es eingeschaltet ist. Ein Klick zeigt den
Eingang, Zurück führt wieder zum Launcher. Unter *Eingänge einstellen* lassen sich Eingänge umbenennen, ausblenden und
als Kachel auf die Startseite legen; dort lassen sich auch der Knopf abschalten und der Anschluss („HDMI 2“) neben dem
Namen ausblenden, sodass nur der eigene Name dasteht. Auf dem Fire TV Stick gibt es
keine Eingänge, dort bleibt alles wie gewohnt.

## Fernseher mit Android TV und Fire TV Stick

Hängt der Stick an einem Fernseher mit Android TV (etwa Medion, Philips, TCL) und ist die Fire-TV-Fernbedienung am
Fernseher gekoppelt, öffnet Home sonst das Menü des Fernsehers. Die **Gimbo Home-Brücke** (`Gimbo-TV-Home-Bridge.apk`, liegt
jedem [Release](../../releases/latest) bei) läuft auf dem Fernseher und schickt Home übers WLAN an den Gimbo Launcher auf
dem Stick, solange dessen HDMI-Eingang läuft. **Zweimal schnell Home** öffnet die Startseite des Fernsehers, auf allen
anderen Eingängen bleibt Home wie gewohnt. Andere Geräte mit Gimbo merken davon nichts.

Einmalig per ADB am **Fernseher** (dort *Entwickleroptionen › USB-Debugging* einschalten, die IP steht in den
Netzwerk-Einstellungen des Fernsehers):

```sh
adb connect <IP-des-Fernsehers>
adb install -r Gimbo-TV-Home-Bridge.apk
adb shell pm grant dev.hiarni.gimbo.bridge android.permission.READ_LOGS
adb shell settings put secure enabled_accessibility_services dev.hiarni.gimbo.bridge/dev.hiarni.gimbo.bridge.BridgeService
adb shell settings put secure accessibility_enabled 1
```

Danach am Fernseher die App *Gimbo Home-Brücke* öffnen, den Eingang des Sticks und den gefundenen Stick wählen und mit
„Home an den Stick schicken“ testen. Auf dem Stick genügt der Gimbo Launcher ab 1.19.0 mit eingerichteter Home-Taste.

> Hinweis: Viele Android-TV-Fernseher schalten im Standby Bluetooth ab. Eine dort gekoppelte Fire-TV-Fernbedienung kann
> den Fernseher dann nicht einschalten; das geht weiter mit der Fernbedienung des Fernsehers oder per HDMI-CEC vom Stick.

## Sprachen

Deutsch · English · Français · Español · Italiano · Português · Nederlands · Polski · Русский · 日本語

Umschalten unter Zahnrad › System › Sprache. Mit „System“ folgt der Launcher der Sprache des Fire TV; ist sie nicht
dabei, erscheint Englisch. Die Übersetzungen liegen als JSON-Dateien in
[`app/src/main/resources/i18n`](app/src/main/resources/i18n), Verbesserungen sind willkommen. Fehlt dort ein Text,
zeigt die App die englische Fassung.

## Datenschutz

Kein Konto, keine Werbung, kein Tracking. Daten verlassen den Fire TV nur für:

- **Wetter:** Die Koordinaten des gewählten Orts gehen an [Open-Meteo](https://open-meteo.com/), bei der Ortssuche der eingegebene Name und die App-Sprache.
- **Weiterschauen:** Verbindungen nur zu den eigenen Servern (Jellyfin, Emby, Kodi). Bei Plex zusätzlich zu plex.tv
  für Anmeldung und Serverliste. Lokal gespeichert werden nur Zugangsschlüssel und die zuletzt geladene Liste.
  Die Nutzungsstatistik für „Zuletzt genutzt“ wird nur auf dem Fire TV gelesen.
- **Updates:** Abfrage der neuesten Version bei GitHub und Download des APK von dort. Abschaltbar unter Zahnrad ›
  Info › Automatisch nach Updates suchen.

Das Systemprotokoll (`READ_LOGS`) wird nur gelesen, um den Start der Amazon-Startseite zu erkennen, und weder
gespeichert noch übertragen. Sicherungen bleiben als Datei im Download-Ordner.

## Bauen

```sh
./gradlew assembleRelease
```

Jeder Push auf `main` baut die APK und veröffentlicht sie als Release.

## Lizenz

Der Code steht unter der [MIT-Lizenz](LICENSE). Mitgelieferte Schriften und Bibliotheken haben eigene Lizenzen,
siehe [Drittanbieter-Hinweise](THIRD_PARTY_NOTICES.md). Wetterdaten von [Open-Meteo.com](https://open-meteo.com/)
([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)).

Amazon, Fire TV, Fire OS und Prime Video sind Marken von Amazon.com, Inc. Jellyfin, Plex, Emby, Kodi, Netflix, Disney+,
SmartTube und andere Namen gehören ihren jeweiligen Inhabern. Der Gimbo Launcher ist ein unabhängiges Projekt und steht mit keinem davon in Verbindung.
