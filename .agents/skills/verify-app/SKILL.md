---
name: verify-app
description: >-
  Use when verifying Kotlin, Compose, Media3 playback, PiP, background service,
  or AndroidManifest changes in this repository.
---

# Verify Android App

1. Run `node scripts/verify-cli.mjs` to execute:
   - `scripts/guardrails.mjs` (cross-feature imports, banned sleep/postDelayed/Suppress/TODO hacks, comment density).
   - Structural validation of `AndroidManifest.xml`, `res/raw/*.mp4`, and Gradle config.
   - `gradlew.bat testDebugUnitTest assembleDebug` automatically when JDK + Android SDK are installed.
2. When a device or emulator is attached (`adb devices`):
   - Install `app/build/outputs/apk/debug/app-debug.apk` with `adb install -r`
   - Verify background playback continues after pressing Home and PiP enters smoothly.
   - Capture screenshot artifact via `adb exec-out screencap -p > .agents/artifacts/screen.png`.
3. Never claim the APK builds or passes device tests if `verify-cli.mjs` reports JDK/SDK missing.
