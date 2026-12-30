# Changelog

## v1.1.0
Major architectural, security, deduplication, performance, embedded P2P, and release-hardening milestone across all 5 Vesper editions.

### Security, CI & Release Hardening
- **Removed Hardcoded TMDB API Key:** Eliminated the shared hardcoded TMDB key from `packages/core-ts` and `android/core`; replaced with optional build-time env injection (`VITE_TMDB_API_KEY` / `TMDB_API_KEY`), user-configurable TMDB API Key settings with live verification across all platforms, and graceful addon-metadata fallback when unset.
- **Strict Android Release Signing:** `:tv:assembleRelease` and `:mobile:assembleRelease` now fail fast unless `android/keystore.properties` or CI signing environment variables are provided, requiring explicit `-PdebugKey` for local/PR debug-signed testing.
- **Hardened Unified CI & Automated Tag Releases:** Removed leftover `apps/webos/.github/workflows/ci.yml`; gated Windows `npm --workspace vesper-windows run build` unconditionally on every PR and push; added a tag-triggered `release` job in `.github/workflows/ci.yml` that uploads all 5 built artifacts (`Vesper_*_x64-setup.exe`, `Vesper-TV-*.apk`, `Vesper-Mobile-*.apk`, `com.mountaincastle47.vesper_*_all.ipk`, `com.mountaincastle47.vesperdirect_*_all.ipk`) plus `SHA256SUMS.txt` once all CI jobs pass.
- **Legacy Repo Cleanup:** Archived `mountaincastle47/Alder-webOS-NoP2P` with the `[Archived — Moved to mountaincastle47/Vesper]` notice matching the other legacy repos.

### Monorepo Deduplication & Parity
- **Unified `@vesper/core` (`packages/core-ts`):** Deduplicated `stremio.ts`, `streamsResolver.ts`, `languages.ts`, `profiles.ts`, `types.ts`, and `ambientGlow.ts` across Windows and LG webOS with clean injected adapters and a separate opt-in `@vesper/core/p2pStreams` entrypoint so `VITE_NO_P2P=1` tree-shaking stays airtight.
- **New `@vesper/ui` (`packages/ui-ts`):** Extracted shared i18n, metadata/search hooks, shared components (`ErrorBoundary`, `VolumeIcon`, `TvSelect`, `PosterCard`, `LanguageDropdown`, `MetadataLanguageDropdown`, `SourcesModal`, `ProfilePicker`), and all 6 main pages (`HomePage`, `DetailsPage`, `SearchPage`, `LibraryPage`, `DiscoverPage`, `AddonsPage`) while preserving Chromium 79 safety.
- **Unified `android/core` (`dev.vesper.core`):** Moved shared `Screen.kt`, `Cards.kt`, `AddonsLogic.kt`, `DetailsLogic.kt`, and core playback controllers (`SkipAndUpNextController`, `StreamFailoverController`, `SubtitleSyncCoordinator`) into `:core` for both `:tv` and `:mobile`.
- **Expanded Parity Fixtures:** Added `spec/parity-fixtures/language-matching.json` and expanded stream/subtitle ranking specs verified by both Vitest and JUnit.

### Refactoring & LG webOS Chromium 79 Performance
- **Decomposed Monolithic Files:** Split all 7 oversized files across Kotlin and TypeScript into cohesive single-responsibility modules:
  - `android/tv/.../PlayerActivity.kt` (229.7 KB → 84.3 KB), `MainActivity.kt` (185.6 KB → 63.0 KB), and `DetailsActivity.kt` (89.9 KB → 21.0 KB)
  - `android/mobile/.../PlayerActivity.kt` (124.0 KB → 50.2 KB)
  - `apps/webos/src/App.tsx` (105.4 KB → 22.2 KB)
  - `apps/windows/src/components/PlayerOverlay.tsx` (70.1 KB → 42.6 KB) and `App.tsx` (65.4 KB → 18.8 KB, isolating high-frequency playback ticks in `WindowsPlayerContainer`)
