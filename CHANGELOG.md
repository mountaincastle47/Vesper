# Changelog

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
