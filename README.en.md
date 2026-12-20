<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <a href="README.md">Deutsch</a> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <b>English</b>

<img src="docs/icon.png" width="112" alt="Gimbo Launcher">

# Gimbo Launcher

**A calm home screen for Fire TV: clock, weather and your apps as tiles.**

For Fire TV Stick, Cube and Fire TV televisions from Fire OS 5 · free · no ads, no account, no tracking

[Download](../../releases/latest) · [Setup](#setup) · [Features](#features) · [Compatibility](#compatibility) · [Languages](#languages) · [Changelog](CHANGELOG.en.md)

</div>

<p align="center"><picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/en/karten/held.png"><img src="docs/en/karten/held.webp" width="920" alt="Home screen through a day with Time of day &amp; weather: morning, noon, evening and night"></picture></p>

<table>
<tr>
<td width="50%" align="center"><img src="docs/en/karten/start-reihen.png" alt="Home screen with continue watching rows"><br><b>Continue watching</b><br><sub>Jellyfin, Plex and Kodi right on the home screen</sub></td>
<td width="50%" align="center"><img src="docs/en/karten/stile.png" alt="Choose clock and weather style"><br><b>Clock and weather</b><br><sub>many styles, previewed instantly</sub></td>
</tr>
<tr>
<td width="50%" align="center"><img src="docs/en/karten/hintergruende.png" alt="Choose background"><br><b>23 backgrounds</b><br><sub>from calm to Time of day &amp; weather</sub></td>
<td width="50%" align="center"><img src="docs/en/karten/ruhemodus.png" alt="Ambient mode with slideshow"><br><b>Ambient mode</b><br><sub>slideshow of your movies and shows</sub></td>
</tr>
</table>

## Setup

**Easiest:** open [hiarni.github.io/Gimbo-Launcher](https://hiarni.github.io/Gimbo-Launcher/). The page shows the right
way for your phone, computer or Fire TV.

1. **Turn on ADB debugging on the Fire TV:** *Settings › My Fire TV › Developer options › ADB debugging*. If developer
   options are missing, press the device name 7 times under *About*. If the stick sits in an Android TV television,
   also turn on *USB debugging* there ([Home Bridge](#android-tv-televisions-with-a-fire-tv-stick)).
2. **Start setup**, on the same Wi-Fi. The Fire TV is found automatically:
   - **Android phone:** download the app [`Gimbo-Einrichtung.apk`](../../releases/latest/download/Gimbo-Einrichtung.apk),
     install it, open it and tap *Find Fire TV*.
     If Play Protect warns: *Install anyway*.
   - **Windows:** download [`Gimbo-Einrichtung.cmd`](../../releases/latest/download/Gimbo-Einrichtung.cmd) and
     double-click it. If Windows warns (SmartScreen): *More info › Run anyway*.
   - **Mac / Linux:** in the terminal

     ```sh
     curl -fsSL https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.sh | bash
     ```
3. **Allow it on the TV:** tick *Always allow from this computer*, then *OK*. Done: the Home button now opens Gimbo.

<p align="center"><img src="docs/en/handy-app.png" width="680" alt="Gimbo Setup phone app: search, allow on the TV, done"></p>

Setup downloads the latest version, sets every permission that fits the Fire OS version and checks them. If the stick
sits in an Android TV television, that TV gets the Home bridge and the "Fire TV Stick" tile as well. Gimbo shows the
status under *Gear › System › Check setup*; you can run setup again at any time, for example after a Fire OS update.

> **Why a phone or computer?** Fire OS only grants the Home button permissions from outside via ADB, never from the Fire
> TV itself. It is a one-time thing, after that Gimbo fetches its updates by itself.<br>
> **Only the TV around?** Enter `hiarni.github.io/Gimbo-Launcher` in the *Downloader* app. Gimbo gets installed and
> shows the steps with a QR code for your phone.

<details>
<summary><b>Just one device (with IP address)</b></summary>

<br>

The IP address is on the Fire TV under *My Fire TV › About › Network*.

```powershell
irm https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.ps1 -OutFile gimbo-setup.ps1
powershell -ExecutionPolicy Bypass -File gimbo-setup.ps1 <IP-of-the-Fire-TV>
```

```sh
curl -fsSL https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.sh | bash -s <IP-of-the-Fire-TV>
```

Extras: `-Fast` / `--fast` halves the system animations, `-Apk` / `--apk` installs your own APK file.

</details>

<details>
<summary><b>Prefer doing it by hand via ADB</b></summary>

<br>

Download `Gimbo-Launcher-vX.Y.Z.apk` from [Releases](../../releases/latest), then:

```sh
adb connect <IP-of-the-Fire-TV>
adb install -r Gimbo-Launcher-vX.Y.Z.apk
adb shell pm grant dev.hiarni.gimbo.launcher android.permission.READ_LOGS
adb shell appops set dev.hiarni.gimbo.launcher SYSTEM_ALERT_WINDOW allow
adb shell appops set dev.hiarni.gimbo.launcher GET_USAGE_STATS allow
adb shell appops set dev.hiarni.gimbo.launcher REQUEST_INSTALL_PACKAGES allow
adb shell pm grant dev.hiarni.gimbo.launcher android.permission.WRITE_SECURE_SETTINGS
adb shell am force-stop dev.hiarni.gimbo.launcher
```

| Command | What for | Fire OS |
|---|---|---|
| `pm grant … READ_LOGS` | detect the Home button | all |
| `appops set … SYSTEM_ALERT_WINDOW allow` | overlay right after Home | 6 and later (automatic on 5) |
| `appops set … GET_USAGE_STATS allow` | "Recently used" row | all |
| `appops set … REQUEST_INSTALL_PACKAGES allow` | updates from the app | 7 and later; on 5 and 6 use `settings put secure install_non_market_apps 1` instead |
| `appops set … MANAGE_EXTERNAL_STORAGE allow` | restore a backup even after reinstalling | 8, optional |
| `cmd package compile -m speed -f dev.hiarni.gimbo.launcher` | precompile right away (otherwise Fire OS does it in standby) | 6 and later, optional |
| `settings put global window_animation_scale 0.5` (also `transition_…`, `animator_duration_scale`) | halve system animations, `1` restores the default | all, optional |

</details>

### Good to know

- **How Home works:** Fire OS does not allow third-party launchers. Gimbo detects when the Amazon home screen starts and
  covers it immediately, so the Amazon home screen has to stay installed. After switching on and after a restart Gimbo
  comes to the front by itself, an app that is already running stays.
- **Time:** Gimbo shows the Fire TV's time. Some TVs fall back to the New York time zone after every restart and cannot
  be changed; then Gimbo's clock follows the time zone of the weather location.
- **The first 5 seconds:** after Home, Fire OS only lets third-party apps come to the front after 5 seconds. Until then
  Gimbo shows an overlay that works just the same; whatever you pick there opens and stays in front.
- **Updates** come from GitHub by themselves, "Update" then appears at the top right. Gimbo only installs versions
  with a valid Gimbo signature (since 2.1.7), and so does setup from a phone or PC (since 2.1.8). Fire OS asks once to confirm,
  settings and tiles are kept. By hand: *Gear › Updates › Gimbo Launcher*. If there is an update for SmartTube or
  Jellyfin, a button of its own appears next to it ("Update SmartTube" or "2 app updates").
- **From 2.0.x to 2.1.0:** Since 2.1.0 all apps are signed with a new, secret key (the old one was public in the repo).
  The in-app update therefore fails once. To switch:
  1. On the Fire TV in Gimbo: *Gear › System › Back up settings*.
  2. Run the setup (phone app or computer) again. It removes the old version and installs again, but only if the backup is
     less than a day old.
  3. Gimbo restores the backup by itself on first start. Enter the Jellyfin, Plex and Kodi logins once more.

  The setup reinstalls the Home bridge and the "Fire TV Stick" tile the same way. Uninstall the "Gimbo Setup" phone app on
  the phone first, otherwise Android refuses the new one.
- **Fire TV settings** open via *Gear › System › Fire TV settings* or the "Settings" tile in All apps, also via Alexa.
- **Wrong time?** Gimbo uses time and time zone from Fire OS: *Settings › Preferences › Time zone*.

<details>
<summary><b>Questions and problems</b></summary>

<br>

| What happens | Fix |
|---|---|
| Home still opens the Amazon home screen | If a permission is missing, "Set up Home button" appears at the top right: it shows the three steps; simply run setup (phone app or computer) again. |
| The Amazon home screen shows briefly after Home | The overlay is missing: run the script again or `appops set … SYSTEM_ALERT_WINDOW allow`. |
| Home stopped working after a Fire OS update | Fire OS sometimes resets permissions: run the script again. |
| "Recently used" stays empty | The `GET_USAGE_STATS` permission is missing, see *Check setup*. |
| No weather or no updates | Check the network; *Gear › Updates* starts a check by hand. |
| Setup or the Home bridge can't find the stick | The router keeps Wi-Fi devices apart: let them talk to each other (FRITZ!Box: *Wi-Fi › Security › Active Wi-Fi devices may communicate with each other*). |

</details>

## Features

| | |
|---|---|
| **Tiles** | Any app, with name, color and style per tile (Icon, Glass, own image, Banner if the app has one, Gimbo tiles for Jellyfin and SmartTube), freely movable |
| **Clock & weather** | 15 clock and 17 weather styles, freely combinable, with hourly forecast and up to 7 days |
| **Backgrounds** | 23 to choose from, calm to themed (Retro, Cinema, Stadium, Winter, Cherry blossom, Spooky night …), including Time of day following the real sun, optionally with the local weather, and your own image |
| **Continue watching** | Separate rows for Jellyfin, Plex, Emby and Kodi, plus "Recently added" from Jellyfin (or Emby) and "Recently used" with apps like Netflix or Disney+ |
| **Ambient mode** | Gimbo's screensaver: clock and weather on black, your background, a slideshow from continue watching or your own photos; optionally also as the Fire OS screensaver over all apps |
| **All apps** | Every installed app, custom order, rename, hide and uninstall |
| **HDMI inputs** | On Fire TV televisions, pick inputs directly, rename or hide them or add them as tiles |
| **Everything at a glance** | Clock, weather and tiles always fit on one screen; tiles, clock, weather and continue watching scale smoothly on their own |
| **Backup** | All settings including your own images as a file in the Download folder; after a reinstall Gimbo restores it on first start |
| **Updates & setup** | New versions right from the app, also for SmartTube and Jellyfin (from the Appstore by switching to the GitHub version); *Check setup* shows what is missing, the three steps with a QR code and free storage |
| **10 languages** | All texts, date and word clock in the chosen language |

Controls: **☰** or **long-press OK** opens the menu of a tile or app (edit, move, remove), the gear opens the settings, the grid next to it All apps.

<details>
<summary><b>All 15 clock styles</b></summary>

<br>

![Clock styles](docs/en/uhr-stile.png)

</details>

<details>
<summary><b>All 17 weather styles</b></summary>

<br>

![Weather styles](docs/en/wetter-stile.png)

</details>

<details>
<summary><b>More pictures: All apps, edit tile, settings, setup, app updates</b></summary>

<br>

<table>
<tr>
<td width="50%"><img src="docs/en/karten/alle-apps.png" alt="All apps"></td>
<td width="50%"><img src="docs/en/karten/bearbeiten.png" alt="Edit tile"></td>
</tr>
<tr>
<td width="50%"><img src="docs/en/karten/einstellungen.png" alt="Settings"></td>
<td width="50%"><img src="docs/en/karten/einrichtung.png" alt="Check setup"></td>
</tr>
<tr>
<td width="50%"><img src="docs/en/karten/app-updates.png" alt="App updates button and badges on the tiles"></td>
<td width="50%"></td>
</tr>
</table>

</details>

### Backgrounds

![Backgrounds](docs/en/hintergruende-galerie.png)

Under *Gear › Background*. While browsing, the launcher shows each background right away, OK applies, Back discards.
The themed backgrounds move gently: Retro with a grid and sun, Cinema and Stadium with spotlights, Deep sea with
bubbles, Winter with snow, Cherry blossom and Spooky night with falling leaves, Summer night with fireflies.
**Time of day** follows the real position of the sun at the weather location: night with stars, dawn, sunrise, blue
sky, sunset and dusk blend smoothly into each other. **Time of day & weather**
adds the weather: drifting clouds, rain, snow, fog, sheet lightning during thunderstorms, the sun under a clear sky
and at night the moon in its real phase. **Follows tile** takes the colors of the selected tile, **Plain**
stays calm, plus **your own image** (optionally blurred). The color fields drift slowly.

### Ambient mode

After 5, 10 (default) or 30 minutes without a key press, Gimbo becomes a screensaver (*Gear › Ambient mode*, can be turned off):

- **Background:** black, your chosen background dimmed, a slideshow of the images of your continue watching titles or
  **your own photos** (from a photo library in Jellyfin or the pictures on the Fire TV, with album and date)
- **Brightness** bright, medium or dark, optionally **darker at night** (10 pm–6 am)
- Show or hide the **weather**, **clock moves** as burn-in protection: clock, weather and title (as the movie or series logo if the server has one) glide slowly across the screen, the slideshow gently zooms and pans
- **Screen off after** 30 minutes, 1 or 2 hours or never; *Try it now* shows it right away
- **Fire OS screensaver:** if you like, Gimbo registers as the system screensaver and then also appears over apps, for
  example a paused movie (needs a permission setup grants; Fire OS decides when it starts)

<details>
<summary><b>Ambient mode settings</b></summary>

<br>

![Ambient mode settings](docs/en/karten/ruhemodus-seite.png)

</details>

### Continue watching

![Continue watching](docs/en/karten/weiterschauen.png)

Each source gets its own row below the tiles. When a row has focus, clock and weather shrink and the title's image
fills the background; with two or more rows the home screen glides up as you scroll down.
Set up, reorder and switch off under *Gear › Continue watching*, where you can also set the **blur** of the title
image (off, light, medium, strong), plus the **number** of titles (separately for Continue watching and Recently added, 1–30) and a dark **panel behind the rows**.

**Recently added** shows new, unwatched movies and episodes from your Jellyfin or Emby server: next to Continue watching
(move across at the edge with the D-pad), as its own row below or with a switcher in the same row, as posters or landscape.

| Source | Setup | Opens |
|---|---|---|
| **Jellyfin** | Server is found on the home network, sign in with Quick Connect or password (Jellyfin 10.8 or newer) | the title directly in the Jellyfin app |
| **Plex** | Enter the code at [plex.tv/link](https://plex.tv/link), pick a server if you have several | the title in the Plex app |
| **Emby** | Server is found on the home network, sign in with user and password | the Emby app |
| **Kodi** | Allow *Settings › Services › Control › Allow remote control via HTTP* in Kodi, then enter address and port (usually `127.0.0.1:8080`) | Kodi and resumes playback |
| **Recently used** | Nothing else, setup grants it | the app, for example Netflix, Disney+ or Prime Video |

Netflix, Disney+ and Prime Video offer no open interface for their "continue watching"; "Recently used" therefore
shows the apps themselves. The Kodi list updates while Kodi runs in the background.

### HDMI inputs

<details>
<summary><b>Picture: choosing inputs</b></summary>

<br>

![HDMI inputs](docs/en/karten/eingaenge.png)

</details>

On televisions with built-in Fire TV an HDMI button appears at the top right. It lists the inputs with the name the
device reports via HDMI-CEC (such as "PlayStation 5") and shows whether it is switched on. One click shows the input,
Back returns to the launcher. Under *Set up inputs* you can rename, hide or add inputs as tiles and hide the port
("HDMI 2") next to the name. The Fire TV Stick has no inputs.

### Android TV televisions with a Fire TV Stick

If the stick is plugged into an Android TV television (such as Medion, Philips, TCL) and the Fire TV remote is paired
with the TV, Home otherwise opens the TV's own menu. The **Gimbo Home Bridge** runs on the TV and sends Home over Wi-Fi
to Gimbo on the stick while its HDMI input is shown. **Press Home twice quickly** for the TV's home screen; on all other
inputs Home works as usual. On the first Home press, bridge and stick pair with a key of their own; from then on the
stick only accepts Home from this bridge (to pair again: *Gear › System › Check setup › Home bridge*, OK forgets the pairing;
then press *Send Home to the stick* in the bridge).

**Setup:** the normal [setup](#setup) takes care of it. On the TV also turn on *USB debugging* (*Settings › System ›
About*: press *Build* 7 times, then *Developer options › USB debugging*). The phone app or computer finds the TV and the
stick together, then "Allow" on both devices. Bridge and tile only go onto the TV if a Fire TV is found on the Wi-Fi too.

**Updates:** bridge and tile do not update themselves. For a new version, simply run setup again.

Only set up the TV, with its IP:

```powershell
powershell -ExecutionPolicy Bypass -File gimbo-setup.ps1 <IP-of-the-TV> -Bridge
```

```sh
curl -fsSL https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.sh | bash -s <IP-of-the-TV> --bridge
```

The bridge picks the stick's input and the stick on the network by itself (otherwise pick them on the TV); test with
"Send Home to the stick".

If the TV comes up on its own home screen when switched on, the bridge switches to the stick by itself (can be turned
off under *When the TV turns on*). Setup also installs the small **Fire TV Stick** app: a tile that switches
straight to the stick's input and can be added to the favourite apps on the TV's home screen.

<details>
<summary><b>Picture: tiles on the TV's home screen</b></summary>

<br>

![The "Fire TV Stick" and Home bridge tiles](docs/tv-kacheln.png)

</details>

<details>
<summary><b>By hand via ADB</b></summary>

<br>

`Gimbo-TV-Home-Bridge.apk` and `Gimbo-TV-Stick-Tile.apk` are attached to every [release](../../releases/latest).

```sh
adb connect <IP-of-the-TV>
adb install -r Gimbo-TV-Home-Bridge.apk
adb install -r Gimbo-TV-Stick-Tile.apk   # optional: "Fire TV Stick" tile
adb shell pm grant dev.hiarni.gimbo.bridge android.permission.READ_LOGS
adb shell settings put secure enabled_accessibility_services dev.hiarni.gimbo.bridge/dev.hiarni.gimbo.bridge.BridgeService
# replaces other active accessibility services; the setup script (--bridge) appends instead
adb shell settings put secure accessibility_enabled 1
```

Many Android TV televisions turn Bluetooth off in standby. A Fire TV remote paired with the TV then can't switch it on;
use the TV's own remote or HDMI-CEC from the stick for that.

</details>

## Compatibility

| System | Android | Devices (examples) | Status |
|---|---|---|---|
| **Fire OS 8** | 11 | newer Fire TV Sticks and Fire TV televisions | tested (Xiaomi TV) |
| **Fire OS 7** | 9 | Fire TV Stick (3rd gen), Stick Lite, Cube (2nd gen), many televisions | supported |
| **Fire OS 6** | 7.1 | Fire TV Stick 4K (1st gen), Cube (1st gen), older televisions | tested (Stick 4K) |
| **Fire OS 5** | 5.1 | older Fire TV Sticks and boxes | supported |
| Vega OS | – | some devices from 2025 | not possible, no APKs |

Older devices lack some of today's root certificates; Gimbo brings them along so weather and updates work there too.
The Home Bridge runs on Android TV televisions from Android 5.1.

## Languages

Deutsch · English · Français · Español · Italiano · Português · Nederlands · Polski · Русский · 日本語

Switch under *Gear › System › Language*. With "System" the launcher follows the Fire TV language; if it isn't
available, English is shown. German and English live in the code, the other translations are JSON files in
[`app/src/main/resources/i18n`](app/src/main/resources/i18n), improvements are welcome.

## Privacy

No account, no ads, no tracking. Data only leaves the Fire TV for:

- **Weather:** the coordinates of the chosen location are sent to [Open-Meteo](https://open-meteo.com/); place search sends the name you type and the app language.
- **Continue watching:** connections only to your own servers (Jellyfin, Emby, Kodi), for Plex also to plex.tv for
  sign-in, the server list and, if the server can only be reached that way, the Plex relay. Only access tokens (for
  Kodi user name and password) and the last loaded list are stored locally. Usage statistics for
  "Recently used" are only read on the Fire TV.
- **Updates:** the latest version is looked up on GitHub and the APK is downloaded from there, for app updates also
  for SmartTube and Jellyfin. Can be turned off under *Gear › Updates* or *Gear › Updates › App updates*.
- **Photos in ambient mode:** only from your own Jellyfin server or the pictures on the Fire TV, nothing is uploaded.
- **Home Bridge:** only messages within your home network between TV and stick.

The system log (`READ_LOGS`) is only read to detect when the Amazon home screen starts (the Home Bridge on the TV only
reads the input currently shown from it) and is neither stored nor transmitted. Backups stay as a file in the Download folder.

## Build

```sh
./gradlew assembleRelease
```

Every push to `main` builds the APKs; a new version number is published as a release.

<p align="center"><img src="docs/banner.png" width="760" alt="Gimbo Launcher"></p>

## License

The code is licensed under the [MIT License](LICENSE). Bundled fonts and libraries have their own licenses, see
[third-party notices](THIRD_PARTY_NOTICES.md). Weather data by [Open-Meteo.com](https://open-meteo.com/)
([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)).

Amazon, Fire TV, Fire OS and Prime Video are trademarks of Amazon.com, Inc. Jellyfin, Plex, Emby, Kodi, Netflix,
Disney+, SmartTube and other names belong to their respective owners. Gimbo Launcher is an independent project and is not affiliated with any of them.