- **webOS Runtime Performance:** Isolated high-frequency playback ticks in `WebOsPlayerContainer`, memoized `NavRail` & `TopBar`, removed expensive `box-shadow` transitions, added `contain: layout style` on poster cards, and tightened 10-foot TopBar spacing so `Anime Schedule` never clips at 1280px.
- **Windows UI Polish:** Fixed leftover `A` → `V` NavRail logo and added `.browse-stage-root` / `.browse-backdrop` / `.browse-hero` CSS rules for the shared `@vesper/ui` HomePage.

### Windows Embedded P2P Engine (Beta)
- **Built-in Rust `librqbit` HTTP Range Streamer (`torrent_engine.rs`):** Enables out-of-the-box Windows P2P torrent streaming with zero external runtime dependencies, preferring an already-running external Stremio Service (`127.0.0.1:11470`) when detected, strictly gated behind `disableP2P`, with immediate client-disconnect seek-abort cancellation, bounded cold-swarm metadata timeouts with leak-free failover, orphaned dead-PID temp-cache sweeping on startup, clean exit cleanup, and a `Beta` status badge in Settings.

### Unified Branding, Subtitle Accuracy & Live UX Polish
- **Unified Vesper Brand Assets Across All 5 Editions:** Replaced leftover Alder/`A` icons and TV banners with a unified gold-on-obsidian geometric **V + 4-point evening star** emblem and matching TV banner across Windows (`icon.ico`, `icon.png`), LG webOS (`icon.png`, `largeIcon.png`, `splashBackground.png`, `generate-icons.mjs`), Android TV, Android Mobile, and `android/core` (`logo_transparent.xml`).
- **Korean & CJK Subtitle Decoding Hardening (All 5 Apps):** Removed positive `Han` scoring from Korean charset profiles and guarded CP949/EUC-KR decoding against falling through to `gb18030`/`big5` Chinese on stray bad bytes (`SubtitleDecoder.kt`, `charset.rs`, `subtitleSync.ts`); added `SmiConverter.isSmi()` and cache bump (`sub3-` → `sub4-`) in `SubtitleFiles.kt`; updated `validateTargetScript` / `validate_target_script` across TypeScript, Rust, and Kotlin to count all Unicode letters (not just ASCII) and enforce a strict 20% target-script ratio so mislabeled Chinese subtitles are rejected for Korean.
- **LG webOS Remote Controls & Multi-Candidate Fallback:** Enabled Android-TV-style direct playback controls (`Enter`/`OK` immediately toggles Play/Pause and `Left`/`Right` seek ±10s from a hidden HUD); added top-6 candidate subtitle fallback on load and manual selection in `useWebOsSubtitles.ts`; normalized active language filtering for multi-language lists (`eng,en,kor,ko`).
- **Android TV & Mobile Fixes:** Fixed Quick Switch Sub (`resolveCycleSubtitleLang` + embedded track lang tracking) so cycling stays on the currently active subtitle language instead of jumping back to English; cleaned up all 22 UTF-8 mojibake strings (`−`, `·`, `—`, `‹`, `›`, `×`) across 6 Android player files and `android/core/src/main/res/values/strings.xml` using safe Unicode escapes.
- **Windows & webOS Home Hierarchy & Filter Pills:** Added `All · Movies · Series` Home category filter pills, hero kicker badge (`Continue Watching · S# E#` / `Featured · Movie/Series`), rail type & item-count pills, compact single-line `Remove` button, and fixed `.rails-container` stacking / `.browse-hero` + `.hero-brand-slot` clipping so 2-line titles never clip or overlap the navbar.
- **Test Isolation & Regression Coverage:** Added isolated per-test cache directories (`TorrentEngine::with_cache_dir`) to eliminate a parallel `cargo test` race; added regression tests across Vitest, JUnit, and Rust for Chinese-mislabeled-as-Korean rejection, CP949 stray-byte preservation, multi-language filtering, and `resolveCycleSubtitleLang`.

### Documentation
- Overhauled root `README.md` with real cross-platform screenshots (`docs/screenshots/`), 5-edition matrix, architecture overview, and non-technical install guides for all platforms; added `CONTRIBUTING.md`.

