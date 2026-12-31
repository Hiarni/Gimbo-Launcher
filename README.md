<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <b>Deutsch</b> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <a href="README.en.md">English</a>

<img src="docs/icon.png" width="112" alt="Gimbo Launcher">

# Gimbo Launcher

**Ruhige Startseite für Fire TV: Uhr, Wetter und deine Apps als Kacheln.**

Für Fire TV Stick, Cube und Fire-TV-Fernseher ab Fire OS 5 · kostenlos · ohne Werbung, Konto und Tracking

![Version](https://img.shields.io/github/v/release/Hiarni/Gimbo-Launcher?label=Version&color=5b6cff)
![Fire TV](https://img.shields.io/badge/Fire_TV-Fire_OS_5%2B-ff9900?logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0naHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmcnIHZpZXdCb3g9JzAgMCAyNCAyNCcgZmlsbD0nd2hpdGUnPjxwYXRoIGQ9J004IDJsNCAzIDQtMyAxIDEtMyAzaDZhMSAxIDAgMCAxIDEgMXYxMmExIDEgMCAwIDEtMSAxSDRhMSAxIDAgMCAxLTEtMVY3YTEgMSAwIDAgMSAxLTFoNkw3IDN6TTUgOHYxMGgxNFY4eicvPjwvc3ZnPg%3D%3D&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-7f52ff?logo=kotlin&logoColor=white)
![Lizenz](https://img.shields.io/badge/Lizenz-MIT-f5a623)

[**APK herunterladen**](../../releases/latest) · [**Alle Versionen**](../../releases) · [**Änderungen**](CHANGELOG.md)

</div>

<p align="center"><picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/karten/held.png"><img src="docs/karten/held.webp" width="920" alt="Startseite im Lauf eines Tages mit Tageszeit &amp; Wetter: Morgen, Mittag, Abend und Nacht"></picture></p>

<table>
<tr>
<td width="50%" align="center"><img src="docs/karten/start-reihen.png" alt="Startseite mit Weiterschauen-Reihen"><br><b>Weiterschauen</b><br><sub>Jellyfin, Plex, Emby und Kodi direkt auf der Startseite</sub></td>
<td width="50%" align="center"><img src="docs/karten/stile.png" alt="Uhr- und Wetter-Stil wählen"><br><b>Uhr und Wetter</b><br><sub>viele Stile, sofort vorgeschaut</sub></td>
</tr>
<tr>
<td width="50%" align="center"><img src="docs/karten/hintergruende.png" alt="Hintergrund wählen"><br><b>23 Hintergründe</b><br><sub>von ruhig bis Tageszeit &amp; Wetter</sub></td>
<td width="50%" align="center"><img src="docs/karten/ruhemodus.png" alt="Ruhemodus mit Diashow"><br><b>Ruhemodus</b><br><sub>Diashow aus deinen Filmen und Serien</sub></td>
</tr>
</table>

## Einrichten

**Am einfachsten:** [hiarni.github.io/Gimbo-Launcher](https://hiarni.github.io/Gimbo-Launcher/) öffnen, die Seite zeigt
am Handy, PC oder Fire TV den passenden Weg.

1. **Am Fire TV ADB-Debugging einschalten:** *Einstellungen › Mein Fire TV › Entwickleroptionen › ADB-Debugging*
   (fehlen die Entwickleroptionen: unter *Info* 7× auf den Gerätenamen drücken).
2. **Einrichtung starten**, im selben WLAN; der Fire TV wird von selbst gefunden:
   - **Android-Handy** (ab Android 7): [`Gimbo-Einrichtung.apk`](../../releases/latest/download/Gimbo-Einrichtung.apk) installieren,
     öffnen, *Fire TV suchen* (warnt Play Protect: *Trotzdem installieren*).
   - **Windows:** [`Gimbo-Einrichtung.cmd`](../../releases/latest/download/Gimbo-Einrichtung.cmd) doppelklicken
     (warnt SmartScreen: *Weitere Informationen › Trotzdem ausführen*).
   - **Mac / Linux:** `curl -fsSL https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.sh | bash`
3. **Am Fernseher „Zulassen“** mit Haken bei *Immer zulassen*. Fertig: Home öffnet jetzt Gimbo.

<p align="center"><img src="docs/handy-app.png" width="680" alt="Handy-App Gimbo Einrichtung: suchen, am Fernseher zulassen, fertig"></p>

Die Einrichtung lädt die neueste Version, setzt alle Freigaben passend zur Fire-OS-Version und prüft sie; erneut
starten geht jederzeit. Fire OS vergibt die Rechte für die Home-Taste nur von außen per ADB, darum einmal Handy oder PC,
danach holt sich Gimbo seine Updates selbst. Nur ein Fernseher da? In der App *Downloader* `hiarni.github.io/Gimbo-Launcher`
eingeben.

<details>
<summary><b>Ein bestimmtes Gerät oder von Hand per ADB</b></summary>

<br>

```powershell
irm https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.ps1 -OutFile gimbo-setup.ps1
powershell -ExecutionPolicy Bypass -File gimbo-setup.ps1 <IP-des-Fire-TV>
```

`-Fast` / `--fast` halbiert die System-Animationen, `-Apk` / `--apk` installiert eine eigene APK, `-Bridge` / `--bridge`
richtet einen Android-TV-Fernseher ein. Von Hand mit `Gimbo-Launcher.apk` aus dem [Release](../../releases/latest):

```sh
adb connect <IP-des-Fire-TV>
adb install -r Gimbo-Launcher.apk
adb shell pm grant dev.hiarni.gimbo.launcher android.permission.READ_LOGS
adb shell appops set dev.hiarni.gimbo.launcher SYSTEM_ALERT_WINDOW allow
adb shell appops set dev.hiarni.gimbo.launcher GET_USAGE_STATS allow
adb shell appops set dev.hiarni.gimbo.launcher REQUEST_INSTALL_PACKAGES allow
adb shell pm grant dev.hiarni.gimbo.launcher android.permission.WRITE_SECURE_SETTINGS
adb shell am force-stop dev.hiarni.gimbo.launcher
```

| Freigabe | Wofür |
|---|---|
| `READ_LOGS` | Home-Taste erkennen |
| `SYSTEM_ALERT_WINDOW` | Einblendung direkt nach Home (Fire OS 5: automatisch) |
| `GET_USAGE_STATS` | Reihe „Zuletzt genutzt“ |
| `REQUEST_INSTALL_PACKAGES` | Updates aus der App (Fire OS 5/6: `settings put secure install_non_market_apps 1`) |
| `WRITE_SECURE_SETTINGS` | Fire OS 8: Gimbo als Bildschirmschoner |
| `MANAGE_EXTERNAL_STORAGE` | optional, Fire OS 8: Sicherung nach Neuinstallation (Fire OS 6/7: `READ_EXTERNAL_STORAGE`) |

</details>

## Funktionen

| | |
|---|---|
| **Kacheln** | Beliebige Apps mit Name, Farbe und Darstellung (Icon, Glas, eigenes Bild, Banner), frei verschiebbar; Kacheln und Cover rund oder eckig |
| **Uhr & Wetter** | 15 Uhr- und 17 Wetter-Stile, Stundenverlauf und bis zu 7 Tage |
| **Hintergründe** | 23 zur Wahl, darunter Tageszeit nach dem echten Sonnenstand, auf Wunsch mit dem Wetter vor Ort, und ein eigenes Bild |
| **Weiterschauen** | Reihen für Jellyfin (auch mit Ephyro), Plex, Emby und Kodi, „Neu hinzugefügt“ und „Zuletzt genutzt“ (Netflix, Disney+ …) |
| **Ruhemodus** | Uhr und Wetter über Schwarz, Hintergrund oder Diashow aus Filmen, Serien oder eigenen Fotos (Jellyfin, Fire TV), mit Einbrennschutz; auf Fire OS 8 auch als Bildschirmschoner |
| **Alle Apps** | Sortieren, umbenennen, ausblenden, deinstallieren |
| **HDMI-Eingänge** | Auf Fire-TV-Fernsehern direkt wählen, umbenennen oder als Kachel ablegen |
| **Home-Brücke** | Hängt der Stick an einem Android-TV-Fernseher, schickt die Brücke dort Home an Gimbo; zweimal Home öffnet die Startseite des Fernsehers |
| **Sicherung** | Alle Einstellungen samt Bildern als Datei, ohne Server-Anmeldungen; nach einer Neuinstallation kommt sie von selbst zurück |
| **Updates** | Für Gimbo, SmartTube, Jellyfin, Ephyro, Wholphin und Moonlight direkt aus der App; Gimbo läuft danach gleich mit vollem Tempo |
| **10 Sprachen** | Deutsch, English, Français, Español, Italiano, Português, Nederlands, Polski, Русский, 日本語 ([Übersetzungen](app/src/main/resources/i18n)) |

Bedienung: **☰** oder **OK lang** öffnet das Menü einer Kachel, das Zahnrad die Einstellungen, das Raster Alle Apps.

<details>
<summary><b>Alle Funktionen im Detail</b></summary>

<br>

**Startseite und Kacheln**

- Kacheln von 50 bis 150 %, Uhr, Wetter und Weiterschauen von 60 bis 140 %. Wird es zu viel für eine Seite, verkleinert Gimbo Uhr, Wetter und Kacheln von selbst.
- Runde Ecken lassen sich getrennt für Kacheln und für Cover abschalten.
- Für Kacheln und Hintergrund gehen eigene Bilder vom Fire TV.
- Auf Wunsch springt die Auswahl nach Home immer zur ersten Kachel, sonst bleibt sie, wo sie war.

**Uhr und Wetter**

- Ort per Suche, °C oder °F, farbige oder einfarbige Symbole, dahinter Glas, eine durchsichtige Fläche oder nichts.
- Mehrere Wetter-Stile sagen an, ab wann es regnet oder schneit und wann es wieder trocken wird.

**Weiterschauen**

- Angefangene Titel mit Restzeit, bei Serien auch die nächste Folge. OK öffnet den Titel in seiner App, bei Emby nur die App.
- Server im Heimnetz findet Gimbo selbst. Anmelden per Quick Connect (Jellyfin), Code (Plex) oder Passwort.
- „Neu hinzugefügt“ zeigt Ungesehenes aus Jellyfin oder Emby neben oder unter der ersten Reihe oder per Umschalter, als Plakat oder im Querformat.
- Reihen sortieren, einzeln abschalten und auf 1 bis 30 Einträge stellen.
- Das Titelbild füllt den Hintergrund, Unschärfe und Fläche hinter den Reihen sind einstellbar.
- Läuft Kodi auf einem anderen Gerät, spielt der Titel dort weiter.

**Ruhemodus**

- Startet nach 5, 10 oder 30 Minuten und schaltet den Bildschirm nach 30 Minuten, 1 oder 2 Stunden aus, beides auch nie.
- Drei Helligkeiten, auf Wunsch von 22 bis 6 Uhr dunkler.
- Fotos wechseln alle 10 Sekunden bis 1 Minute, auf Wunsch mit Album und Datum.
- Auf Fire OS 8 ersetzt Gimbo auch den Bildschirmschoner von Fire OS und erscheint dann über pausierten Filmen.

**HDMI und Home-Brücke**

- Die Eingänge zeigen den Namen des Geräts und ob es an ist. Im Bild gehen die Tasten per HDMI-CEC an das Gerät, Zurück führt zu Gimbo.
- Beim Einschalten des Android-TV-Fernsehers wechselt die Home-Brücke gleich zum Stick (abschaltbar). Antwortet der Stick nicht, öffnet Home die Startseite des Fernsehers.
- Die Kachel „Fire TV Stick“ schaltet am Fernseher auf den Eingang des Sticks.

**Updates und System**

- Gibt es Updates, erscheinen ein Knopf oben rechts und ein Abzeichen auf der Kachel. Vor der Installation zeigt Gimbo, was neu ist.
- Apps aus dem Appstore lassen sich auf die GitHub-Version umstellen; die Anmeldung in der App geht dabei verloren.
- *Gimbo auf GitHub* zeigt QR-Codes fürs Handy: Projektseite, Neuigkeiten, Fehler melden und Lizenz.
- *Einrichtung prüfen* zeigt, was noch fehlt, dazu den freien Speicher und die größten Apps.
- Die Sicherung liegt im Download-Ordner. Anmeldungen bei Servern sind nicht enthalten.

</details>

<details>
<summary><b>Mehr Bilder</b></summary>

<br>

![Uhr-Stile](docs/uhr-stile.png)

![Wetter-Stile](docs/wetter-stile.png)

![Hintergründe](docs/hintergruende-galerie.png)

<table>
<tr>
<td width="50%"><img src="docs/karten/weiterschauen.png" alt="Weiterschauen"></td>
<td width="50%"><img src="docs/karten/ruhemodus-seite.png" alt="Einstellungen des Ruhemodus"></td>
</tr>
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
<td width="50%"><img src="docs/karten/eingaenge.png" alt="HDMI-Eingänge wählen"></td>
</tr>
<tr>
<td width="50%"><img src="docs/karten/ecken.png" alt="Kacheln und Cover mit eckigen Ecken"></td>
<td width="50%"><img src="docs/karten/github.png" alt="Gimbo auf GitHub mit QR-Code"></td>
</tr>
</table>

![Einstellungen der Home-Brücke auf dem Fernseher](docs/karten/bruecke.png)

![Kacheln „Fire TV Stick“ und Home-Brücke](docs/tv-kacheln.png)

</details>

## Was geht, was nicht

| System | Android | Stand |
|---|---|---|
| **Fire OS 8** | 11 | getestet (Xiaomi-Fernseher) |
| **Fire OS 7** | 9 | unterstützt |
| **Fire OS 6** | 7.1 | getestet (Stick 4K) |
| **Fire OS 5** | 5.1 | unterstützt |
| Vega OS | – | nicht möglich, keine APKs |

- **Home:** Fire OS erlaubt keinen fremden Launcher. Gimbo erkennt den Start der Amazon-Startseite und legt sich darüber,
  sie muss also installiert bleiben. In den ersten 5 Sekunden nach Home lässt Fire OS keine fremde App nach vorne; so
  lange zeigt Gimbo eine Einblendung, die sich genauso bedienen lässt.
- **Weiterschauen** von Netflix, Disney+ und Prime Video gibt es nicht (keine offene Schnittstelle), „Zuletzt genutzt“ zeigt die Apps.
- **Home-Brücke und Kachel** am Android-TV-Fernseher aktualisieren sich nicht selbst: Einrichtung erneut starten.
- **Uhrzeit** kommt von Fire OS. Fällt ein Fernseher nach jedem Neustart auf New York zurück, nimmt Gimbo die Zeitzone des Wetter-Orts.

<details>
<summary><b>Probleme und Lösungen</b></summary>

<br>

| Was passiert | Lösung |
|---|---|
| Home öffnet weiter die Amazon-Startseite, auch nach einem Fire-OS-Update | Einrichtung erneut starten; was fehlt, zeigt *Zahnrad › System › Einrichtung prüfen*. |
| Einrichtung oder Home-Brücke findet den Stick nicht | Im Router erlauben, dass WLAN-Geräte untereinander kommunizieren (FRITZ!Box: *WLAN › Sicherheit*). |
| Update schlägt mit „anderer Schlüssel“ fehl (sehr alte Version) | In Gimbo *Zahnrad › System › Einstellungen sichern*, dann Einrichtung erneut starten; Gimbo holt die Sicherung zurück. |
| Home-Brücke neu koppeln, auch nach einer Neuinstallation von Gimbo | *Einrichtung prüfen › Home-Brücke* (OK vergisst die Kopplung), dann in der Brücke *Home an den Stick schicken*. |
| Fire-TV-Fernbedienung schaltet den Android-TV-Fernseher nicht ein | Viele Fernseher schalten im Standby Bluetooth ab: Fernbedienung des Fernsehers oder HDMI-CEC nutzen. |

</details>

## Verlässlichkeit

Gimbo installiert nur Updates mit gültiger Gimbo-Signatur. Die Signatur entsteht nur auf dem Rechner des Entwicklers,
nicht bei GitHub; Gimbo, Handy-App und Einrichtungsskripte prüfen sie samt Prüfsumme vor jeder Installation. Jedes
Release läuft vorher durch die automatischen Tests.

## Verbindungen

Kein Konto, keine Werbung, kein Tracking. Gimbo spricht nur mit:

- **Open-Meteo** (`open-meteo.com`): Koordinaten des Wetter-Orts, bei der Ortssuche der Name.
- **Deinen Servern** (Jellyfin, Emby, Kodi, Plex) im Heimnetz; bei Plex zusätzlich **plex.tv** für Anmeldung, Serverliste und, falls nötig, die Plex-Weiterleitung.
- **GitHub** (`api.github.com`, `github.com`): Updates für Gimbo, SmartTube, Jellyfin, Ephyro, Wholphin und Moonlight (abschaltbar).
- **Im Heimnetz:** Home-Brücke und Stick untereinander.

Das Systemprotokoll wird nur gelesen, um Home zu erkennen, und weder gespeichert noch übertragen. Zugangsschlüssel und
Sicherungen bleiben auf dem Gerät.

## Bauen

```sh
./gradlew assembleRelease
```

## Lizenz

[MIT](LICENSE), ohne Gewähr. Mitgelieferte Schriften und Bibliotheken haben eigene Lizenzen
([Drittanbieter-Hinweise](THIRD_PARTY_NOTICES.md)); die Einrichtung lädt bei Bedarf Googles ADB (Platform-Tools), dafür
gelten Googles Bedingungen. Wetterdaten von [Open-Meteo.com](https://open-meteo.com/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)).
Nur auf eigenen Geräten oder mit Erlaubnis des Besitzers verwenden.

Amazon, Fire TV, Fire OS und Prime Video sind Marken von Amazon.com, Inc.; Jellyfin, Plex, Emby, Kodi, Netflix, Disney+,
SmartTube, Wholphin und Moonlight gehören ihren Inhabern. Gimbo Launcher ist ein unabhängiges Projekt ohne Verbindung zu ihnen.

<p align="center"><img src="docs/banner.png" width="760" alt="Gimbo Launcher"></p>
