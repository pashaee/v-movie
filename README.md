# v-movie

Android streaming client for **phone, tablet and Android TV**: movies/series catalog, live IPTV,
offline-friendly caching and a Media3 player with Persian subtitles. One universal APK
(`minSdk 24`, `targetSdk 37`, 4 ABIs).

![v-movie home screen](docs/screenshot.webp)

## Features

- **Catalog** – hero carousel, rows (new 2026 releases, latest movies, latest series, animation),
  paginated Movies/Series tabs with sort + genre filters, genre pages and search.
- **Detail page** – metadata parsed from the API description (title, cast, age rating badge),
  quality/source list, seasons + episodes, favorites, download button (direct links only) and
  "continue watching" progress.
- **Live TV** – nine IPTV categories (Persian, IRIB, news, movies, sports, music, entertainment,
  kids, documentary), streaming M3U parser, per-category cache, local filter + remote search.
- **Player** – Media3 ExoPlayer with separate buffer profiles for VOD and live IPTV (and a
  low-RAM profile for TV boxes), resume position, in-player brightness and subtitle settings.
  Subtitles are white with a black outline and **no** black box, keeping the chosen size.
- **Android TV** – `LEANBACK_LAUNCHER` category, TV banner, D-Pad navigation everywhere plus
  mouse/pointer support, 5-tab bottom bar, side drawer.
- **Weak-network friendly** – three API hosts with failover, an in-app DNS cache
  (`1.1.1.1` -> `8.8.8.8` -> `Dns.SYSTEM`), light GET retries, image host fallback and offline
  fallbacks from Room.
- **No accounts** – `AuthRepository` is a disabled stub: there is no login, account or
  subscription screen.

## Architecture

```
UI (Compose, phone/tablet/TV)   ui/*, ViewModels expose StateFlow<UiState>
        |                       drawer + bottom bar live in ui/navigation/VMovieNavHost
        v
Use cases                       domain/usecase (GetHomeFeed, GetCatalogPage, GetChannels, ...)
        v
Repositories                    data/repository (Movie, Tv, Library, M3uPlaylistProvider)
        |
        +--> Room v6            data/local  (catalog pages, detail/seasons cache, channels,
        |                                    favorites, watch progress; explicit migrations)
        +--> Retrofit/OkHttp    data/remote (ApiService, FailoverInterceptor on the API client)
        +--> DNS layer          core/network (CachedDns -> CustomDns -> system, disk TTL cache)
        +--> Coil               core/image   (shared playlist client, low-RAM RGB_565 profile)
        +--> Media3             player/PlayerFactory (OkHttpDataSource on @StreamHttpClient)
```

- `core/di` – Hilt modules (`NetworkModule`, `DatabaseModule`, `CacheModule`, `RepositoryModule`)
  plus the `AppNetworkEntryPoint` used by the Compose layer (stream client, shared `HostHealth`).
- `core/cache` – retention limits per device class (`CacheLimits`) and the temp-file janitor.
- `core/download` – `DownloadManager` helper, direct links only (HLS playlists are rejected).

## Build

Requirements: **JDK 25** (pinned by `gradle/gradle-daemon-jvm.properties`, `toolchainVersion=25`),
Android SDK with API 37 (`compileSdk = release(37)`), Gradle wrapper 9.6.0.

```bash
./gradlew :app:testDebugUnitTest      # 242 unit tests, no device needed
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:assembleRelease        # R8 release APK (see signing below)
./gradlew :app:bundleRelease          # release AAB
```

Release output: `app/build/outputs/apk/release/app-release.apk` (universal: `arm64-v8a`,
`armeabi-v7a`, `x86`, `x86_64`), `app/build/outputs/bundle/release/app-release.aab` and the R8
mapping at `app/build/outputs/mapping/release/mapping.txt`.

**Signing (local):** export `VMOVIE_KEYSTORE` (path), `VMOVIE_KEYSTORE_PASSWORD`,
`VMOVIE_KEY_ALIAS` and `VMOVIE_KEY_PASSWORD` to sign with the upload key. Without them the build
falls back to the local Android debug keystore so `assembleRelease` keeps working for internal
test builds. Forcing the upload key (what CI does) is one variable away:
`VMOVIE_REQUIRE_UPLOAD_KEY=true` makes a missing `VMOVIE_KEYSTORE` fail the build instead of
producing a debug-signed release.

## Configuration (`BuildConfig`)

Every field can be overridden by an environment variable at build time; empty means the default.

| Field | Env var / GitHub Variable | Default |
|---|---|---|
| `API_KEY` | `API_KEY` | the public catalog key |
| `API_BASE_PRIMARY` | `API_BASE_PRIMARY` | `https://server-hi-speed-iran.info/api/` |
| `API_BASE_FAILOVER_1` | `API_BASE_FAILOVER_1` | `https://hostinnegar.com/api/` |
| `API_BASE_FAILOVER_2` | `API_BASE_FAILOVER_2` | `https://windowsdiba.info/api/` |
| `IPTV_PLAYLIST_URL` | `IPTV_PLAYLIST_URL` | `https://iptv-org.github.io/iptv/languages/fas.m3u` |
| `TELEGRAM_CHANNEL_URL` | `TELEGRAM_CHANNEL_URL` | `https://t.me/Vmoviee` |

