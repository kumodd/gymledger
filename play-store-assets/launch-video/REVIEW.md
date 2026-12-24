# GymLedger Play Store Launch Video (v3 — Real Screen Recordings, Light Theme, 15s)

## What Changed
- Recorded **3 real live screen recordings** directly from the running Light-theme (`Daylight Studio`) Android app on `Pixel_4` (`adb shell screenrecord` synced via `GL_REC` logcat markers — zero splash/setup frames).
- Normalized each clip via `ffmpeg` to **exact CFR 30 fps H.264 `yuv420p` (`720×1520`)** and embedded them natively via HyperFrames `<video class="clip" muted playsinline>` elements inside phone bezels:
  1. `0.0s–4.5s` (`s01-instant-purpose`, **`clip-01-workout.mp4`**): Real Active Workout Logger — viewer watches Set 1 (`80 kg × 8`) get checked green ✓, Rest Timer dock (`02:00 → 01:59`) slide up automatically, and Set 2 bumped `+2.5` to `82.5 kg` and checked green ✓!
  2. `4.5s–8.2s` (`s02-library`, **`clip-02-library.mp4`**): Real Exercise Library — viewer watches `Chest` filter applied live (`14 matches · Chest ×`), then tapping `Barbell Bench Press` into the real Exercise Detail form demo!
  3. `8.2s–12.2s` (`s03-reports`, **`clip-03-reports.mp4`**): Real Body & Multi-Period Reports — viewer watches `Weekly → Monthly` switch live (`21,127.5 kg`, `-1.5 kg`, `BMI 24.8`), scrolling down to the real Volume Bar Chart & Body Weight Trend chart!
  4. `12.2s–15.0s` (`s04-endcard`): `inverse zoom-through` arrival onto the sapphire **GymLedger** icon + wordmark + **`Get GymLedger on Android`**.

## Verification
- **Measured:** `npx hyperframes@0.10.68 check --json` returned `ok: true`, **0 errors**, **0 warnings**.
- **Looked at:** Verified `rec_check_{workout,library,reports}.png`, `review-beats.jpg`, `review-seam-01.jpg`, and `review-seam-02.jpg`. Every transition shows real live footage advancing smoothly with zero white flash and clean mid-motion cuts.
- **Sound:** Delivered silent (HeyGen CLI not signed in).
