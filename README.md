# TV Shows — Android App

Native Android TV-show player (Hindi TV shows). Single Jetpack Compose codebase for
**phone + Android TV** (D-pad). Lives on the `android-tv-app` branch of the
[TvShows monorepo](https://github.com/pbspbsingh/TvShows); this branch contains **only**
the Android app — the monorepo (Rust server, web, old apps) stays on `main`.

## Project state

**Phase: data-source integration + UI build-out — build is green, debug APK assembles.**

| Area | Status |
| --- | --- |
| Build (`./gradlew assembleDebug`) | ✅ Green (AGP 9.5.3 · Gradle 9.6 · Kotlin 2.4.21) |
| App skeleton (dual phone/TV launchers, Hilt, Room, Navigation) | ✅ Done |
| Screens | ✅ Home (channel sections → horizontal show rows) → Detail (episode list + force refresh) → full-screen Player |
| Data | ✅ yodesi catalog scraper + megaplays stream resolver wired via `CatalogProviderRegistry` / `StreamResolver` |
| Live catalog | Channel discovery, show listings, and episode pagination verified on a Pixel 5a |
| Room cache | ✅ Schema v1 — slug-keyed `Channel` → `Show` → `Episode` + `SyncMeta` (TTL bookkeeping); no migrations (app has never shipped) |
| Refresh policy | Catalog and episode caches expire after 24 h. Non-empty reads with a fresh timestamp skip network refresh. Home and Detail can force a refresh |
| Playback (Media3 ExoPlayer) | ✅ DoH OkHttp data source; HLS served from in-memory `megaplays-master://` registry; explicit M3U8 MIME on the MediaItem |
| Stream URL persistence | 🔒 Never persisted — tokens are short-lived; resolved at play time |
| DoH (Cloudflare) coverage | ✅ catalog · resolver · playback — ❌ Coil images still on system DNS (deferred, see below) |
| Quality checks | Android Lint, ktlint, and playlist registry unit tests run with `./gradlew check` |

### Known issues

1. **Coil image DoH is blocked by a Kotlin-compiler-level defect.** `coil-network-okhttp`
   (3.7.0; 3.6.3 showed the same symptom in a mixed-classpath test) publishes an
   `OkHttpNetworkFetcher` class that the K2 front end (KGP 2.4.21 *and* 2.5.0) refuses to
   resolve — while `javac` and the JVM load it fine from the identical bytes, in every
   packaging (jar / directory / raw AAR / repacked), and other classes in the same jar
   resolve normally. Coil therefore runs with its **default** image loader (system DNS),
   discovered at runtime via ServiceLoader. DoH-for-images deferred; revisit options:
   clean 3.6.x downgrade test, custom `NetworkClient` against `coil-network-core`,
   or a different image library.
2. Release builds enable R8 (`isMinifyEnabled`); Coil's ServiceLoader-discovered fetchers
   will likely need keep rules before a release ships.

## Stack

- AGP 9.5.3 (built-in Kotlin) · Gradle 9.6 · compileSdk/targetSdk 37.2 · minSdk 24 · JDK 17 (source/target)
- Jetpack Compose (Material 3, BOM 2026.11.01) + Navigation Compose
- Hilt 2.61 (DI) · Room 2.8.5 (cache) · Media3 1.11.1 (ExoPlayer) · Coil 3.7.0 (images)
- OkHttp + `okhttp-dnsoverhttps` — Cloudflare DoH for catalog, resolver and playback clients
- Core library desugaring (`java.time` on minSdk 24–25)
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
./gradlew assembleDebug   # APK: app/build/outputs/apk/debug/app-debug.apk
```

Prerequisites: JDK 17+, Android SDK with platform `android-37.2` and build-tools 36.x.
Point `sdk.dir` in `local.properties` at your SDK (gitignored).

## Quality checks

```bash
./gradlew check          # Strict Android Lint, Kotlin lint and unit tests
./gradlew ktlintFormat   # Format Kotlin sources and Gradle Kotlin scripts
```

Trace navigation, sync, network failures, stream resolution, and playback on a connected device:

```bash
adb logcat -s TvShowsNav CatalogSync YodesiCatalog TvShowsHttp StreamResolver EpisodePlayback
```

## Architecture

```
app/src/main/java/com/pbs/tvshows/
├── data/
│   ├── local/          Room v1: entity/{Channel,Show,Episode,SyncMeta}, dao/, TvShowsDatabase
│   ├── remote/
│   │   ├── net/        DohHttpClient — Cloudflare DoH OkHttp client factory
│   │   ├── yodesi/     YodesiCatalogDataSource — catalog scraper (provider)
│   │   ├── megaplays/  MegaplaysStreamResolver — stream resolver (provider)
│   │   ├── CatalogProviderRegistry / CatalogDataSource
│   │   ├── MasterPlaylistRegistry + InMemoryMasterPlaylistRegistry
│   │   │               (megaplays-master://<key> ⇄ HLS master playlist, 10-min TTL)
│   │   ├── AppDataSourceFactory — playback DataSource (registry + DoH OkHttp)
│   │   └── StreamResolver / StreamResolution
│   └── repository/     ShowRepository(Impl) — cache-first, TTL sync, IO dispatch,
│                       page loops (cap 50), concurrency guard
├── di/                 AppModule · DatabaseModule · CatalogModule · StreamModule
└── ui/                 home/ · detail/ · player/ · navigation/ · common/ · theme/
```

Data flow: UI observes Room Flows (single source of truth) → `ShowRepository` syncs from
registered `CatalogDataSource` providers (24 h TTL, `sync_meta` keys `catalog` /
`episodes:<showSlug>`) → upserts into Room. The UI never touches the network directly.

Playback flow: episode → `StreamResolver.resolve()` (DoH) → master playlist registered in
`MasterPlaylistRegistry` → synthetic `megaplays-master://<key>` MediaItem with explicit
`MimeTypes.APPLICATION_M3U8` → `AppDataSourceFactory` serves it to ExoPlayer.

## Data sources

- **Catalog** — `YodesiCatalogDataSource` uses Jsoup to read channels from the homepage,
  shows from each channel's show rail, and episodes from paginated show pages.
  Empty refreshes leave the last successful sync timestamp intact.
- **Streams** — `MegaplaysStreamResolver` resolves an episode page → playback URL (HLS).
  URLs are short-lived: never cached in Room, resolved at play time.

## Repo & branches

- `android-tv-app` (this branch) — Android app only
- `main` — monorepo: `server/` (Rust), `web/`, `tv_app/` (React Native),
  `mobile_app/`, `cloudflare_resolver/`, `scripts/`

## TV support

- Leanback launcher entry + banner drawable declared in the manifest
- `uses-feature` leanback/touchscreen marked optional (installs on phones and TV)
- D-pad focus handled by Compose's focus system; `Modifier.focusRestorer`
  (`androidx.compose.ui.focus`) available if per-screen focus memory is needed
