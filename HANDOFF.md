# APEX Drive K2501 — handoff

## Target

| Item | Value |
| --- | --- |
| Head unit | K2501 NWD |
| Display | 1024 × 600 landscape |
| Android | 10 (API 29) |
| ABI | armeabi-v7a |
| Package | `com.apexdrive.k2501` |
| Version | 2.1.3 (code 24) |
| minSdk / targetSdk | 29 / 29 |

The package id is intentionally separate from older launchers. APEX Drive can
be installed and evaluated without replacing the stock home app.

## Architecture

```
MainActivity (Java)
  └── WebView (assets/ui.html)
        ├── Native bridge  → GPS, apps, media, tiles, OBD, sensors
        └── localStorage   → layout, theme, trip, oil, adapter, best run, tile apps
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
| `homeIsDefault()`, `setDefaultHome()` | Read / request the HOME role |
| `locationGranted()`, `locationEnabled()` | Location permission and provider state |
| `requestLocation()`, `locationSettings()`, `appSettings()` | Recovery shortcuts |
| `appVersion()`, `restart()` | Diagnostics and restart |

## Home tile defaults

- `tileApps` maps `nav`, `music`, `radio` and `phone` to an installed package,
  the sentinel `@system`, or nothing.
- With no mapping, `runTile(key)` opens the tile editor and remembers the
  selected app. Later taps launch it directly.
- `@system` keeps the built-in behaviour (`Native.map`, `Native.openMusic`,
  the radio package search and `Native.dial`).
- Long-pressing a tile calls `editTile(key)`; **Settings → Home tile apps**
  opens the same editor for all four tiles.
- The editor lists every launchable app returned by `apps()`, including radio
  and dialer packages that are intentionally hidden from the quick pages.
- Selections persist in `localStorage` as `tile_apps`. If a saved package is
  uninstalled, the next tap clears it and reopens the picker.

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

- **Night dimming** follows the same sunrise/sunset evaluation as the theme.
  It now scales the saved manual brightness (`bright` in `localStorage`):
  full level during the day and 36% of it at night, with a 0.15 floor.
- **Manual brightness** is persisted. Low / Medium / High survive a restart
  whether automatic dimming is on or off.
- **Home app** uses `RoleManager.ROLE_HOME` when available, then the system
  home/default-app settings, then a local `cmd package set-home-activity`
  fallback. Back never finishes the launcher; it only closes open sheets.
- **Location recovery** requests permission and opens the system location
  settings when needed. GPS, network and passive providers are all registered,
  and the last known fix seeds the map while satellites are acquired.
- **Automatic map caching** runs at most once every seven days and only when
  the setting is enabled. It caches both themes for roughly a 3 km radius
  around the current fix at zoom 16.
- **Performance timer** arms at standstill, starts above 2 km/h and stops at
  100 km/h. The best run is stored in `localStorage` as `perf_best`.
- **G-meter** uses a low-pass filtered accelerometer magnitude.
- **Steering-wheel keys** are handled in `onKeyDown`. Both the hardware keys
  and the UI transport buttons dispatch through
  `AudioManager.dispatchMediaKeyEvent`; local ADB key injection is only the
  fallback when that dispatch is unavailable.

## Build

```bash
./build.sh
```

The script uses JDK 17 from Termux when available, because build-tools 34
`d8` crashes under JDK 21. It produces
`APEX-Drive-K2501-2.1.3.apk` and signs with the Android debug keystore unless
`KEYSTORE`, `KS_PASS`, `KEY_PASS` and `KEY_ALIAS` are provided.

## Release checklist

1. Bump `versionCode` and `versionName` in both `AndroidManifest.xml` and
   `app/build.gradle`.
2. Update `OUT` in `build.sh`.
3. Run `./build.sh`.
4. Verify:
   ```bash
   aapt2 dump badging APEX-Drive-K2501-2.1.3.apk | head
   apksigner verify --print-certs APEX-Drive-K2501-2.1.3.apk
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
- Map caching depends on network access and only covers roughly a 3 km radius
  around the current fix at zoom 16.
- The debug signature is not suitable for public distribution; use a release
  keystore.
