# Feature Map

| Feature | Folder / File | Entry / Component | Key Contracts / Android APIs | Verification Command |
|---|---|---|---|---|
| Core Player | `app/src/main/java/.../features/player/` | `PlayerScreen.kt` | `AndroidView(PlayerView)`, speed `1.0x–2.0x`, Play/Pause/Prev/Next | `node scripts/verify-cli.mjs` |
| Queue & Autoplay | `app/src/main/java/.../features/queue/` | `QueueStore.kt` | `add`, `remove`, `select`, `next(respectAutoplay)`, `previous` | `QueueStoreTest.kt` |
| Background Play | `app/src/main/java/.../features/background/` | `PlaybackService.kt` | `MediaSessionService`, `ExoPlayer`, `foregroundServiceType="mediaPlayback"` | `node scripts/verify-cli.mjs` |
| Picture-in-Picture | `app/src/main/java/.../features/pip/` | `PipHelper.kt` | `enterPictureInPictureMode`, `setAutoEnterEnabled(true)` | `node scripts/verify-cli.mjs` |
| Offline Vault | `app/src/main/java/.../features/offline/` | `OfflineCatalog.kt` | `markSaved`, `remove`, `isSaved`, `totalBytes` | `OfflineCatalogTest.kt` |
| Library & Search | `app/src/main/java/.../features/library/` | `LibraryFilter.kt` | `search(query, category)`, `OpenDocument("video/*")` | `LibraryFilterTest.kt` |
| Shared Contracts | `app/src/main/java/.../shared/` | `MediaItemModel.kt`, `TimeFormatter.kt` | `SampleCatalog`, `formatSeconds`, `formatBytes` | `node scripts/verify-cli.mjs` |
| App Composition | `app/src/main/java/.../MainActivity.kt` | `StreamPremiumRoot` | `MediaController`, bottom nav (`Watch`/`Library`/`Offline`), docked mini-bar | `.\gradlew.bat assembleDebug` |
