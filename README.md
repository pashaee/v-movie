# v-movie

**v-movie** is a modern Android app to stream movies, series and live TV (IPTV) on phones, tablets and Android TV — with Persian subtitles, offline-friendly caching and smooth playback even on weak networks. Built with Kotlin and Jetpack Compose.

> استریم فیلم و سریال و پخش زنده تلویزیون (IPTV) با زیرنویس فارسی — روی موبایل، تبلت و اندروید تی‌وی، بهینه برای اینترنت ضعیف.

![v-movie home screen — Android IPTV player and movie streaming app](docs/screenshot.webp)

## ✨ Features

- **Movies & Series Catalog**: Stream the latest 2026 releases with a hero carousel, genre/year filters, cast & age-rating info, quality selection and direct download links for offline watching.
- **Live TV (IPTV)**: Watch live channels from curated M3U playlists — Persian, IRIB, news, movies, sports, music, entertainment, kids and documentary — with search, local filtering and per-category caching.
- **Smooth Player**: Media3 (ExoPlayer) tuned separately for VOD and live streams, low-RAM profile for TV boxes, resume playback, brightness control and clean white-outlined Persian subtitles (no black box).
- **Every Screen**: Adaptive phone/tablet layouts, full D-Pad and pointer/mouse navigation on Android TV, enforced dark theme and a polished splash screen.
- **Weak-Network Resilience**: Multi-server API failover, DNS caching (`1.1.1.1` / `8.8.8.8` + system fallback), smart retries and offline fallbacks keep the stream alive on unstable connections.
- **Privacy First**: No user accounts, no tracking, and no analytics.

## 🛠️ Tech Stack

- **UI & DI**: Kotlin, Jetpack Compose, Hilt
- **Data & Network**: Room, Retrofit, OkHttp (Failover Interceptor + DNS Cache), Coil (Low-RAM `RGB_565`)
- **Playback**: AndroidX Media3 (ExoPlayer)

## 📥 Releases

Automated CI/CD via GitHub Actions generates signed Universal APKs (4 ABIs) and AABs on every `v*` tag push. Check the [Releases](../../releases) page for the latest stable builds.

## 🌐 Community

- **Telegram**: [t.me/Vmoviee](https://t.me/Vmoviee)