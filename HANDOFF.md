# APEX Drive K2501 — handoff

## Target

| Item | Value |
| --- | --- |
| Head unit | K2501 NWD |
| Display | 1024 × 600 landscape |
| Android | 10 (API 29) |
| ABI | armeabi-v7a |
| Package | `com.apexdrive.k2501` |
| Version | 2.1.0 (code 21) |
| minSdk / targetSdk | 29 / 29 |

The package id is intentionally separate from older launchers. APEX Drive can
be installed and evaluated without replacing the stock home app.

## Architecture

```
MainActivity (Java)
  └── WebView (assets/ui.html)
        ├── Native bridge  → GPS, apps, media, tiles, OBD, sensors
        └── localStorage   → layout, theme, trip, oil, adapter, best run
StateReceiver
  └── external broadcasts → theme, state, pack, camera, voice
```

The UI is a single HTML file rendered at a fixed 1024 × 600 stage and scaled
with a CSS transform to fit the panel. All state that must survive a reboot is
stored in WebView `localStorage`; native state lives in `SharedPreferences`
named `ui`.

## Native bridge

| Method | Purpose |
| --- | --- |
| `pos()`, `speed()`, `heading()` | GPS fix, km/h and bearing |
| `netState()` | 0 offline, 1 network without internet, 2 online |
| `btOn()`, `btToggle()` | Vendor Bluetooth node with Android fallback |
| `wifiOn()`, `wifiToggle()` | Wi-Fi state |
| `mediaPrev()`, `mediaNext()`, `mediaToggle()` | Transport keys |
| `apps()`, `icon(pkg)`, `openApp(pkg)` | App list, icons, launch |
| `openMusic()`, `dial()`, `map()`, `settings()` | System shortcuts |
| `camera()` | Camera / AV input app |
| `voice()` | Speech recogniser or voice app |
| `tile(theme, z, x, y)`, `cacheTile(...)` | Offline map tile store |
| `setBrightness(v)` | Window brightness |
| `forceState(state)` | Park / drive layout |
| `startPack()`, `startPackAt(lat, lon)`, `packInfo()` | Cache map tiles around a position |
| `obdDevices()` | Paired Bluetooth devices |
| `obdConnect(mac)`, `obdDisconnect()` | ELM327 session control |
| `obdSetAuto(on)`, `obdStatus()` | Reconnect policy and state |
| `obdData()` | RPM, temperatures, load, speed, trims, DTC |
| `gforce()` | Filtered accelerometer load |
| `appVersion()`, `restart()` | Diagnostics and restart |

## External broadcasts

Action: `com.apexdrive.k2501.SET_STATE`

| Extra | Type | Effect |
| --- | --- | --- |
| `theme` | string | `auto`, `day` or `night` |
| `state` | string | `park` or `drive` |
| `heading` | string | Test heading in degrees |
| `pack` | boolean | Cache map tiles |
| `camera` / `reverse` | boolean | Open camera / AV input |
| vendor `*REVERSE` action | broadcast | Open camera / AV input |
| `voice` | boolean | Open voice input |

Example:

```bash
adb shell am broadcast -a com.apexdrive.k2501.SET_STATE --es state drive
```

## OBD-II

- Transport: Bluetooth SPP, UUID `00001101-0000-1000-8000-00805F9B34FB`.
- Initialisation: `ATZ`, `ATE0`, `ATL0`, `ATS0`, `ATSP0`.
- Poll interval: 800 ms.
- Fault codes: mode `03`, refreshed every 30 polls.
- The implementation never clears codes and never writes to the ECU.
- The adapter MAC and auto-reconnect flag are stored in `SharedPreferences`.

## Driver aids

- **Night dimming** follows the same sunrise/sunset evaluation as the theme
  and sets window brightness to `0.32` at night and `0.9` during the day.
- **Automatic map caching** runs at most once every seven days and only when
  the setting is enabled.
- **Performance timer** arms at standstill, starts above 2 km/h and stops at
  100 km/h. The best run is stored in `localStorage` as `perf_best`.
- **G-meter** uses a low-pass filtered accelerometer magnitude.
- **Steering-wheel keys** are handled in `onKeyDown` with direct
  `AudioManager.dispatchMediaKeyEvent`; ADB injection remains the fallback for
  the transport buttons in the UI.

## Build

```bash
./build.sh
```

The script uses JDK 17 from Termux when available, because build-tools 34
`d8` crashes under JDK 21. It produces
`APEX-Drive-K2501-2.1.0.apk` and signs with the Android debug keystore unless
`KEYSTORE`, `KS_PASS`, `KEY_PASS` and `KEY_ALIAS` are provided.

## Release checklist

1. Bump `versionCode` and `versionName` in both `AndroidManifest.xml` and
   `app/build.gradle`.
2. Update `OUT` in `build.sh`.
3. Run `./build.sh`.
4. Verify:
   ```bash
   aapt2 dump badging APEX-Drive-K2501-2.1.0.apk | head
   apksigner verify --print-certs APEX-Drive-K2501-2.1.0.apk
   ```
5. Install with `adb install -r`.
6. Press Home and choose **APEX Drive K2501 → Always**.
7. Check at 1024 × 600: gauge, weather, map, app drawer, media keys,
   theme switching, night dimming, OBD pairing, camera and voice.

## Known limitations

- The head unit was not reachable during the last build, so on-device
  installation and layout verification are still outstanding.
- Automatic reverse switching requires a vendor broadcast or MCU hook. The
  receiver already accepts `reverse true`.
- Map caching depends on network access and is limited to the area around the
  current fix at zoom 16.
- The debug signature is not suitable for public distribution; use a release
  keystore.
