# Paimom (Native Android)

A native **Android** anime, manga, and novel tracker built with **Kotlin** and **Jetpack Compose**, powered by the official [AniList GraphQL API](https://anilist.co/).

> **Tracking Tool Only:** Paimom is an anime, manga, and novel tracking and discovery client. It does not host or distribute streaming or reading content.

## Developer

- **RohanXD-016** — [github.com/RohanXD-016/Paimom](https://github.com/RohanXD-016/Paimom)

## Features

- **Material 3 Design System:** Manrope typography, adaptive edge-to-edge layout, floating pill bottom navigation bar (compact) and floating side navigation rail (tablets/wide screens).
- **Custom Themes:** Saikou, Tokyo Night, Catppuccin, Dracula, and Nord palettes (light & dark), System/Light/Dark mode selector, AMOLED Pure Black option, Material You Dynamic Color (Android 12+), and card style options (Cozy, Compact, Detailed).
- **Home Feed:** Atmospheric header banner, continue-watching / continue-reading resume shelves, and live AniList discovery carousels.
- **Anime & Manga Browse:** Spotlight hero banner, genre shortcuts, and horizontal rails powered by live AniList queries.
- **Search & Filters:** Live debounced search across Anime, Manga, Novel, Characters, and Staff with sort, genre, format, status, and season filters, grid/list/banner view modes, pagination, and persistent search history.
- **Media Details:** Hero banner & floating poster, info/episode/chapter checklist tabs, genres, rankings, characters, staff, relations, recommendations, reviews, trailer link, share sheet, and favourite toggle.
- **Release Calendar:** 7-day airing schedule (yesterday through next 5 days) with airing times and episode badges.
- **My Lists & List Editor:** Local Room-backed library with Anime/Manga tabs, status filters (Watching/Reading, Planning, Completed, Paused, Dropped, Rewatching/Rereading), score slider, progress stepper, repeat count, private flag, notes, and quick long-press editing.
- **AniList Account & Backup:** Connect via AniList Personal Access Token to fetch profile stats, pull remote lists, and sync edits (respecting Incognito mode). Export and import local library backups as JSON.

## Architecture & Tech Stack

- **UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose (`@Serializable` type-safe routes), Coil
- **Persistence:** Room (tracked entries & search history), DataStore Preferences (theme, language, viewer session)
- **Networking:** OkHttp + `kotlinx.serialization` talking directly to `https://graphql.anilist.co/`
- **DI:** Manual `AppContainer` in `DartotsuApp`

## Build Notes

- `namespace = "com.dartotsu.app"` (kept unchanged for existing resources and package structure)
- `applicationId = "com.aistudio.dartotsu.pxkwzr"`
- `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`
- Uses `android.disallowKotlinSourceSets=false` in `gradle.properties` for KSP 2.2.10 compatibility with AGP 9.1.1 built-in Kotlin.
- GitHub Actions creates a temporary debug keystore, builds a debug APK on pushes and pull requests targeting `main` (or manual runs), and uploads it as the `apksDantotsu-main` artifact. Downloading the artifact produces `apksDantotsu-main.zip`.

## Omitted / Not Supported

- Built-in video player (mpv) and manga/novel reader
- Third-party dynamic streaming extension/plugin execution (restricted under Google Play Dynamic Code Loading policy)
- Multi-service trackers (MAL, Kitsu, Simkl, MangaBaka, MangaUpdates, Trakt, Comick, AnimePlanet)
- Browser OAuth login flow (requires a registered AniList OAuth client ID; manual Personal Access Token sign-in is provided instead)
- Offline downloads foreground service, home screen widgets, app shortcuts, biometric lock, and Discord RPC
- Localization `.arb` bundles (currently English UI strings)

## License

See `LICENSE.md`.
