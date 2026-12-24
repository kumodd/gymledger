# gymledger

Offline-first native Android strength training & body-tracking app (`com.gymledger.app`). Zero accounts, zero cloud sync spinners — all workouts, routines, body check-ins, and reports stay 100% local on-device.

## Highlights
- **Fast Gym-Floor Logging:** Active workout logger with warm-up/working sets, RPE/RIR support, progressive overload hints, exercise swap, and persistent foreground rest timer.
- **110+ Exercise Library:** Organized muscle-group accordions, persistent filters/sort/search state (DataStore), 69 mapped CC0 HD video clips with local caching, and animated form guides for beginners.
- **Body Tracking & Multi-Period Reports:** Optional age, height/length, target weight, body fat %, and circumference check-ins with **Daily, Weekly, Monthly, Quarterly, and Yearly** reports (BMI, deltas, volume/weight charts, deterministic recap).
- **6 Studio Themes & Typography:** Default **Daylight Studio** (light) plus 5 additional light/dark palettes using static `Outfit`, `Plus Jakarta Sans`, and `JetBrains Mono` fonts.
- **Local Backup & Portability:** Checksum-verified JSON backup/restore (`MERGE` / `REPLACE`) and RFC 4180 CSV export for workouts and body measurements.

## Project Structure
- `android/` — Native Kotlin + Jetpack Compose + Room (`v2`, non-destructive `MIGRATION_1_2`) Android project
- `play-store-assets/` — Play Store icon (`512×512`), feature graphic (`1024×500`), phone (`1080×1920`), 7" tablet (`1200×1920`), 10" tablet (`2560×1600`), HyperFrames launch video project (`launch-video/`), and final rendered `gymledger-launch-video-1080p.mp4`
- `brd.md`, `HLD.md`, `lld.md`, `ui_ux_map.md`, `user_walthrough_qa.md` — Product, architecture, UI/UX, and QA docs

## Build & Test
```bash
cd android
./gradlew testDebugUnitTest assembleDebug
ANDROID_SERIAL=emulator-5554 ./gradlew connectedDebugAndroidTest
```

## Audio Attribution
See [play-store-assets/launch-video/assets/audio/CREDITS.md](play-store-assets/launch-video/assets/audio/CREDITS.md) for open-source music and SFX licenses.
