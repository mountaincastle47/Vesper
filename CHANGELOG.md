# Changelog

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
