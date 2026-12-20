<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <b>Deutsch</b> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <a href="README.en.md">English</a>

<img src="docs/icon.png" width="112" alt="Gimbo Launcher">

# Gimbo Launcher

**Ruhige Startseite für Fire TV: Uhr, Wetter und deine Apps als Kacheln.**

Für Fire TV Stick, Cube und Fire-TV-Fernseher ab Fire OS 5 · kostenlos · ohne Werbung, Konto und Tracking

[Download](../../releases/latest) · [Einrichten](#einrichten) · [Funktionen](#funktionen) · [Kompatibilität](#kompatibilität) · [Sprachen](#sprachen) · [Änderungen](CHANGELOG.md)

</div>

<p align="center"><picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/karten/held.png"><img src="docs/karten/held.webp" width="920" alt="Startseite im Lauf eines Tages mit Tageszeit &amp; Wetter: Morgen, Mittag, Abend und Nacht"></picture></p>

<table>
<tr>
<td width="50%" align="center"><img src="docs/karten/start-reihen.png" alt="Startseite mit Weiterschauen-Reihen"><br><b>Weiterschauen</b><br><sub>Jellyfin, Plex und Kodi direkt auf der Startseite</sub></td>
<td width="50%" align="center"><img src="docs/karten/stile.png" alt="Uhr- und Wetter-Stil wählen"><br><b>Uhr und Wetter</b><br><sub>viele Stile, sofort vorgeschaut</sub></td>
</tr>
<tr>
<td width="50%" align="center"><img src="docs/karten/hintergruende.png" alt="Hintergrund wählen"><br><b>23 Hintergründe</b><br><sub>von ruhig bis Tageszeit &amp; Wetter</sub></td>
<td width="50%" align="center"><img src="docs/karten/ruhemodus.png" alt="Ruhemodus mit Diashow"><br><b>Ruhemodus</b><br><sub>Diashow aus deinen Filmen und Serien</sub></td>
</tr>
</table>

## Einrichten

**Am einfachsten:** [hiarni.github.io/Gimbo-Launcher](https://hiarni.github.io/Gimbo-Launcher/) öffnen. Die Seite zeigt
am Handy, am PC und am Fire TV gleich den passenden Weg.

1. **Am Fire TV ADB-Debugging einschalten:** *Einstellungen › Mein Fire TV › Entwickleroptionen › ADB-Debugging*.
   Fehlen die Entwickleroptionen, unter *Info* 7× auf den Gerätenamen drücken. Hängt der Stick an einem
   Android-TV-Fernseher, dort zusätzlich *USB-Debugging* einschalten ([Home-Brücke](#fernseher-mit-android-tv-und-fire-tv-stick)).
2. **Einrichtung starten**, im selben WLAN. Der Fire TV wird von selbst gefunden:
   - **Android-Handy:** App [`Gimbo-Einrichtung.apk`](../../releases/latest/download/Gimbo-Einrichtung.apk) laden,
     installieren, öffnen und *Fire TV suchen* tippen.
     Warnt Play Protect: *Trotzdem installieren*.
   - **Windows:** [`Gimbo-Einrichtung.cmd`](../../releases/latest/download/Gimbo-Einrichtung.cmd) laden und doppelklicken.
     Warnt Windows (SmartScreen): *Weitere Informationen › Trotzdem ausführen*.
   - **Mac / Linux:** im Terminal

     ```sh
     curl -fsSL https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.sh | bash
     ```
3. **Am Fernseher „Zulassen“:** Haken bei *Von diesem Computer immer zulassen*, dann *OK*. Fertig: Die Home-Taste
   öffnet jetzt Gimbo.

<p align="center"><img src="docs/handy-app.png" width="680" alt="Handy-App Gimbo Einrichtung: suchen, am Fernseher zulassen, fertig"></p>

Die Einrichtung lädt die neueste Version, setzt alle Freigaben passend zur Fire-OS-Version und prüft sie. Steckt der
Stick an einem Android-TV-Fernseher, bekommt dieser gleich die Home-Brücke und die Kachel „Fire TV Stick“ dazu. Den
Stand zeigt Gimbo unter *Zahnrad › System › Einrichtung prüfen*; erneut starten geht jederzeit, etwa nach einem
Fire-OS-Update.

> **Warum Handy oder PC?** Fire OS vergibt die Rechte für die Home-Taste nur von außen per ADB, nie vom Fire TV selbst.
> Das ist einmalig, danach holt sich Gimbo seine Updates selbst.<br>
> **Nur der Fernseher da?** In der App *Downloader* `hiarni.github.io/Gimbo-Launcher` eingeben. Gimbo wird installiert
> und zeigt die Schritte samt QR-Code fürs Handy.

<details>
<summary><b>Nur ein bestimmtes Gerät (mit IP-Adresse)</b></summary>

<br>

Die IP-Adresse steht am Fire TV unter *Mein Fire TV › Info › Netzwerk*.

```powershell
irm https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.ps1 -OutFile gimbo-setup.ps1
powershell -ExecutionPolicy Bypass -File gimbo-setup.ps1 <IP-des-Fire-TV>
```

```sh
curl -fsSL https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.sh | bash -s <IP-des-Fire-TV>
```

Zusätze: `-Fast` bzw. `--fast` halbiert die System-Animationen, `-Apk` bzw. `--apk` installiert eine eigene APK-Datei.

</details>

<details>
<summary><b>Lieber von Hand per ADB</b></summary>

<br>

Unter [Releases](../../releases/latest) die Datei `Gimbo-Launcher-vX.Y.Z.apk` laden, dann:

```sh
adb connect <IP-des-Fire-TV>
adb install -r Gimbo-Launcher-vX.Y.Z.apk
adb shell pm grant dev.hiarni.gimbo.launcher android.permission.READ_LOGS
adb shell appops set dev.hiarni.gimbo.launcher SYSTEM_ALERT_WINDOW allow
adb shell appops set dev.hiarni.gimbo.launcher GET_USAGE_STATS allow
adb shell appops set dev.hiarni.gimbo.launcher REQUEST_INSTALL_PACKAGES allow
adb shell pm grant dev.hiarni.gimbo.launcher android.permission.WRITE_SECURE_SETTINGS
adb shell am force-stop dev.hiarni.gimbo.launcher
```

| Befehl | Wofür | Fire OS |
|---|---|---|
| `pm grant … READ_LOGS` | Home-Taste erkennen | alle |
| `appops set … SYSTEM_ALERT_WINDOW allow` | Einblendung direkt nach Home | ab 6 (auf 5 automatisch) |
| `appops set … GET_USAGE_STATS allow` | Reihe „Zuletzt genutzt“ | alle |
| `appops set … REQUEST_INSTALL_PACKAGES allow` | Updates aus der App | ab 7; auf 5 und 6 stattdessen `settings put secure install_non_market_apps 1` |
| `appops set … MANAGE_EXTERNAL_STORAGE allow` | Sicherung auch nach einer Neuinstallation wiederherstellen | 8, optional |
| `cmd package compile -m speed -f dev.hiarni.gimbo.launcher` | sofort vorab kompilieren (sonst macht Fire OS das im Standby) | ab 6, optional |
| `settings put global window_animation_scale 0.5` (ebenso `transition_…`, `animator_duration_scale`) | System-Animationen halbieren, mit `1` wieder Standard | alle, optional |

</details>

### Gut zu wissen

- **So funktioniert Home:** Fire OS erlaubt keinen fremden Launcher. Gimbo erkennt den Start der Amazon-Startseite und
  legt sich sofort darüber. Die Amazon-Startseite muss deshalb installiert bleiben. Nach dem Einschalten und nach einem
  Neustart holt sich Gimbo von selbst nach vorne, eine schon laufende App bleibt.
- **Uhrzeit:** Gimbo zeigt die Zeit des Fire TV. Manche Fernseher fallen nach jedem Neustart auf die Zeitzone New York
  zurück und lassen sich nicht umstellen; dann richtet sich Gimbos Uhr nach der Zeitzone des Wetter-Orts.
- **Die ersten 5 Sekunden:** Nach Home lässt Fire OS fremde Apps erst nach 5 Sekunden nach vorne. Bis dahin zeigt Gimbo
  eine Einblendung, die sich genauso bedienen lässt; was man dort wählt, öffnet sich und bleibt vorne.
- **Updates** holt sich Gimbo selbst von GitHub, oben rechts erscheint dann „Update“. Gimbo installiert nur Versionen
  mit gültiger Gimbo-Signatur (seit 2.1.7), ebenso die Einrichtung per Handy oder PC (seit 2.1.8). Fire OS fragt einmal zur
  Bestätigung, Einstellungen und Kacheln bleiben erhalten. Von Hand: *Zahnrad › Updates › Gimbo Launcher*. Gibt es ein
  Update für SmartTube oder Jellyfin, erscheint daneben ein eigener Knopf („Update SmartTube“ oder „2 App-Updates“).
- **Von 2.0.x auf 2.1.0:** Seit 2.1.0 sind alle Apps mit einem neuen, geheimen Schlüssel signiert (der alte lag öffentlich
  im Repo). Das Update in der App schlägt deshalb einmal fehl. So geht der Umstieg:
  1. Am Fire TV in Gimbo *Zahnrad › System › Einstellungen sichern*.
  2. Die Einrichtung (Handy-App oder PC) erneut starten. Sie entfernt die alte Version und installiert neu, aber nur, wenn
     die Sicherung jünger als ein Tag ist.
  3. Gimbo holt die Sicherung beim ersten Start von selbst zurück. Anmeldungen bei Jellyfin, Plex und Kodi einmal neu eingeben.

  Die Home-Brücke und die Kachel „Fire TV Stick“ installiert die Einrichtung ebenso neu. Die Handy-App „Gimbo Einrichtung“
  vorher am Handy deinstallieren, sonst lehnt Android die neue ab.
- **Fire-TV-Einstellungen** öffnen über *Zahnrad › System › Fire-TV-Einstellungen* oder die Kachel „Einstellungen“ in Alle Apps,
  auch per Alexa.
- **Uhrzeit falsch?** Gimbo nimmt Zeit und Zeitzone von Fire OS: *Einstellungen › Präferenzen › Zeitzone*.

<details>
<summary><b>Fragen und Probleme</b></summary>

<br>

| Was passiert | Lösung |
|---|---|
| Home öffnet weiter die Amazon-Startseite | Fehlt eine Freigabe, steht oben rechts „Home-Taste einrichten“: dort stehen die drei Schritte; die Einrichtung (Handy-App oder PC) einfach erneut starten. |
| Nach Home kommt erst kurz die Amazon-Startseite | Die Einblendung fehlt: Skript erneut starten oder `appops set … SYSTEM_ALERT_WINDOW allow`. |
| Nach einem Fire-OS-Update geht Home nicht mehr | Fire OS setzt Freigaben manchmal zurück: Skript erneut starten. |
| „Zuletzt genutzt“ bleibt leer | Freigabe `GET_USAGE_STATS` fehlt, siehe *Einrichtung prüfen*. |
| Kein Wetter oder keine Updates | Netzwerk prüfen; unter *Zahnrad › Updates* lässt sich die Suche von Hand anstoßen. |
| Einrichtung oder Home-Brücke findet den Stick nicht | Der Router trennt WLAN-Geräte voneinander: erlauben, dass sie untereinander kommunizieren (FRITZ!Box: *WLAN › Sicherheit › Aktive WLAN-Geräte dürfen untereinander kommunizieren*). |

</details>

## Funktionen

| | |
|---|---|
| **Kacheln** | Beliebige Apps, je Kachel Name, Farbe und Darstellung (Icon, Glas, eigenes Bild, Banner wenn die App eines hat, Gimbo-Kacheln für Jellyfin und SmartTube), frei verschiebbar |
| **Uhr & Wetter** | 15 Uhr- und 17 Wetter-Stile, frei kombinierbar, mit Stundenverlauf und bis zu 7 Tagen |
| **Hintergründe** | 23 zur Wahl, von ruhig bis thematisch (Retro, Kino, Stadion, Winter, Kirschblüte, Gruselnacht …), darunter Tageszeit nach dem echten Sonnenstand, auf Wunsch mit dem Wetter vor Ort, und ein eigenes Bild |
| **Weiterschauen** | Eigene Reihen für Jellyfin, Plex, Emby und Kodi, dazu „Neu hinzugefügt“ aus Jellyfin (oder Emby) und „Zuletzt genutzt“ mit Apps wie Netflix oder Disney+ |
| **Ruhemodus** | Gimbos Bildschirmschoner: Uhr und Wetter auf Schwarz, dem Hintergrund, einer Diashow aus Weiterschauen oder eigenen Fotos; auf Wunsch auch als Bildschirmschoner von Fire OS über allen Apps |
| **Alle Apps** | Alle installierten Apps, eigene Reihenfolge, umbenennen, ausblenden und deinstallieren |
| **HDMI-Eingänge** | Auf Fire-TV-Fernsehern die Eingänge direkt wählen, umbenennen, ausblenden oder als Kachel ablegen |
| **Alles auf einen Blick** | Uhr, Wetter und Kacheln passen immer auf eine Seite; Kacheln, Uhr, Wetter und Weiterschauen einzeln stufenlos skalierbar |
| **Sicherung** | Alle Einstellungen samt eigener Bilder als Datei im Download-Ordner; nach einer Neuinstallation holt Gimbo sie beim ersten Start von selbst zurück |
| **Updates & Einrichtung** | Neue Versionen direkt aus der App, auch für SmartTube und Jellyfin (aus dem Appstore per Wechsel auf die GitHub-Version); *Einrichtung prüfen* zeigt, was fehlt, die drei Schritte samt QR-Code und den freien Speicher |
| **10 Sprachen** | Alle Texte, Datum und Wortuhr in der gewählten Sprache |

Bedienung: **☰** oder **OK lang** öffnet das Menü einer Kachel oder App (Bearbeiten, Verschieben, Entfernen), das Zahnrad die Einstellungen, das Raster daneben Alle Apps.

<details>
<summary><b>Alle 15 Uhr-Stile</b></summary>

<br>

![Uhr-Stile](docs/uhr-stile.png)

</details>

<details>
<summary><b>Alle 17 Wetter-Stile</b></summary>

<br>

![Wetter-Stile](docs/wetter-stile.png)

</details>

<details>
<summary><b>Weitere Bilder: Alle Apps, Kachel bearbeiten, Einstellungen, Einrichtung, App-Updates</b></summary>

<br>

<table>
<tr>
<td width="50%"><img src="docs/karten/alle-apps.png" alt="Alle Apps"></td>
<td width="50%"><img src="docs/karten/bearbeiten.png" alt="Kachel bearbeiten"></td>
</tr>
<tr>
<td width="50%"><img src="docs/karten/einstellungen.png" alt="Einstellungen"></td>
<td width="50%"><img src="docs/karten/einrichtung.png" alt="Einrichtung prüfen"></td>
</tr>
<tr>
<td width="50%"><img src="docs/karten/app-updates.png" alt="Knopf für App-Updates und Abzeichen auf den Kacheln"></td>
<td width="50%"></td>
</tr>
</table>

</details>

### Hintergründe

![Hintergründe](docs/hintergruende-galerie.png)

Unter *Zahnrad › Hintergrund*. Beim Durchgehen zeigt der Launcher jeden Hintergrund sofort, OK übernimmt, Zurück
verwirft. Die Themen-Hintergründe bewegen sich sanft: Retro mit Gitter und Sonne, Kino und Stadion mit Scheinwerfern,
Tiefsee mit Luftblasen, Winter mit Schnee, Kirschblüte und Gruselnacht mit fallenden Blättern, Sommernacht mit
Glühwürmchen. **Tageszeit** folgt dem echten Sonnenstand am Wetter-Ort: Nacht mit Sternen, Morgendämmerung,
Sonnenaufgang, blauer Himmel, Sonnenuntergang und Abenddämmerung gehen weich ineinander über. **Tageszeit & Wetter**
bringt dazu das Wetter ins Bild: ziehende Wolken, Regen, Schnee, Nebel, Wetterleuchten bei Gewitter, bei klarem
Himmel die Sonne und nachts der Mond in seiner echten Phase. **Folgt der Kachel**
nimmt die Farben der gewählten Kachel, **Schlicht** bleibt ruhig, dazu ein **eigenes Bild** (auf Wunsch
weichgezeichnet). Die Farbflächen treiben langsam.

### Ruhemodus

Nach 5, 10 (Standard) oder 30 Minuten ohne Tastendruck wird Gimbo zum Bildschirmschoner (*Zahnrad › Ruhemodus*, abschaltbar):

- **Hintergrund:** Schwarz, der gewählte Hintergrund gedimmt, eine Diashow aus den Bildern deiner Weiterschauen-Titel oder
  **eigene Fotos** (aus einer Foto-Bibliothek in Jellyfin oder den Bildern am Fire TV, mit Album und Datum)
- **Helligkeit** hell, mittel oder dunkel, auf Wunsch **nachts dunkler** (22–6 Uhr)
- **Wetter** ein- oder ausblenden, **Uhr wandert** als Einbrennschutz: Uhr, Wetter und Titel (als Logo des Films oder der Serie, wenn der Server eins hat) gleiten ständig langsam über den Bildschirm, die Diashow zoomt und schwenkt sanft
- **Bildschirm aus nach** 30 Minuten, 1 oder 2 Stunden oder nie; *Jetzt ansehen* zeigt ihn sofort
- **Bildschirmschoner von Fire OS:** Gimbo trägt sich auf Wunsch als System-Bildschirmschoner ein und erscheint dann auch
  über Apps, etwa bei einem pausierten Film (braucht ein Recht, das die Einrichtung vergibt; wann er startet, bestimmt Fire OS)

<details>
<summary><b>Einstellungen des Ruhemodus</b></summary>

<br>

![Ruhemodus-Einstellungen](docs/karten/ruhemodus-seite.png)

</details>

### Weiterschauen

![Weiterschauen](docs/karten/weiterschauen.png)

Jede Quelle bekommt eine eigene Reihe unter den Kacheln. Steht der Fokus in einer Reihe, werden Uhr und Wetter klein und
das Bild des Titels füllt den Hintergrund; ab zwei Reihen gleitet die Startseite beim Hinunterscrollen nach oben.
Einrichten, umsortieren und abschalten unter *Zahnrad › Weiterschauen*, dort auch die **Unschärfe** des Titelbilds
(aus, leicht, mittel, stark), die **Anzahl** der Einträge (für Weiterschauen und Neu hinzugefügt getrennt, 1–30) und eine dunkle **Fläche hinter den Reihen**.

**Neu hinzugefügt** zeigt neue, noch nicht gesehene Filme und Folgen deines Jellyfin- oder Emby-Servers: neben
Weiterschauen (mit dem Steuerkreuz am Rand hinüber), als eigene Reihe darunter oder per Umschalter in derselben Reihe,
als Plakate oder im Querformat.

| Quelle | Einrichtung | Öffnet |
|---|---|---|
| **Jellyfin** | Server wird im Heimnetz gefunden, Anmeldung per Quick Connect oder Passwort (ab Jellyfin 10.8) | den Titel direkt in der Jellyfin-App |
| **Plex** | Code auf [plex.tv/link](https://plex.tv/link) eingeben, bei mehreren Servern einen wählen | den Titel in der Plex-App |
| **Emby** | Server wird im Heimnetz gefunden, Anmeldung mit Benutzer und Passwort | die Emby-App |
| **Kodi** | In Kodi *Einstellungen › Dienste › Steuerung › Fernsteuerung über HTTP* erlauben, dann Adresse und Port eintragen (meist `127.0.0.1:8080`) | Kodi und setzt die Wiedergabe fort |
| **Zuletzt genutzt** | Nichts weiter, die Freigabe setzt die Einrichtung | die App, zum Beispiel Netflix, Disney+ oder Prime Video |

Netflix, Disney+ und Prime Video bieten keine offene Schnittstelle für ihr „Weiterschauen“; „Zuletzt genutzt“ zeigt
deshalb die Apps selbst. Die Kodi-Liste aktualisiert sich, solange Kodi im Hintergrund läuft.

### HDMI-Eingänge

<details>
<summary><b>Bild: Eingänge wählen</b></summary>

<br>

![HDMI-Eingänge](docs/karten/eingaenge.png)

</details>

Auf Fernsehern mit eingebautem Fire TV erscheint oben rechts ein HDMI-Knopf. Er listet die Eingänge mit dem Namen,
den das Gerät über HDMI-CEC meldet (etwa „PlayStation 5“), und zeigt, ob es eingeschaltet ist. Ein Klick zeigt den
Eingang, Zurück führt wieder zum Launcher. Unter *Eingänge einstellen* lassen sich Eingänge umbenennen, ausblenden, als
Kachel ablegen und der Anschluss („HDMI 2“) neben dem Namen ausblenden. Auf dem Fire TV Stick gibt es keine Eingänge.

### Fernseher mit Android TV und Fire TV Stick

Hängt der Stick an einem Fernseher mit Android TV (etwa Medion, Philips, TCL) und ist die Fire-TV-Fernbedienung am
Fernseher gekoppelt, öffnet Home sonst das Menü des Fernsehers. Die **Gimbo Home-Brücke** läuft auf dem Fernseher und
schickt Home übers WLAN an Gimbo auf dem Stick, solange dessen HDMI-Eingang läuft. **Zweimal schnell Home** öffnet die
Startseite des Fernsehers, auf allen anderen Eingängen bleibt Home wie gewohnt. Beim ersten Home koppeln sich Brücke und
Stick mit einem eigenen Schlüssel, danach nimmt der Stick Home nur noch von dieser Brücke an (neu koppeln: *Zahnrad ›
System › Einrichtung prüfen › Home-Brücke*, OK vergisst die Kopplung; danach in der Brücke *Home an den Stick
schicken* drücken).

**Einrichten:** Das erledigt die normale [Einrichtung](#einrichten) gleich mit. Am Fernseher dafür zusätzlich
*USB-Debugging* einschalten (*Einstellungen › System › Info*: 7× auf *Build*, dann *Entwickleroptionen ›
USB-Debugging*). Handy-App oder PC finden Fernseher und Stick gemeinsam, „Zulassen“ dann an beiden Geräten. Brücke und
Kachel kommen nur auf den Fernseher, wenn im WLAN auch ein Fire TV gefunden wird.

**Updates:** Brücke und Kachel aktualisieren sich nicht selbst. Für eine neue Version die Einrichtung einfach erneut
starten.

Nur den Fernseher einrichten, mit seiner IP:

```powershell
powershell -ExecutionPolicy Bypass -File gimbo-setup.ps1 <IP-des-Fernsehers> -Bridge
```

```sh
curl -fsSL https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.sh | bash -s <IP-des-Fernsehers> --bridge
```

Eingang des Sticks und den Stick im Netz wählt die Brücke selbst (sonst am Fernseher wählen); testen mit „Home an den Stick schicken“.

Kommt der Fernseher beim Einschalten auf seiner eigenen Startseite hoch, schaltet die Brücke von selbst auf den Stick
(abschaltbar unter *Beim Einschalten*). Die Einrichtung installiert außerdem die kleine App **Fire TV Stick**: eine Kachel,
die direkt auf den Eingang des Sticks schaltet und sich auf der Startseite des Fernsehers zu den Lieblings-Apps legen lässt.

<details>
<summary><b>Bild: Kacheln auf der Startseite des Fernsehers</b></summary>

<br>

![Kacheln „Fire TV Stick“ und Home-Brücke](docs/tv-kacheln.png)

</details>

<details>
<summary><b>Von Hand per ADB</b></summary>

<br>

`Gimbo-TV-Home-Bridge.apk` und `Gimbo-TV-Stick-Tile.apk` liegen jedem [Release](../../releases/latest) bei.

```sh
adb connect <IP-des-Fernsehers>
adb install -r Gimbo-TV-Home-Bridge.apk
adb install -r Gimbo-TV-Stick-Tile.apk   # optional: Kachel „Fire TV Stick“
adb shell pm grant dev.hiarni.gimbo.bridge android.permission.READ_LOGS
adb shell settings put secure enabled_accessibility_services dev.hiarni.gimbo.bridge/dev.hiarni.gimbo.bridge.BridgeService
# ersetzt andere aktive Bedienungshilfen; das Einrichtungsskript (--bridge) hängt sie stattdessen an
adb shell settings put secure accessibility_enabled 1
```

Viele Android-TV-Fernseher schalten im Standby Bluetooth ab. Eine dort gekoppelte Fire-TV-Fernbedienung kann den
Fernseher dann nicht einschalten; das geht weiter mit der Fernbedienung des Fernsehers oder per HDMI-CEC vom Stick.

</details>

## Kompatibilität

| System | Android | Geräte (Beispiele) | Stand |
|---|---|---|---|
| **Fire OS 8** | 11 | neuere Fire TV Sticks und Fire-TV-Fernseher | getestet (Xiaomi-Fernseher) |
| **Fire OS 7** | 9 | Fire TV Stick (3. Gen.), Stick Lite, Cube (2. Gen.), viele Fernseher | unterstützt |
| **Fire OS 6** | 7.1 | Fire TV Stick 4K (1. Gen.), Cube (1. Gen.), ältere Fernseher | getestet (Stick 4K) |
| **Fire OS 5** | 5.1 | ältere Fire TV Sticks und Boxen | unterstützt |
| Vega OS | – | einige Geräte ab 2025 | nicht möglich, keine APKs |

Auf älteren Geräten fehlen manche heutigen Wurzelzertifikate; Gimbo bringt sie selbst mit, damit Wetter und Updates
auch dort laufen. Die Home-Brücke läuft auf Android-TV-Fernsehern ab Android 5.1.

## Sprachen

Deutsch · English · Français · Español · Italiano · Português · Nederlands · Polski · Русский · 日本語

Umschalten unter *Zahnrad › System › Sprache*. Mit „System“ folgt der Launcher der Sprache des Fire TV; ist sie nicht
dabei, erscheint Englisch. Deutsch und Englisch stehen im Code, die übrigen Übersetzungen liegen als JSON-Dateien in
[`app/src/main/resources/i18n`](app/src/main/resources/i18n), Verbesserungen sind willkommen.

## Datenschutz

Kein Konto, keine Werbung, kein Tracking. Daten verlassen den Fire TV nur für:

- **Wetter:** Die Koordinaten des gewählten Orts gehen an [Open-Meteo](https://open-meteo.com/), bei der Ortssuche der eingegebene Name und die App-Sprache.
- **Weiterschauen:** Verbindungen nur zu den eigenen Servern (Jellyfin, Emby, Kodi), bei Plex zusätzlich zu plex.tv
  für Anmeldung, Serverliste und, wenn der Server nur so erreichbar ist, die Plex-Weiterleitung. Lokal gespeichert
  werden nur Zugangsschlüssel (bei Kodi Benutzer und Passwort) und die zuletzt geladene Liste.
  Die Nutzungsstatistik für „Zuletzt genutzt“ wird nur auf dem Fire TV gelesen.
- **Updates:** Abfrage der neuesten Version bei GitHub und Download des APK von dort, bei den App-Updates ebenso für
  SmartTube und Jellyfin. Abschaltbar unter *Zahnrad › Updates* bzw. *Zahnrad › Updates › App-Updates*.
- **Fotos im Ruhemodus:** Nur vom eigenen Jellyfin-Server oder aus den Bildern am Fire TV, nichts wird hochgeladen.
- **Home-Brücke:** Nur Nachrichten im eigenen Heimnetz zwischen Fernseher und Stick.

Das Systemprotokoll (`READ_LOGS`) wird nur gelesen, um den Start der Amazon-Startseite zu erkennen (die Home-Brücke
am Fernseher liest daraus nur den gerade gezeigten Eingang), und weder gespeichert noch übertragen. Sicherungen bleiben als Datei im Download-Ordner.

## Bauen

```sh
./gradlew assembleRelease
```

Jeder Push auf `main` baut die APKs; eine neue Versionsnummer erscheint als Release.

<p align="center"><img src="docs/banner.png" width="760" alt="Gimbo Launcher"></p>

## Lizenz

Der Code steht unter der [MIT-Lizenz](LICENSE). Mitgelieferte Schriften und Bibliotheken haben eigene Lizenzen,
siehe [Drittanbieter-Hinweise](THIRD_PARTY_NOTICES.md). Wetterdaten von [Open-Meteo.com](https://open-meteo.com/)
([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)).

Amazon, Fire TV, Fire OS und Prime Video sind Marken von Amazon.com, Inc. Jellyfin, Plex, Emby, Kodi, Netflix, Disney+,
SmartTube und andere Namen gehören ihren jeweiligen Inhabern. Der Gimbo Launcher ist ein unabhängiges Projekt und steht mit keinem davon in Verbindung.
