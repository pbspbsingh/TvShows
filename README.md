# TV Shows — Android App

Native Android TV-show player (Hindi TV shows). Single Jetpack Compose codebase for
**phone + Android TV** (D-pad). Lives on the `android-tv-app` branch of the
[TvShows monorepo](https://github.com/pbspbsingh/TvShows); this branch contains **only**
the Android app — the monorepo (Rust server, web, old apps) stays on `main`.

## Project state

**Phase: scaffold — build is green; real data and final UI layout are pending.**

| Area | Status |
| --- | --- |
| Build (`./gradlew assembleDebug`) | ✅ Passing (AGP 9.5.3 · Gradle 9.6 · Kotlin 2.4.21) |
| App skeleton (dual phone/TV launchers, Hilt, Room, Navigation) | ✅ Done |
| Screens (home grid / detail + episodes / player) | ✅ Placeholder UI — final layout TBD |
| Data | ⏳ `PlaceholderRemoteDataSource` (no-op); real source = Rust server on `main` |
| Room cache | ✅ `Show`/`Episode` schema v1 — to be remapped to the real API models |
| Playback (Media3 ExoPlayer) | ✅ Wired; DoH (Cloudflare) via OkHttp data source planned |
| Tests / CI / release signing | ❌ Not started |

Known warning: `hiltViewModel` import is deprecated (moved to
`androidx.hilt.lifecycle.viewmodel.compose`) — cleanup comes with the UI pass.

## Stack

- AGP 9.5.3 (built-in Kotlin) · Gradle 9.6 · compileSdk/targetSdk 37.2 · minSdk 24 · JDK 17
- Jetpack Compose (Material 3, BOM 2026.11.01) + Navigation Compose
- Hilt 2.61 (DI) · Room 2.8.5 (cache) · Media3 1.11.1 (ExoPlayer) · Coil 3.7.0 (images)
- Pure Compose UI for TV — D-pad focus via Compose's focus system (no Leanback)

### Version pins & why

- **Kotlin 2.4.21, not 2.5.x**: Hilt 2.61's `kotlin-metadata-jvm` reader supports up to
  metadata 2.4.0; a 2.4.x compiler still reads the 2.5.0-metadata stdlib that current
  androidx artifacts pull in (N+1 rule). Don't bump the Compose compiler plugin past
  2.4.x until Hilt ships a newer metadata reader.
- **compileSdk 37 + `compileSdkMinor = 2`**: Coil 3.7 / Compose 1.13 require API 37.1+.
- **AGP 9 built-in Kotlin**: no `kotlin-android` plugin; the Compose compiler plugin
  version pins/aligns the bundled KGP.

## Build

```bash
./gradlew assembleDebug
```

Prerequisites: JDK 17+, Android SDK with platform `android-37.2` and build-tools 36.x.
Point `sdk.dir` in `local.properties` at your SDK (gitignored).

## Architecture

```
app/src/main/java/com/pbs/tvshows/
├── data/
│   ├── local/        Room entities (Show, Episode), DAOs, database
│   ├── remote/       ShowRemoteDataSource — the seam for real data
│   └── repository/   ShowRepository: cache-first; refresh() pulls from remote
├── di/               Hilt modules (DatabaseModule, AppModule)
└── ui/               Compose screens (home / detail / player), theme, navigation
```

Data flow: UI observes Room Flows (single source of truth) → `ShowRepository.refresh()`
calls `ShowRemoteDataSource` → results are upserted into Room. The UI never touches
the network directly.

## Data source integration (next)

Real data comes from the Rust server in the monorepo (`main` branch, `server/`):

- `GET /home` — channel home
- `GET /episodes/:tv_channel/:tv_show` — episodes for a show
- episode parts / metadata routes
- `GET /media` — stream delivery
- `GET /logo/:tv_channel` — channel logos

Integration steps: implement `data/remote/ShowRemoteDataSource` against these
endpoints (DTOs + mapping into the Room entities), bind it in `di/AppModule.kt`
replacing `PlaceholderRemoteDataSource`, then remap the Room schema to the real
models. Playback will route through an OkHttp data source with a Cloudflare DoH
resolver (see `cloudflare_resolver/` on `main`).

## Repo & branches

- `android-tv-app` (this branch) — Android app only, clean history, one root commit
- `main` — monorepo: `server/` (Rust), `web/`, `tv_app/` (React Native),
  `mobile_app/`, `cloudflare_resolver/`, `scripts/`

## TV support

- Leanback launcher entry + banner drawable declared in the manifest
- `uses-feature` leanback/touchscreen marked optional (installs on phones and TV)
- D-pad focus handled by Compose's focus system; `Modifier.focusRestorer`
  (`androidx.compose.ui.focus`) available if per-screen focus memory is needed