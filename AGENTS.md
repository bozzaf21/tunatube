# AGENTS.md

Android media player (`Kotlin`, `Jetpack Compose`, `Media3 / ExoPlayer`, `minSdk 26`, `targetSdk 35`).

## Architecture
- `app/src/main/java/com/streampremium/app/features/<feature>/` — isolated feature slices (`player`, `queue`, `background`, `pip`, `offline`, `library`). Cross-feature imports are blocked by `scripts/guardrails.mjs`.
- `app/src/main/java/com/streampremium/app/shared/` — shared models & formatters allowed across features.
- `app/src/main/java/com/streampremium/app/MainActivity.kt` — Compose UI & `MediaController` composition root.
- `app/src/main/res/raw/` — local sample MP4 videos for offline out-of-the-box playback.

## Commands
- Static guardrails (cross-feature imports, hacks, comment ceiling): `node scripts/guardrails.mjs`
- Full verification (guardrails + structural check + Gradle build when JDK/SDK installed): `node scripts/verify-cli.mjs`
- Android build (requires Android Studio / JDK 17 + Android SDK): `.\gradlew.bat testDebugUnitTest assembleDebug`

## References
- Feature index: `.agents/feature-map.md`
- Runtime verification skill: `.agents/skills/verify-app/SKILL.md`
- Keep changes atomic (1 feature or bugfix per commit) and turn recurring mistakes into rules inside `scripts/guardrails.mjs`.