## v1.0.1
Stability, parity, and packaging hardening across all 5 Vesper variations (Windows, LG webOS Standard & Direct Zero-P2P, Android TV, and Android Mobile).

### Fixes & Improvements
- **LG webOS Direct (`--no-p2p`) Luna Service Fix:** Case-insensitive rewrite of `new Service("com.mountaincastle47.vesperdirect.service")` in `package-ipk.mjs` with strict packaging and virtual-IPK assertions so the Direct build registers its own isolated Luna bus ID.
- **webOS Chromium 79 & Auto-Sync Parity:** Replaced remaining flex `gap` rules with `margin-left` sibling spacing; enabled automatic multi-reference consensus + Audio-VAD fallback on initial subtitle load; fixed ISO-639-2 embedded subtitle matching (`spa`/`jpn`/`chi`); fixed `speechF1ScoreSec` cue-end matching; unified `validateTargetScript` via `@vesper/core/scriptValidation`; delegated ranking helpers to `@vesper/core/ranking`; enabled Poster Ratings toggle to turn ratings back on when `ratingsDisplay` is `off`.
- **Windows Player & Packaging Hardening:** Updated `run.bat` to launch `vesper.exe`; cleared `http-header-fields` and reset `sub-delay` before `loadfile`; closed playback speed menu before exiting fullscreen on `Escape`; hardened individual subtitle file picker with FPS timeout + consensus reference sync + `user-sub-override`; aligned `smi.rs` `validate_target_script` to the strict 20% target-script ratio; updated `sub_autosync.lua` embedded resync message and `@vespervad` filter label; removed redundant nested CI file.
- **Android Core, TV & Mobile Parity:** Disabled upstream `aradhyas8/Alder` crash reporting endpoint; fixed Android TV `SettingsActivity` defaults (`disableP2P`, `autoSkipIntro`, `autoSkipOutro`, `oledMode`, `subPos=12%`) and live OLED recreation; enabled Mobile Poster Ratings toggle to restore `imdb` when `ratings` is `off`; migrated subtitle sync cache from `alder_sub_sync_cache` to `vesper_sub_sync_cache`; updated remaining `User-Agent` and APK installer session strings to `Vesper`.
- **Docs & Tests:** Updated `apps/windows/README.md` and `apps/webos/README.md` links/branding to `mountaincastle47/Vesper` and added targeted script-validation and settings regression tests.

## v1.0.0
Initial unified release of **Vesper** — combining all 5 apps (Windows, LG webOS Standard, LG webOS Direct Zero-P2P, Android TV, and Android Mobile) into a single monorepo with shared core modules, cross-platform parity fixtures, and a unified CI & release pipeline.

### Highlights
- **Shared Core Architecture:**
  - `@vesper/core` (`packages/core-ts`) powers shared metadata, Stremio API, stream/subtitle ranking, timeline markers, language normalization, volume math, caching, ambient glow, and updater logic for both Windows and LG webOS.
  - `android/core` (`dev.vesper.core`) powers shared playback, networking, subtitle decoding/auto-sync, stream resolution, profiles, ratings, settings, and updater logic for both Android TV (`:tv`) and Android Mobile (`:mobile`).
- **Cross-Platform Parity Fixtures (`spec/parity-fixtures/`):** Verified by both Vitest and JUnit so all 5 apps share identical stream and subtitle ranking behavior (including season-only mismatch rejection, non-Latin localized title safety, target-script validation, and episode mismatch penalties).
- **Quick Switch Sub & Embedded-First Sync:** One-tap in-player alternate subtitle cycling, embedded-first priority without unwanted auto-sync refinement, hardened Audio-VAD fallback, and mid-stream drift freeze guard (`curSc >= 0.42`).
- **Per-Title Persistence & Aggressive Buffering:** Remembers subtitle language and playback speed per profile & canonical title across restarts, next episode, Continue Watching, and stream switches; RAM-scaled `libmpv` cache (Windows) and `180s`–`600s` + `180s` back-buffer Media3 cache (Android TV & Mobile).
- **Clean Rebrand & Separate App IDs:** Distinct `Vesper` branding and non-colliding package/app identifiers across Windows, LG webOS, Android TV, and Android Mobile.