- `API_BASE_*` feed `FailoverInterceptor` in order (primary first, then the failovers).
- `IPTV_PLAYLIST_URL` overrides the playlist of the **primary (Persian)** TV category only; the
  other eight categories keep their own public playlists (`TvCategory.playlistUrl`).
- `TELEGRAM_CHANNEL_URL` is the side-drawer card.

## CI – GitHub Actions release workflow

`.github/workflows/release.yml` runs on every `v*` tag push and on manual `workflow_dispatch`:

1. JDK 25 + Gradle setup, then a guard step that fails when the CI JDK does not match
   `gradle/gradle-daemon-jvm.properties` (no JDK is downloaded during the build).
2. **Signing mode**: a tag **must** have the signing secrets (the job fails otherwise). A manual
   run or a fork without secrets builds an explicit debug-signed test APK instead — a release is
   never signed silently with the debug key. CI also exports `VMOVIE_REQUIRE_UPLOAD_KEY=true`.
3. `:app:testDebugUnitTest :app:assembleRelease :app:bundleRelease`.
4. Artifacts are uploaded **before** verification, so a later failure never loses them.
5. `apksigner verify --print-certs --verbose`, then the signer identity is compared with
   `EXPECTED_SIGNER_SHA256` / `EXPECTED_SIGNER_DN` when those variables are set.
6. On a tag the APK/AAB are copied to versioned names and attached to the GitHub Release.

**Secrets** (Settings → Secrets and variables → Actions → *Secrets*):

| Secret | Purpose |
|---|---|
| `VMOVIE_KEYSTORE_BASE64` | upload keystore, base64 (`base64 -w0 upload.jks`) |
| `VMOVIE_KEYSTORE_PASSWORD` | keystore password |
| `VMOVIE_KEY_ALIAS` | key alias |
| `VMOVIE_KEY_PASSWORD` | key password |

**Variables** (same page, *Variables* tab): `API_KEY`, `API_BASE_PRIMARY`, `API_BASE_FAILOVER_1`,
`API_BASE_FAILOVER_2`, `IPTV_PLAYLIST_URL`, `TELEGRAM_CHANNEL_URL`, and optionally
`EXPECTED_SIGNER_SHA256` / `EXPECTED_SIGNER_DN` (taken from
`apksigner verify --print-certs app-release.apk`). Leave them empty to keep the defaults.

**Artifacts of a run** (tag `v1.0.0` → version `1.0.0`):

| Artifact | Contents |
|---|---|
| `v-movie-apk-1.0.0` | `app-release.apk` (universal, signed) |
| `v-movie-aab-1.0.0` | `app-release.aab` |
| `v-movie-mapping-1.0.0` | `mapping.txt.gz` (R8 mapping; `gunzip` before deobfuscating) |
| `v-movie-debug-apk-1.0.0` | `app-debug.apk` (only when the signing secrets are absent) |

The GitHub Release assets of that tag are `v-movie-1.0.0.apk` and `v-movie-1.0.0.aab`.

## Tests

`./gradlew :app:testDebugUnitTest` – 242 JVM tests covering the failover/DNS/retry layer, the M3U
parser, Room cache retention, the repositories (including the detail recovery through search),
catalog/season mapping, age-rating formatting, home-feed selection, player control rules,
subtitle style/track rules, splash timing, the refresh controller, the host-health cooldown and
the playback resume decision.

## Project layout

```
app/src/main/java/com/example/v_movie/
  core/{cache,device,di,download,image,locale,network,time,ui}   shared infrastructure
  data/{local,mapper,parser,remote,repository}                    Room, mapping, M3U, API, repos
  domain/{model,repository,usecase}                               pure models, contracts, use cases
  player/                                                         ExoPlayer factory + load control
  ui/{category,detail,favorites,genres,home,navigation,player,search,splash,tv}
app/schemas/…/AppDatabase/                                        exported Room schemas (v3..v6)
app/src/main/keepRules/                                           R8 keep rules (AGP 9 source set)
docs/                                                             screenshot used by this README
```

## Privacy & network notes

- No tracking, no analytics and no user credentials; `AuthRepository` is a disabled stub.
- Cloud backup keeps only the language preference (`res/xml/backup_rules.xml`,
  `data_extraction_rules.xml`); the Room database is dominated by the re-downloadable catalog
  cache and is transferred only phone-to-phone.
- Cleartext is allowed for third-party `http://` IPTV streams but explicitly disabled for the API
  hosts, the playlist sources and Telegram (`res/xml/network_security_config.xml`).
- The app only listens to connectivity changes to flush its in-memory DNS cache; it never changes
  a system or Wi-Fi setting.
