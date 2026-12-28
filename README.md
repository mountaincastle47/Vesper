# Vesper

**Vesper** is a unified, multi-platform Stremio cinema client built around a calm "Press Play" experience — shipping all 5 apps from a single monorepo with shared core libraries, parity-tested stream/subtitle ranking, and a single release pipeline.

If you enjoy Vesper, consider supporting development: [Buy Me a Coffee](https://buymeacoffee.com/fdjs3tizpw)

## Platforms & Apps

| Platform | App ID | Artifact | Highlights |
|---|---|---|---|
| **Windows** | `com.mountaincastle47.vesper` | `Vesper_1.0.0_x64-setup.exe` | Tauri v2 + Rust + React 19 + embedded `libmpv` (`vo=gpu-next`, `d3d11va`), RTX VSR with standby detection, Anime4K, Dialogue Boost, RAM-scaled buffering, YouTube-style speed popover, auto-hide cursor, IntroDB skip, Discord RPC |
| **LG webOS (Standard)** | `com.mountaincastle47.vesper` | `com.mountaincastle47.vesper_1.0.0_all.ipk` | Chromium 79 compatible, bundled Node.js Luna CORS proxy, codec-safe ranking, `.smi`/EUC-KR/CP949, pure-JS auto-sync, UI Scale, D-pad Settings tabs |
| **LG webOS (Direct Zero-P2P)** | `com.mountaincastle47.vesperdirect` | `com.mountaincastle47.vesperdirect_1.0.0_all.ipk` | Compile-time stripped (`VITE_NO_P2P=1`) HTTP/HTTPS-only edition with zero P2P/torrent strings or engines |
| **Android TV** | `com.mountaincastle47.vesper.tv` | `Vesper-TV-v1.0.0.apk` | Leanback 10-foot UI, Media3 + Jellyfin FFmpeg decoder, `180s`–`600s` + `180s` back-buffer cache, lock-free live subtitle auto-sync, universal poster ratings, Continue Watching dedup |
| **Android Mobile** | `com.mountaincastle47.vesper.mobile` | `Vesper-Mobile-v1.0.0.apk` | Jetpack Compose Material 3 phone UI, swipe brightness/volume & double-tap seek gestures, PiP, Nuvio Engine P2P, external player handoff |

## Monorepo Architecture

```text
Vesper/
├── packages/core-ts/        # @vesper/core — shared TypeScript services & parity tests (Windows + webOS)
├── apps/
│   ├── windows/             # Tauri v2 + Rust + React 19 desktop app (libmpv, RTX VSR)
│   └── webos/               # React 19 LG webOS app (builds Standard + Direct Zero-P2P .ipk)
├── android/
│   ├── core/                # Shared Android library (dev.vesper.core) + parity tests
│   ├── tv/                  # Android TV Leanback app (com.mountaincastle47.vesper.tv)
│   └── mobile/              # Android Mobile Compose app (com.mountaincastle47.vesper.mobile)
├── spec/parity-fixtures/    # Shared JSON fixtures verified by both Vitest & JUnit
└── .github/workflows/ci.yml # Unified CI pipeline
```

## Development

```bash
# Install JS workspaces
npm install

# Run @vesper/core parity tests + Windows + webOS tests
npm run test:ts

# Package both LG webOS .ipk flavors
npm run build:webos:all

# Run Android multi-module tests, lint, and release APKs
cd android
./gradlew :core:testDebugUnitTest :tv:testDebugUnitTest :mobile:testDebugUnitTest :tv:lintDebug :mobile:lintDebug :tv:assembleRelease :mobile:assembleRelease --no-daemon

# Build Windows NSIS installer
npm run build:windows
```

## License & Attribution

Vesper is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE).

Vesper builds upon and credits these open-source projects:
- [aradhyas8/Alder](https://github.com/aradhyas8/Alder) — original Alder TV client UX & architecture
- [allecsc/Stremio-Kai](https://github.com/allecsc/Stremio-Kai) — intro/outro skip UX, volume HUD, and playback polish
- [Zaarrg/stremio-community-v5](https://github.com/Zaarrg/stremio-community-v5) — community desktop player enhancements
- [mountaincastle47/Stremio-Kai-RTX-VSR](https://github.com/mountaincastle47/Stremio-Kai-RTX-VSR) — RTX Video Super Resolution integration
