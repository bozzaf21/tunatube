# Feature Map

| Feature | Folder / File | Entry / Component | Key Contracts / Android APIs | Verification Command |
|---|---|---|---|---|
| YouTube Web (`m.youtube.com`) | `app/src/main/java/.../features/youtubeweb/` | `YouTubeWebScreen.kt`, `YouTubeWebPolicy.kt` | Full `m.youtube.com` (Home, Search, Shorts, Sign-in cookies), fullscreen custom view, BackHandler, HTTPS host allowlist | `YouTubeWebPolicyTest.kt` |
| Local Media3 Player | `app/src/main/java/.../features/player/` | `PlayerScreen.kt` | `AndroidView(PlayerView)`, speed `1.0x–2.0x`, local file picker | `node scripts/verify-cli.mjs` |
| Queue & Autoplay | `app/src/main/java/.../features/queue/` | `QueueStore.kt` | `add`, `remove`, `select`, `next`, `previous` | `QueueStoreTest.kt` |
| Background Play | `app/src/main/java/.../features/background/` | `PlaybackService.kt` | `MediaSessionService`, `ExoPlayer`, `foregroundServiceType="mediaPlayback"` | `node scripts/verify-cli.mjs` |
| Picture-in-Picture | `app/src/main/java/.../features/pip/` | `PipHelper.kt` | `enterPictureInPictureMode`, `setAutoEnterEnabled(true)` | `node scripts/verify-cli.mjs` |
| Shared Contracts | `app/src/main/java/.../shared/` | `MediaItemModel.kt`, `TimeFormatter.kt` | `SampleCatalog`, `formatSeconds`, `formatBytes` | `node scripts/verify-cli.mjs` |
| App Composition | `app/src/main/java/.../MainActivity.kt` | `TunaTubeApp` | 2 tabs (`YouTube`, `Video máy (PiP)`), fullscreen landscape handler, persistent WebView | `.\gradlew.bat testDebugUnitTest assembleDebug` |
