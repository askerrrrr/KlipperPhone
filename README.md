# KlipperPhone

[![License: AGPL v3](https://img.shields.io/badge/License-AGPL_v3-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B-green.svg)](https://developer.android.com)
[![Latest release](https://img.shields.io/github/v/release/askerrrrr/KlipperPhone)](https://github.com/askerrrrr/KlipperPhone/releases)

**KlipperPhone** is an unofficial Android interpretation of the
[KlipperScreen](https://github.com/KlipperScreen/KlipperScreen) interface,
written in Kotlin and Jetpack Compose. It connects to **Moonraker** (Klipper)
over WebSocket/JSON-RPC and recreates the original layout: the temperature
status bar, the action sidebar, menu grids, the on-screen keypad, printer
control panels, themes and localization.

KlipperPhone is **not affiliated with** Klipper, Moonraker or the KlipperScreen
team. It is distributed under the **GNU AGPL-3.0** license.

## Installation

Download the latest APK from
[**Releases**](https://github.com/askerrrrr/KlipperPhone/releases):

```text
KlipperPhone-0.1.0.apk
```

Requirements:

- Android 8.0 (API 26) or newer;
- a printer running Klipper with Moonraker reachable on the local network.

Use **Demo mode** to explore the interface without a printer.

## Screenshots

| Main | Move | Temperature |
|---|---|---|
| ![](docs/screenshots/01-main.png) | ![](docs/screenshots/02-move.png) | ![](docs/screenshots/03-temperature.png) |

| Extrude | More | Leds |
|---|---|---|
| ![](docs/screenshots/04-extrude.png) | ![](docs/screenshots/05-more.png) | ![](docs/screenshots/06-leds.png) |

| Input Shaper | Bed Mesh | Bed Level |
|---|---|---|
| ![](docs/screenshots/07-input-shaper.png) | ![](docs/screenshots/08-bed-mesh.png) | ![](docs/screenshots/09-bed-level.png) |

| Settings | Themes | Print files |
|---|---|---|
| ![](docs/screenshots/10-settings.png) | ![](docs/screenshots/11-themes.png) | ![](docs/screenshots/12-files.png) |

| Print Status | | |
|---|---|---|
| ![](docs/screenshots/13-print-status.png) | | |

## Features

- **Moonraker connection** — host, port `7125`, optional API key.
- **Demo mode** — a fully local printer emulator for trying the UI without
  Klipper.
- **Main Menu** — temperatures, heater graph with target lines, and the
  Move / Temperature / Extrude / More / Print panel grid.
- **Move** — X/Y/Z movement, steps from `.1` to `50 mm`, axis homing, motor
  disable with confirmation, live coordinates.
- **Extrude** — extrude / retract / load / unload, distance and speed selection,
  minimum extruder temperature check.
- **Temperature** — heater list, graph, numeric keypad, PID calibration,
  PLA / ABS / PETG / FLEX presets, cooldown, step adjustment.
- **Print Status** — progress, layer, `current / target` temperatures, live
  speed and volumetric flow, Z, fan, elapsed/remaining time, filament usage,
  print thumbnail when supplied by Moonraker, Pause/Resume/Cancel. Tapping an
  indicator opens its details panel.
- **Bed Mesh** — bed map with deviation color scale, cell values, profiles
  (load/delete), calibration and clearing.
- **Bed Level** — 3×3 screw layout for `[bed_screws]` and
  `[screws_tilt_adjust]`: move the nozzle to a screw, lower it to `probe_height`
  for the paper test, run `SCREWS_TILT_CALCULATE`, show adjustment results on
  the buttons, disable motors.
- **Z Calibrate** — Z position, saved/new probe offset, raise/lower with
  `.01 … 5 mm` steps, Start (`PROBE_CALIBRATE` / `Z_ENDSTOP_CALIBRATE`),
  Accept and Abort.
- **Print / Gcodes** — Moonraker file list with thumbnails and print times,
  sorting by name/date, confirmed print start.
- **Macros** — every `gcode_macro` from the Klipper configuration; macros
  starting with `_` are hidden.
- **Console** — Klipper output and G-code input.
- **Fan** — fan speed sliders.
- **Leds** — LED device selection, RGB/RGBW channel sliders, color preview and
  On/Off presets (`SET_LED`).
- **Pins** — `output_pin` and `pwm_tool` switches and PWM sliders with a reset
  button (`SET_PIN`).
- **Input Shaper** — X/Y shaper frequencies and types, manual adjustment,
  `SHAPER_CALIBRATE` (X/Y/Both) with ADXL detection and recommendations,
  saving through `SAVE_CONFIG`.
- **Themes** — Material Dark, Material Darker, Material Light and Z-Bolt;
  selectable in **KlipperPhone → Theme** and saved in `KlipperPhone.conf`.
- **KlipperPhone settings** — Font Size, Screen Power Off Time (normal and
  printing), Confirm Emergency Stop, Macro shortcut on sidebar and
  Auto-open Extrude On Pause. Values are stored in `KlipperPhone.conf`.
- **Limits** — max velocity, acceleration, minimum cruise ratio and square
  corner velocity.
- **Fine Tuning** — three Z offset / Speed / Extrusion columns like in
  KlipperScreen, reset buttons, step adjustment, `.01/.05 mm`, 5/25 % and
  1/2 %, using `SET_GCODE_OFFSET Z_ADJUST`, `M220` and `M221`.
- **Power / System** — Klipper and firmware restart, host reboot/shutdown,
  Moonraker/Klipper information.
- **Notifications** — Moonraker warnings and Klipper errors.
- **Network** — opens the Android system Wi-Fi settings.
- **Language** — 32 KlipperScreen languages in
  **KlipperPhone → Appearance**; the selection is saved as `language`.
- **Update** — Moonraker Update Manager: version checks, Klipper/Moonraker/
  system package/client updates, Full Update, git repository recovery and
  service restart.
- **Splash screen** — KlipperScreen-style screen shown when Moonraker is
  reachable but Klipper is starting, shut down or in an error state.
- Full-screen landscape UI, hidden system bars and `KEEP_SCREEN_ON`.

## Not implemented yet

These menu entries either open a placeholder or are hidden when the
corresponding object is not configured:

- Power devices, Camera;
- Spoolman;
- user CSS themes, a custom on-screen keyboard and sound notifications;
- landscape orientation only (like a typical printer display);
- Bed Level rotation/inversion (`screw_rotation`, `invert_x/y`).

## Configuration

KlipperPhone supports a `KlipperPhone.conf` file in the original project's
style. The `KlipperPhone` folder and the file are created automatically at the
root of the storage volume Android uses for the app — internal storage or an SD
card:

```text
/storage/emulated/0/KlipperPhone/KlipperPhone.conf
/storage/XXXX-XXXX/KlipperPhone/KlipperPhone.conf
```

Android storage permission is required:

- Android 8–10 — file access permission;
- Android 11+ — **All files access**.

If permission has not been granted yet, the app keeps working with a temporary
copy and shows an **Access** button on the configuration screen.

Open the configuration screen:

**More → KlipperPhone → Configuration file → Edit**

Available actions:

- **Edit** — open `KlipperPhone.conf` in an external text editor of your choice;
- **Reload** — re-read the file and apply changes;
- **Import** — replace the configuration with a selected file;
- **Export** — save the current configuration to a selected file;
- **Reset** — restore the default template.

The file contents are not displayed inside the app; editing is done with any
external editor.

Supported sections:

- `[main]` — `printer`, `default_printer`, `font_size`, `theme`, `language`,
  `24htime`;
- `[printer Name]` — `moonraker_host`, `moonraker_port`,
  `moonraker_api_key`; multiple printers can be switched with the arrows button
  in the sidebar;
- `[preheat Name]` — `bed`, `extruder`; replaces the built-in presets;
- `[menu ...]` — custom menu entries and submenus;
- `[include file.conf]` — include files from the same folder.

Example:

```ini
[main]
font_size: large
24htime: False
theme: material-dark
language: en

[preheat MYPLA]
bed: 55
extruder: 210

[menu __main test_macro]
name: Test Macro
icon: custom-script
method: printer.gcode.script
params: {"script": "M114"}

[menu __main more tools]
name: Tools
icon: settings

[menu __main more tools clean]
name: Clean Nozzle
icon: custom-script
method: printer.gcode.script
params: {"script": "CLEAN_NOZZLE"}

[printer Voron]
moonraker_host: 192.168.1.101
moonraker_port: 7125
```

Menu entries can open a built-in panel (`panel: move`, `panel: temperature`,
`panel: gcodes`, `panel: bed_mesh`, etc.) or call a Moonraker method
(`method` + `params`). Use `confirm: text` for actions that require
confirmation.

Startup behavior:

- Demo mode or a single printer — the main screen opens immediately;
- multiple printers and Demo mode disabled — the printer selection panel opens,
  and the connection starts after selecting a printer.

Connection behavior:

- selecting a printer opens a full-screen connection panel with the Klipper logo
  and a centered status message; the **Printers** panel is no longer shown;
- up to 4 connection attempts are made at 4-second intervals. The first attempt
  does not show an attempt counter; after a failed attempt the retry message
  shows `(attempt N of 4)`;
- after 4 failed attempts, the connection error and reason are shown with
  **Retry** and **Settings** buttons;
- on success, the main screen opens automatically;
- a general connection loss on other panels is also shown by this full-screen
  panel and the interface underneath is not interactive.

Current limitations:

- Jinja expressions in `enable`, `name` and `params` are not evaluated; use
  `enable: True/False` and plain text;
- themes and language (`theme`, `language`) are applied from `[main]`; strings
  missing from the KlipperScreen catalogues fall back to English;
- custom submenus are supported inside `__main` and `__main more`;
- include files must be located in the same folder as the main config.

| Configuration | Printer selection |
|---|---|
| ![](docs/img/panels/config_editor.png) | ![](docs/img/panels/printers.png) |

## Building

Requirements: JDK 17 (the Android Studio JBR works), Android SDK 37. The Gradle
Wrapper is included.

```bash
export JAVA_HOME=/path/to/android-studio/jbr
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

`compileSdk = 37`, `minSdk = 26`, `targetSdk = 37`.

For a signed release, create `keystore.properties` in the project root:

```properties
storeFile=/path/to/release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Then build:

```bash
./gradlew :app:assembleRelease
```

## Connecting

1. Start Moonraker (usually `http://<printer-ip>:7125`).
2. Enter the IP address and port in the app. Add the API key if Moonraker
   requires one.
3. Or enable **Demo mode** to explore the interface without a printer.

The app uses:

- WebSocket `ws://host:7125/websocket` and JSON-RPC 2.0 (`server.info`,
  `printer.info`, `printer.objects.list`, `printer.objects.subscribe`,
  `printer.gcode.script`, `printer.print.*`, `server.files.*`);
- HTTP `GET /server/files/gcodes/<path>` for print thumbnails;
- the `X-Api-Key` header when an API key is configured.

## Project structure

```text
app/src/main/java/com/ackep/klipperphone/
├── MainActivity.kt              fullscreen + keep screen on
├── KlipperPhoneApp.kt           screen navigation and composition
├── AppViewModel.kt              panel stack, keypad, settings
├── data/
│   ├── MoonrakerClient.kt       OkHttp WebSocket + JSON-RPC
│   ├── PrinterRepository.kt     printer state, commands, temperature history
│   ├── DemoPrinter.kt           local demo emulator
│   ├── Models.kt                UI state models
│   ├── JsonUtils.kt             kotlinx.serialization helpers
│   └── SettingsStore.kt         SharedPreferences
└── ui/
    ├── Theme.kt                 theme palettes, scaling
    ├── KsIconResources.kt       SVG icons → VectorDrawable
    ├── components/              buttons, action bar, title bar, keypad, graphs
    └── screens/                 KlipperScreen panels
```

Dimensions follow KlipperScreen: base font
`min(width / 40, height / 27)`, icons `2 × font`, sidebar width `10 %` of the
screen and title bar height `2 × font`.

## Icons and license

Icons, palettes and panel structure are based on
[KlipperScreen](https://github.com/KlipperScreen/KlipperScreen) (themes
`material-dark`, `material-darker`, `material-light` and `z-bolt`).

The Z-Bolt SVG icons are rendered with
[AndroidSVG](https://github.com/BigBadaboom/androidsvg) (Apache-2.0).

KlipperScreen is licensed under the **GNU Affero General Public License v3.0**,
so this project is also distributed under **AGPL-3.0** (see
[LICENSE](LICENSE)).

KlipperPhone is not affiliated with Klipper, Moonraker or the KlipperScreen
team.

## Roadmap

1. Power devices, Camera, Spoolman.
2. Add the Colorized theme.
3. Extend translations for strings not present in the KlipperScreen catalogues.
4. Bed Level rotation/inversion.
5. Jinja expressions in `enable`/`name`/`params`.
