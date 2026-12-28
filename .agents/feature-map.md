# Feature Map

| Feature | Folder / File | Entry / Component | Key Contracts / Android APIs | Verification Command |
|---|---|---|---|---|
| Home Feed & RSS | `app/src/main/java/.../features/feed/` | `HomeFeedScreen.kt`, `YouTubeFeedRepository.kt` | Official YouTube Atom XML feeds (`Mới`), YouTube Data API v3 search, Coil 16:9 thumbnails, 2-col Shorts shelf | `YouTubeFeedTest.kt` |
| Shorts Pager | `app/src/main/java/.../features/shorts/` | `ShortsScreen.kt` | `VerticalPager` vertical feed with tap-to-watch | `node scripts/verify-cli.mjs` |
| Watch Player | `app/src/main/java/.../features/player/` | `PlayerScreen.kt` | `YouTubePlayerView` (`13.1.0`) for YouTube + Media3 `PlayerView` for local files + Up Next list | `node scripts/verify-cli.mjs` |
| Queue & Autoplay | `app/src/main/java/.../features/queue/` | `QueueStore.kt` | `add`, `remove`, `select`, `next`, `previous` | `QueueStoreTest.kt` |
| Background Play | `app/src/main/java/.../features/background/` | `PlaybackService.kt` | `MediaSessionService`, `ExoPlayer`, `foregroundServiceType="mediaPlayback"` | `node scripts/verify-cli.mjs` |
| Picture-in-Picture | `app/src/main/java/.../features/pip/` | `PipHelper.kt` | `enterPictureInPictureMode`, `setAutoEnterEnabled(true)` | `node scripts/verify-cli.mjs` |
| Bookmarks / Offline | `app/src/main/java/.../features/offline/` | `OfflineCatalog.kt` | `markSaved`, `remove`, `isSaved`, `totalBytes` | `OfflineCatalogTest.kt` |
| Shared Contracts | `app/src/main/java/.../shared/` | `MediaItemModel.kt`, `TimeFormatter.kt` | `YouTubeLinkParser`, `MediaSourceType`, `formatViews`, `formatRelativeTime` | `YouTubeFeedTest.kt` |
| App Composition | `app/src/main/java/.../MainActivity.kt` | `TunaTubeRoot` | Bottom nav (`Trang chủ`/`Shorts`/`Thêm`/`Thư viện`), docked Mini-Player bar, API key prefs | `.\gradlew.bat testDebugUnitTest assembleDebug` |
