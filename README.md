Markdown
# v-movie

Modern Android, tablet, and Android TV media catalog and live IPTV client built with Kotlin and Jetpack Compose.

## Highlights

- **Multi-Form-Factor UI:** Enforced dark theme, D-pad + pointer/mouse support for Android TV, adaptive layouts for phones and tablets, bottom navigation, drawer menu, and a splash intro.
- **Catalog & Discovery:** 12-item hero banner, category hub, genre/year/IMDb sorting, cleaned synopses, quality selectors, and direct downloads.
- **Live IPTV:** Curated M3U categories (including Persian, IRIB, News, Movies, Sports, Music, Entertainment, Kids, and Documentary) with per-category Room caching.
- **Resilient Networking & Player:** Multi-server failover, custom DNS caching (`1.1.1.1` / `8.8.8.8` with system fallback), low-RAM Coil profiles, auto-landscape playback, buffered Media3 streams, outlined subtitles, track selection, and brightness controls.
- **Automated Releases:** Signed Universal APK & AAB builds via GitHub Actions on `v*` tags.

## Tech Stack

- **UI & DI:** Kotlin, Jetpack Compose, Hilt
- **Data & Network:** Room, Retrofit, OkHttp (failover + DNS cache), Coil (low-RAM `RGB_565`)
- **Playback:** AndroidX Media3 (ExoPlayer)

## Community

- Telegram: [t.me/Vmoviee](https://t.me/Vmoviee)
