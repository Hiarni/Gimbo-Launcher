<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <a href="README.md">Deutsch</a> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <b>English</b>

<img src="docs/icon.png" width="112" alt="Gimbo Launcher">

# Gimbo Launcher

**A calm home screen for Fire TV: clock, weather and your apps as tiles.**

[Download](../../releases/latest) · [Setup](#setup) · [Features](#features) · [Backgrounds](#backgrounds) · [Languages](#languages) · [Changelog](CHANGELOG.en.md)

</div>

![Home screen](docs/en/start.png)

## Setup

Download `Gimbo-Launcher-vX.Y.Z.apk` from [Releases](../../releases/latest) and install it once via ADB
(on the Fire TV, turn on *Developer options › ADB debugging*):

```sh
adb connect <fire-tv-ip>
adb install -r Gimbo-Launcher-vX.Y.Z.apk
adb shell pm grant dev.hiarni.gimbo.launcher android.permission.READ_LOGS
adb shell appops set dev.hiarni.gimbo.launcher SYSTEM_ALERT_WINDOW allow
adb shell appops set dev.hiarni.gimbo.launcher REQUEST_INSTALL_PACKAGES allow
adb shell appops set dev.hiarni.gimbo.launcher GET_USAGE_STATS allow
adb shell am force-stop dev.hiarni.gimbo.launcher
```

After that, the Home button opens Gimbo Launcher. Fire OS does not allow third-party launchers, so the app detects
when the Amazon home screen starts and immediately covers it. After Home, Fire OS only lets third-party apps come to
the front after 5 seconds; until then Gimbo shows an overlay that works just the same. Whatever you pick there opens
and stays in front.

**Updates** are fetched by the launcher itself: every few hours and right after each update it looks for a new version on GitHub, and "Update"
appears at the top right. One click shows what's new, downloads and installs it; Fire OS asks once for
confirmation, then the launcher restarts. Manually: Gear › Info › Updates. Settings and tiles are kept.
`adb install -r` followed by `am force-stop` still works too.

> Fire TV with Fire OS only. Devices running Vega OS cannot install APKs.

**Optional, for backups on Fire OS 8:** After a reinstall the app is otherwise no longer allowed to read an older backup
in the Download folder. With this permission restoring still works:

```sh
adb shell appops set dev.hiarni.gimbo.launcher MANAGE_EXTERNAL_STORAGE allow
```

**Optional, for more speed:** The launcher ships with a startup profile, so after every installation Fire OS compiles
it ahead of time by itself once the Fire TV is in standby. The first command does this right away. The other three
halve the system animations of the whole Fire TV (use `1` instead of `0.5` to restore the default).

```sh
adb shell cmd package compile -m speed -f dev.hiarni.gimbo.launcher
adb shell settings put global window_animation_scale 0.5
adb shell settings put global transition_animation_scale 0.5
adb shell settings put global animator_duration_scale 0.5
```

## Features

| | |
|---|---|
| **Tiles** | Any app, with name, color and style per tile (Gimbo, Banner, Icon, Glass, own image) |
| **Clock & weather** | 15 clock and 17 weather styles, freely combinable, with hourly forecast and up to 7 days |
| **Backgrounds** | 13 to choose from, including Time of day following the real position of the sun and your own image, previewed while choosing, see [Backgrounds](#backgrounds) |
| **Everything at a glance** | Clock, weather and tiles always fit on one screen and scale smoothly |
| **All apps** | Every installed app, custom order, rename, hide and uninstall apps |
| **HDMI inputs** | On Fire TV televisions, pick inputs directly, rename or hide them or add them as tiles, optionally without the port name |
| **Continue watching** | Separate rows for Jellyfin, Plex, Emby and Kodi, plus "Recently used" with apps like Netflix or Disney+; sortable and individually switchable |
| **Ambient mode** | After a while without input, only clock and weather remain |
| **Backup** | All settings including your own images as a file in the Download folder |
| **Updates** | New versions right from the app, checked automatically or by hand |
| **10 languages** | All texts, date and word clock in the chosen language, see [Languages](#languages) |

Controls: **☰** or **long-press OK** opens a tile's menu, the gear opens the settings.

<table>
<tr>
<td width="50%"><img src="docs/en/stile.png" alt="Choose clock and weather style"></td>
<td width="50%"><img src="docs/en/hintergruende.png" alt="Choose background"></td>
</tr>
<tr>
<td width="50%"><img src="docs/en/alle-apps.png" alt="All apps"></td>
<td width="50%"><img src="docs/en/bearbeiten.png" alt="Edit tile"></td>
</tr>
<tr>
<td width="50%"><img src="docs/en/einstellungen.png" alt="Settings"></td>
<td width="50%"><img src="docs/en/start-reihen.png" alt="Home screen with continue watching rows"></td>
</tr>
</table>

## Backgrounds

![Backgrounds](docs/en/hintergruende-galerie.png)

Under gear › Background. While browsing, the launcher shows each background right away, OK applies, Back discards.
**Time of day** follows the real position of the sun at the weather location: night with stars, dawn, sunrise, blue
sky, sunset and dusk blend smoothly into each other. **Follows tile** takes the colors of the selected tile, **Plain**
stays calm, plus **your own image** (optionally blurred). The color fields drift slowly and hold still while you use
the remote.

## Continue watching

![Continue watching](docs/en/weiterschauen.png)

Every source gets its own row below the tiles, titled "Continue watching" with the source shown small next to it. With two or more rows the home
screen slides up as you scroll down, clock and weather shrink, and you can browse the rows from top to bottom. Set it up
under Gear › Continue watching; that's also where you reorder and switch off rows.

| Source | Setup | Opens |
|---|---|---|
| **Jellyfin** | Server is found on your home network, sign-in via Quick Connect or password (Jellyfin 10.8 or later) | the title directly in the Jellyfin app |
| **Plex** | Enter the code at [plex.tv/link](https://plex.tv/link), the server is picked automatically | the Plex app |
| **Emby** | Server is found on your home network, sign-in with username and password | the Emby app |
| **Kodi** | In Kodi allow *Settings › Services › Control › Allow remote control via HTTP*, then enter address and port (usually `127.0.0.1:8080`) | Kodi and resumes playback |
| **Recently used** | Nothing else, the permission is part of the setup commands above | the app, for example Netflix, Disney+ or Prime Video |

Netflix, Disney+ and Prime Video don't offer an open interface for their "Continue watching". "Recently used" therefore
shows the apps themselves; one click opens them with their own continue-watching list. The Kodi list updates while Kodi
is running in the background; otherwise the launcher shows the last known state.

## HDMI inputs

![HDMI inputs](docs/en/eingaenge.png)

On televisions with built-in Fire TV an HDMI button appears at the top right. It lists the inputs with the name the
device reports via HDMI-CEC (such as "PlayStation 5") and shows whether it is switched on. One click shows the input,
Back returns to the launcher. Under *Set up inputs* you can rename, hide or add inputs as tiles to the home screen; the
button can be switched off there too, and the port ("HDMI 2") next to the name can be hidden so only your own name shows. The Fire TV Stick has no inputs, so nothing changes there.

## Android TV televisions with a Fire TV Stick

If the stick is plugged into an Android TV television (such as Medion, Philips, TCL) and the Fire TV remote is paired
with the TV, Home otherwise opens the TV's own menu. The **Gimbo Home Bridge** (`Gimbo-TV-Home-Bridge.apk`, attached to
every [release](../../releases/latest)) runs on the TV and sends Home over Wi-Fi to Gimbo Launcher on the stick while
its HDMI input is shown. **Press Home twice quickly** for the TV's home screen; on all other inputs Home works as usual.
Other devices with Gimbo are not affected.

Once via ADB on the **TV** (turn on *Developer options › USB debugging* there, the IP is in the TV's network settings):

```sh
adb connect <IP-of-the-TV>
adb install -r Gimbo-TV-Home-Bridge.apk
adb shell pm grant dev.hiarni.gimbo.bridge android.permission.READ_LOGS
adb shell settings put secure enabled_accessibility_services dev.hiarni.gimbo.bridge/dev.hiarni.gimbo.bridge.BridgeService
adb shell settings put secure accessibility_enabled 1
```

Then open the *Gimbo Home Bridge* app on the TV, pick the stick's input and the stick it found, and test it with
"Send Home to the stick". On the stick, Gimbo Launcher 1.19.0 or newer with the Home button set up is all it needs.

> Note: many Android TV televisions turn Bluetooth off in standby. A Fire TV remote paired with the TV then can't switch
> it on; use the TV's own remote or HDMI-CEC from the stick for that.

## Languages

Deutsch · English · Français · Español · Italiano · Português · Nederlands · Polski · Русский · 日本語

Switch under Gear › System › Language. With "System" the launcher follows the Fire TV language; if that one isn't
included, English is shown. The translations are JSON files in
[`app/src/main/resources/i18n`](app/src/main/resources/i18n), improvements are welcome. If a text is missing there,
the app shows the English version.

## Privacy

No account, no ads, no tracking. Data only leaves the Fire TV for:

- **Weather:** the coordinates of the chosen location are sent to [Open-Meteo](https://open-meteo.com/); place search sends the name you type and the app language.
- **Continue watching:** connections only to your own servers (Jellyfin, Emby, Kodi). For Plex also to plex.tv for
  sign-in and the server list. Only access tokens and the last loaded list are stored locally. Usage statistics for
  "Recently used" are only read on the Fire TV.
- **Updates:** the latest version is looked up on GitHub and the APK is downloaded from there. Can be turned off
  under Gear › Info › Check for updates automatically.

The system log (`READ_LOGS`) is only read to detect when the Amazon home screen starts and is neither stored nor
transmitted. Backups stay as a file in the Download folder.

## Build

```sh
./gradlew assembleRelease
```

Every push to `main` builds the APK and publishes it as a release.

## License

The code is licensed under the [MIT License](LICENSE). Bundled fonts and libraries have their own licenses, see
[third-party notices](THIRD_PARTY_NOTICES.md). Weather data by [Open-Meteo.com](https://open-meteo.com/)
([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)).

Amazon, Fire TV, Fire OS and Prime Video are trademarks of Amazon.com, Inc. Jellyfin, Plex, Emby, Kodi, Netflix,
Disney+, SmartTube and other names belong to their respective owners. Gimbo Launcher is an independent project and is not affiliated with any of them.
