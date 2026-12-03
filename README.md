# APEX Drive K2501

A driver-first Android launcher built for the **K2501 NWD** head unit
(1024 × 600, Android 10, armeabi-v7a). APEX Drive K2501 combines a focused,
OEM-inspired cockpit with live vehicle telemetry, offline-ready maps and
large, glanceable controls.

The interface is fully English, locale-neutral and free of religious or
region-specific content. It is an independent design — no manufacturer
names, logos or brand assets are used.

![Platform](https://img.shields.io/badge/platform-Android%2010%2B-1C69D4)
![Package](https://img.shields.io/badge/package-com.apexdrive.k2501-7B4DFF)
![Version](https://img.shields.io/badge/version-2.1.4-E4002B)

---

## Highlights

### Cockpit
- Analogue-style speed gauge with needle, gradient arc, gear indicator and
  digital km/h readout.
- Park and drive layouts that switch automatically or on demand.
- Trip computer: distance, moving time, average speed and reset.
- Oil / service tracker with 5,000 km–180 day and 10,000 km–365 day intervals.
- Current conditions and a six-day forecast from Open-Meteo.
- Automatic day/night theme with manual overrides and four accent colours.
- Full-screen or carded map, 2D/3D tilt, cached Esri tiles and GPS follow.
- Swipeable app pages, app drawer, app picker and native app icons.
- **Editable home tiles** — assign Navigation, Media, Radio and Phone to any
  installed app. The first tap asks which app to use; long-press a tile, or
  open **Settings → Home tile apps**, to change it later.
- Media transport, Wi-Fi and Bluetooth toggles, brightness controls.
- Brightness levels persist across restarts; automatic night dimming scales
  the saved level instead of replacing it.
- First-run setup with vehicle GPS or a city list.
- In-app **Home app** action and location recovery when Android hides the
  default-launcher setting.

### Driver aids
- **OBD-II telemetry** through a Bluetooth ELM327 / STN1110 adapter:
  engine RPM, coolant temperature, intake temperature, engine load,
  OBD speed, fuel trim and stored diagnostic codes.
- **Performance timer** — GPS 0–100 km/h runs with a saved personal best.
- **G-meter** — live accelerometer load while driving.
- **Night dimming** — automatic low brightness after sunset.
- **Automatic map caching** — refreshes the local tile pack around the
  current position (roughly a 3 km radius at zoom 16) once a week, or on
  demand.
- **Voice shortcut** — launches the system speech recogniser or voice app.
- **Camera shortcut** — opens the camera / AV input app.
- **Steering-wheel keys** — play/pause, next, previous and voice assist are
  handled directly by the launcher.

---

## Install on the K2501

1. Copy `APEX-Drive-K2501-2.1.4.apk` to the head unit.
2. Install it with a file manager or:
   ```bash
   adb install -r APEX-Drive-K2501-2.1.4.apk
   ```
3. Press **Home** and choose **APEX Drive K2501 → Always**.
   If the head unit does not show that chooser, open
   **Settings → Home app → Set default** inside APEX Drive.
4. On first launch, pick **Use vehicle GPS** or a city, then finish setup.
   If the map says location is unavailable, tap the GPS banner for the
   permission / location fix shortcut.

The package id is `com.apexdrive.k2501`, so this build installs alongside an
older launcher instead of overwriting it. Remove the old launcher only after
APEX Drive is confirmed working.

### Home tile defaults

The four home tiles can each open a different installed app:

1. Tap **Navigation**, **Media**, **Radio** or **Phone** for the first time.
2. Pick an app from the list, or choose **System default** to keep the
   built-in launcher behaviour.
3. Tap the tile again to open that app directly.
4. To change it later, long-press the tile or use
   **Settings → Home tile apps**. Choices are stored in `localStorage` under
   `tile_apps`.

### Device target

| Item | Value |
| --- | --- |
| Head unit | K2501 NWD |
| Resolution | 1024 × 600 landscape |
| Android | 10 (API 29) |
| ABI | armeabi-v7a |
| minSdk / targetSdk | 29 / 29 |
| Package | `com.apexdrive.k2501` |

---

## Build from source

The project builds without Gradle, directly with the Android SDK build tools.
This is the same path used to produce the release APK on Termux.

### Requirements
- Android SDK with `platforms/android-34/android.jar`
- Build tools `34.0.0` (`aapt2`, `d8`, `zipalign`, `apksigner`)
- JDK 17 for `javac` (JDK 21 is not supported by this `d8` build)

### Build
```bash
./build.sh
```

The script:
1. compiles resources with `aapt2`,
2. links the manifest and assets,
3. compiles Java with JDK 17,
4. dexes with `d8`,
5. aligns and signs with the local Android debug keystore.

Override the signing key when needed:
```bash
KEYSTORE=/path/release.jks \
KS_PASS=pass:your-store-password \
KEY_PASS=pass:your-key-password \
KEY_ALIAS=your-alias \
./build.sh
```

Output: `APEX-Drive-K2501-2.1.4.apk`

---

## OBD-II setup

1. Pair the ELM327 / STN1110 adapter in **Android Bluetooth** first.
2. Open **Garage** from the gauge card or **Settings → Garage / telemetry**.
3. Tap **Choose adapter** and select the paired device.
4. Keep **Auto: On** to reconnect on every boot.

The launcher polls a small, safe PID set every 0.8 seconds and reads stored
fault codes periodically. It never clears codes or writes to the ECU.

Supported values:

| PID | Value |
| --- | --- |
| `0C` | Engine RPM |
| `05` | Coolant temperature |
| `0F` | Intake air temperature |
| `04` | Calculated engine load |
| `0D` | Vehicle speed |
| `06` / `07` | Short / long fuel trim |
| `03` | Stored diagnostic codes |

---

## External control

`StateReceiver` accepts explicit broadcasts:

```bash
# Switch to the drive layout
adb shell am broadcast -a com.apexdrive.k2501.SET_STATE --es state drive

# Cache map tiles around the current fix
adb shell am broadcast -a com.apexdrive.k2501.SET_STATE --ez pack true

# Open the camera / reverse input
adb shell am broadcast -a com.apexdrive.k2501.SET_STATE --ez reverse true

# Open voice input
adb shell am broadcast -a com.apexdrive.k2501.SET_STATE --ez voice true

# Force a theme
adb shell am broadcast -a com.apexdrive.k2501.SET_STATE --es theme night
```

The receiver also listens for common reverse-gear broadcasts
(`com.nwd.action.REVERSE`, `com.nwd.ACTION_REVERSE`,
`com.microntek.canbus.REVERSE`, `com.canbus.REVERSE` and
`android.intent.action.REVERSE`). If the head unit uses one of these, the
camera opens automatically. Otherwise forward its reverse event to the
`reverse` extra above. The exact vendor action depends on the MCU firmware.

---

## Privacy

- Location is used only for weather, maps and the performance timer.
- No account, analytics, advertising or tracking SDK is included.
- Weather requests go to Open-Meteo. Map tiles come from Esri.
- OBD data stays on the device.

---

## Project layout

```
app/src/main/
  AndroidManifest.xml
  assets/ui.html                 WebView cockpit + JavaScript
  assets/fonts/                  Barlow and Barlow Condensed (OFL)
  java/com/apexdrive/k2501/
    MainActivity.java            WebView host, GPS, media, OBD, sensors
    StateReceiver.java           Theme / state / pack / camera / voice intents
  res/                           Adaptive launcher icon
build.sh                         Reproducible manual build
HANDOFF.md                       Architecture and release notes
```

---

## Known limitations

- Automatic reverse switching needs a reverse signal from the head unit.
- OBD-II depends on a compatible Bluetooth adapter and vehicle protocol.
- Map tiles require network access until the local pack has been cached.
- Transport keys from the UI and steering wheel use the audio service
  first; local ADB key injection is only a fallback when the vendor firmware
  does not expose it.
- The APK in this repository is debug-signed. Use your own release key for
  distribution.

---

## License

MIT. See [LICENSE](LICENSE).
