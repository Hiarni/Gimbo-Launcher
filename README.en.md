<div align="center">

<img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1e9-1f1ea.svg" width="18" alt="DE"> <a href="README.md">Deutsch</a> &nbsp;·&nbsp; <img src="https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/svg/1f1ec-1f1e7.svg" width="18" alt="GB"> <b>English</b>

<img src="docs/icon.png" width="112" alt="Gimbo Launcher">

# Gimbo Launcher

**A calm home screen for Fire TV: clock, weather and your apps as tiles.**

For Fire TV Stick, Cube and Fire TV televisions from Fire OS 5 · free · no ads, account or tracking

![Version](https://img.shields.io/github/v/release/Hiarni/Gimbo-Launcher?label=Version&color=5b6cff)
![Fire TV](https://img.shields.io/badge/Fire_TV-Fire_OS_5%2B-ff9900?logo=data:image/svg%2Bxml;base64,PHN2ZyB4bWxucz0naHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmcnIHZpZXdCb3g9JzAgMCAyNCAyNCcgZmlsbD0nd2hpdGUnPjxwYXRoIGQ9J004IDJsNCAzIDQtMyAxIDEtMyAzaDZhMSAxIDAgMCAxIDEgMXYxMmExIDEgMCAwIDEtMSAxSDRhMSAxIDAgMCAxLTEtMVY3YTEgMSAwIDAgMSAxLTFoNkw3IDN6TTUgOHYxMGgxNFY4eicvPjwvc3ZnPg%3D%3D&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-7f52ff?logo=kotlin&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-f5a623)

[**Download APK**](../../releases/latest) · [**All versions**](../../releases) · [**Changelog**](CHANGELOG.en.md)

</div>

<p align="center"><picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/en/karten/held.png"><img src="docs/en/karten/held.webp" width="920" alt="Home screen through a day with Time of day &amp; weather: morning, noon, evening and night"></picture></p>

<table>
<tr>
<td width="50%" align="center"><img src="docs/en/karten/start-reihen.png" alt="Home screen with continue watching rows"><br><b>Continue watching</b><br><sub>Jellyfin, Plex, Emby and Kodi right on the home screen</sub></td>
<td width="50%" align="center"><img src="docs/en/karten/stile.png" alt="Choose clock and weather style"><br><b>Clock and weather</b><br><sub>many styles, previewed instantly</sub></td>
</tr>
<tr>
<td width="50%" align="center"><img src="docs/en/karten/hintergruende.png" alt="Choose background"><br><b>23 backgrounds</b><br><sub>from calm to Time of day &amp; weather</sub></td>
<td width="50%" align="center"><img src="docs/en/karten/ruhemodus.png" alt="Ambient mode with slideshow"><br><b>Ambient mode</b><br><sub>slideshow of your movies and shows</sub></td>
</tr>
</table>

## Setup

**Easiest:** open [hiarni.github.io/Gimbo-Launcher](https://hiarni.github.io/Gimbo-Launcher/), the page shows the right
way on a phone, PC or Fire TV.

1. **Turn on ADB debugging on the Fire TV:** *Settings › My Fire TV › Developer options › ADB debugging*
   (no developer options: press the device name under *About* 7 times).
2. **Start the setup** on the same Wi-Fi; the Fire TV is found by itself:
   - **Android phone** (Android 7 or later): install [`Gimbo-Einrichtung.apk`](../../releases/latest/download/Gimbo-Einrichtung.apk),
     open it, tap *Find Fire TV* (if Play Protect warns: *Install anyway*).
   - **Windows:** double-click [`Gimbo-Einrichtung.cmd`](../../releases/latest/download/Gimbo-Einrichtung.cmd)
     (if SmartScreen warns: *More info › Run anyway*).
   - **Mac / Linux:** `curl -fsSL https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.sh | bash`
3. **"Allow" on the TV** with *Always allow* ticked. Done: Home now opens Gimbo.

<p align="center"><img src="docs/en/handy-app.png" width="680" alt="Gimbo Setup phone app: search, allow on the TV, done"></p>

The setup downloads the latest version, sets all permissions for your Fire OS version and checks them; you can run it
again at any time. Fire OS only grants the Home button rights from outside via ADB, so a phone or PC is needed once;
after that Gimbo updates itself. Only the TV around? Enter `hiarni.github.io/Gimbo-Launcher` in the *Downloader* app.

<details>
<summary><b>A specific device, or by hand via ADB</b></summary>

<br>

```powershell
irm https://raw.githubusercontent.com/Hiarni/Gimbo-Launcher/main/setup/gimbo-setup.ps1 -OutFile gimbo-setup.ps1
powershell -ExecutionPolicy Bypass -File gimbo-setup.ps1 <IP-of-the-Fire-TV>
```

`-Fast` / `--fast` halves the system animations, `-Apk` / `--apk` installs your own APK, `-Bridge` / `--bridge` sets up
an Android TV television. By hand with `Gimbo-Launcher.apk` from the [release](../../releases/latest):

```sh
adb connect <IP-of-the-Fire-TV>
adb install -r Gimbo-Launcher.apk
adb shell pm grant dev.hiarni.gimbo.launcher android.permission.READ_LOGS
adb shell appops set dev.hiarni.gimbo.launcher SYSTEM_ALERT_WINDOW allow
adb shell appops set dev.hiarni.gimbo.launcher GET_USAGE_STATS allow
adb shell appops set dev.hiarni.gimbo.launcher REQUEST_INSTALL_PACKAGES allow
adb shell pm grant dev.hiarni.gimbo.launcher android.permission.WRITE_SECURE_SETTINGS
adb shell am force-stop dev.hiarni.gimbo.launcher
```

| Permission | What for |
|---|---|
| `READ_LOGS` | detect the Home button |
| `SYSTEM_ALERT_WINDOW` | overlay right after Home (Fire OS 5: automatic) |
| `GET_USAGE_STATS` | "Recently used" row |
| `REQUEST_INSTALL_PACKAGES` | updates from the app (Fire OS 5/6: `settings put secure install_non_market_apps 1`) |
| `WRITE_SECURE_SETTINGS` | Gimbo as Fire OS screensaver |
| `MANAGE_EXTERNAL_STORAGE` | optional, Fire OS 8: restore the backup after a reinstall (Fire OS 6/7: `READ_EXTERNAL_STORAGE`) |

</details>

## Features

| | |
|---|---|
| **Tiles** | Any app with name, colour and look (icon, glass, own picture, banner), freely movable; tiles and covers with round or square corners |
| **Clock & weather** | 15 clock and 17 weather styles, hourly forecast and up to 7 days |
| **Backgrounds** | 23 to choose from, including Time of day following the real sun, optionally with the local weather, and your own picture |
| **Continue watching** | Rows for Jellyfin (also with Ephyro), Plex, Emby and Kodi, "Recently added" and "Recently used" (Netflix, Disney+ …) |
| **Ambient mode** | Clock and weather over black, the background or a slideshow of movies, shows or your own photos (Jellyfin, Fire TV), with burn-in protection; optionally as Fire OS screensaver |
| **All apps** | Sort, rename, hide, uninstall |
| **HDMI inputs** | On Fire TV televisions pick, rename or pin them as tiles |
| **Home bridge** | If the stick sits in an Android TV television, the bridge there sends Home to Gimbo; Home twice opens the TV's home screen |
| **Backup** | All settings including pictures as a file; after a reinstall it comes back by itself |
| **Updates** | For Gimbo, SmartTube, Jellyfin, Ephyro, Wholphin and Moonlight right from the app; Gimbo runs at full speed right afterwards |
| **10 languages** | Deutsch, English, Français, Español, Italiano, Português, Nederlands, Polski, Русский, 日本語 ([translations](app/src/main/resources/i18n)) |

Controls: **☰** or **long OK** opens a tile's menu, the gear the settings, the grid All apps.

<details>
<summary><b>More pictures</b></summary>

<br>

![Clock styles](docs/en/uhr-stile.png)

![Weather styles](docs/en/wetter-stile.png)

![Backgrounds](docs/en/hintergruende-galerie.png)

<table>
<tr>
<td width="50%"><img src="docs/en/karten/weiterschauen.png" alt="Continue watching"></td>
<td width="50%"><img src="docs/en/karten/ruhemodus-seite.png" alt="Ambient mode settings"></td>
</tr>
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
<td width="50%"><img src="docs/en/karten/eingaenge.png" alt="Choose HDMI input"></td>
</tr>
</table>

![“Fire TV Stick” and Home bridge tiles](docs/tv-kacheln.png)

</details>

## What works, what doesn't

| System | Android | Status |
|---|---|---|
| **Fire OS 8** | 11 | tested (Xiaomi TV) |
| **Fire OS 7** | 9 | supported |
| **Fire OS 6** | 7.1 | tested (Stick 4K) |
| **Fire OS 5** | 5.1 | supported |
| Vega OS | – | not possible, no APKs |

- **Home:** Fire OS doesn't allow other launchers. Gimbo detects the Amazon home screen starting and covers it, so it
  must stay installed. For the first 5 seconds after Home, Fire OS lets no other app to the front; until then Gimbo
  shows an overlay that works the same way.
- **Continue watching** from Netflix, Disney+ and Prime Video isn't possible (no open interface), "Recently used" shows the apps.
- **Home bridge and tile** on the Android TV television don't update themselves: run the setup again.
- **Time** comes from Fire OS. If a TV falls back to New York after every restart, Gimbo uses the weather place's time zone.

<details>
<summary><b>Problems and fixes</b></summary>

<br>

| What happens | Fix |
|---|---|
| Home still opens the Amazon home screen, also after a Fire OS update | Run the setup again; *Gear › System › Check setup* shows what is missing. |
| Setup or Home bridge can't find the stick | Allow Wi-Fi devices to talk to each other in the router (FRITZ!Box: *Wi-Fi › Security*). |
| Update fails with "different key" (very old version) | In Gimbo *Gear › System › Back up settings*, then run the setup again; Gimbo restores the backup. |
| Pair the Home bridge again, also after reinstalling Gimbo | *Check setup › Home bridge* (OK forgets the pairing), then *Send Home to the stick* in the bridge. |
| The Fire TV remote can't turn on the Android TV television | Many TVs turn off Bluetooth in standby: use the TV's remote or HDMI-CEC. |

</details>

## Reliability

Gimbo only installs updates with a valid Gimbo signature. The signature is made only on the developer's computer, not
on GitHub; Gimbo, the phone app and the setup scripts check it together with the checksum before every install. Every
release first passes the automated tests.

## Connections

No account, no ads, no tracking. Gimbo only talks to:

- **Open-Meteo** (`open-meteo.com`): coordinates of the weather place, the name when searching for a place.
- **Your servers** (Jellyfin, Emby, Kodi, Plex) on the home network; for Plex also **plex.tv** for sign-in, the server list and, if needed, the Plex relay.
- **GitHub** (`api.github.com`, `github.com`): updates for Gimbo, SmartTube, Jellyfin, Ephyro, Wholphin and Moonlight (can be turned off).
- **On the home network:** the Home bridge and the stick with each other.

The system log is only read to detect Home and is neither stored nor sent. Access tokens and backups stay on the device.

## Building

```sh
./gradlew assembleRelease
```

## License

[MIT](LICENSE), without warranty. Bundled fonts and libraries have their own licenses
([third-party notices](THIRD_PARTY_NOTICES.md)); the setup downloads Google's ADB (platform-tools) when needed, Google's
terms apply to it. Weather data by [Open-Meteo.com](https://open-meteo.com/) ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)).
Only use it on your own devices or with the owner's permission.

Amazon, Fire TV, Fire OS and Prime Video are trademarks of Amazon.com, Inc.; Jellyfin, Plex, Emby, Kodi, Netflix, Disney+,
SmartTube, Wholphin and Moonlight belong to their owners. Gimbo Launcher is an independent project not affiliated with them.

<p align="center"><img src="docs/banner.png" width="760" alt="Gimbo Launcher"></p>
