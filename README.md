# Vesper

**Calm, cinema-grade Stremio client across Windows, LG webOS, Android TV, and Android Mobile.**

Press Play and it plays — automatic best-match stream selection, silent failover, multi-tier live subtitle auto-sync (with `.smi`/CP949/EUC-KR support), multi-profile households, universal RPDB poster ratings, and desktop NVIDIA RTX VSR / Anime4K — unified in a single monorepo with cross-language parity tests.

[![CI](https://github.com/mountaincastle47/Vesper/actions/workflows/ci.yml/badge.svg)](https://github.com/mountaincastle47/Vesper/actions/workflows/ci.yml)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-Support%20Vesper-FFDD00?logo=buy-me-a-coffee&logoColor=black)](https://buymeacoffee.com/fdjs3tizpw)

---

## Visual Showcase

| Vesper for Windows — Home | Vesper for Windows — Desktop & P2P Engine |
| :---: | :---: |
| ![Vesper for Windows Home](docs/screenshots/windows-home.png) | ![Vesper for Windows Settings](docs/screenshots/windows-settings.png) |

| Vesper for LG webOS — Home (10-foot TV UI) | Vesper Direct for LG webOS — Zero-P2P Edition |
| :---: | :---: |
| ![Vesper for LG webOS Home](docs/screenshots/webos-home.png) | ![Vesper Direct for LG webOS Zero-P2P](docs/screenshots/webos-direct.png) |

| Vesper for Android TV (Leanback) | Vesper for Android Mobile (Material 3) |
| :---: | :---: |
| ![Vesper for Android TV](docs/screenshots/android-tv-home.png) | ![Vesper for Android Mobile](docs/screenshots/android-mobile-home.png) |

---

## 5 Editions, 1 Unified Codebase

| Feature | Windows (`vesper-windows`) | LG webOS Standard | LG webOS Direct (Zero-P2P) | Android TV (`:tv`) | Android Mobile (`:mobile`) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **App / Package ID** | `com.mountaincastle47.vesper` | `com.mountaincastle47.vesper` | `com.mountaincastle47.vesperdirect` | `com.mountaincastle47.vesper.tv` | `com.mountaincastle47.vesper.mobile` |
| **UI & Player Engine** | Tauri v2 + React 19 + `libmpv` (`gpu-next` / `d3d11va`) | React 19 (Chromium 79) + HTML5 Video + Luna CORS Proxy | React 19 (Chromium 79) + HTML5 Video + Isolated Luna Proxy | Native Leanback + Media3 ExoPlayer + Jellyfin FFmpeg | Jetpack Compose Material 3 + Media3 ExoPlayer + PiP |
| **P2P / Torrents** | **Built-in Rust `librqbit` engine** + optional Stremio Service (`Disable P2P` toggle) | External Stremio Service (`Disable P2P` toggle) | **Stripped at compile time (`VITE_NO_P2P=1`)** — HTTP/HTTPS only | Built-in Nuvio Engine (`Disable P2P` toggle) | Built-in Nuvio Engine (`Disable P2P` toggle) |
| **Subtitle Intelligence** | 3-tier auto-sync (cache → consensus ref → Audio-VAD), `.smi`/CP949, embedded-first, Quick Switch Sub | 3-tier pure-JS auto-sync + Audio-VAD, `.smi`/CP949, embedded-first, Quick Switch Sub | Same as Standard | 3-tier `LiveSubtitleAutoSyncer` + `SpeechVadAudioProcessor`, `.smi`/CP949 | Same as Android TV |
| **Video Enhancement** | NVIDIA RTX VSR (with standby/DV/Anime4K guards), Anime4K GLSL, optional SVP, Dialogue Boost | Codec-safe ranking (avoids DTS/TrueHD/DV-only), OLED mode | Same as Standard | HDR/DV device capability filtering, OLED mode, WatchNext | Touch gestures (volume/brightness/seek), PiP, OLED mode |
| **Ratings & Profiles** | Multi-profile + PINs, RPDB poster ratings, optional TMDB / MDBList | Multi-profile + PINs, RPDB poster ratings, optional TMDB / MDBList | Same as Standard | Multi-profile, RPDB poster ratings, optional TMDB | Multi-profile, RPDB poster ratings, optional TMDB |

---

## Monorepo Architecture

```text
Vesper/
├── packages/
│   ├── core-ts/          # @vesper/core — Stremio API, ranking, metadata, languages, profiles, timeline markers,
│   │                     #   ambient glow, HTTP-only streamsResolver, opt-in tree-shaken p2pStreams
│   └── ui-ts/            # @vesper/ui — Shared i18n, hooks, components (PosterCard, SourcesModal, ProfilePicker,
│                         #   LanguageDropdown, TvSelect) & 6 main pages (Chromium 79 + Zero-P2P safe)
├── apps/
│   ├── windows/          # Tauri v2 + Rust (libmpv, RTX VSR, Anime4K, SMI/charset, embedded librqbit P2P)
│   └── webos/            # LG webOS 6.0+ (Chromium 79) + ES5 Node Luna proxy; emits Standard & --no-p2p IPKs
├── android/
│   ├── core/             # dev.vesper.core — Shared Screen/Cards, playback controllers, LiveSubtitleAutoSyncer,
│   │                     #   Media3/FFmpeg, Nuvio P2P, Addons/Details logic, Tmdb/Rpdb/Stremio clients
│   ├── tv/               # Android TV Leanback app (com.mountaincastle47.vesper.tv)
│   └── mobile/           # Android Mobile Compose Material 3 app (com.mountaincastle47.vesper.mobile)
└── spec/
    └── parity-fixtures/  # Cross-language JSON test specs asserted by BOTH Vitest (TS) and JUnit (Kotlin)
```

---

## Installation & Setup Guides

Download the latest binaries for your platform from the **[GitHub Releases](https://github.com/mountaincastle47/Vesper/releases)** page.

### 1. Windows (`Vesper_*_x64-setup.exe`)
1. Download and run `Vesper_<version>_x64-setup.exe`. (If Windows SmartScreen warns about an unsigned open-source installer, click **More info → Run anyway**.)
2. Launch **Vesper**, sign in with your Stremio account (or choose **Local / Guest** to browse immediately), and complete the quick first-time setup.
3. **Streaming Mode (Zero Setup):**
   - **Debrid / Direct HTTP addons** work out of the box.
   - **Torrent / P2P addons** work out of the box via Vesper's **built-in Rust `librqbit` P2P engine** — no separate Stremio installation needed. If you already run Stremio Service on `http://127.0.0.1:11470`, Vesper automatically prefers it.
   - Want strict HTTP/Debrid-only playback? Enable **Disable P2P Streaming** in **Settings → Playback & Streams**.
4. **NVIDIA RTX VSR & Anime4K (Optional):**
   - Requires an NVIDIA RTX 20/30/40/50-series GPU with RTX Video Super Resolution enabled in the NVIDIA App / Control Panel.
   - Toggle **RTX VSR** or **Anime4K** presets in **Settings → Video & RTX VSR** or live inside the player's **Video / RTX** drawer.
5. **Optional TMDB API Key:**
   - Vesper works without any API key using Cinemeta/addon metadata. For richer localized titles, cast photos, and metadata, paste a free personal TMDB v3 API key in **Settings → Appearance & Metadata** and click **Verify**.

### 2. LG webOS (`com.mountaincastle47.vesper_*.ipk` or `vesperdirect_*.ipk`)
Choose the edition that fits your household:
- **Standard (`com.mountaincastle47.vesper_*.ipk`)**: Full Vesper for LG webOS with optional external Stremio Streaming Server support and a `Disable P2P` toggle.
- **Direct Zero-P2P (`com.mountaincastle47.vesperdirect_*.ipk`)**: Every P2P, torrent, and magnet code path is stripped at compile time (`VITE_NO_P2P=1`) and verified by an automated bundle audit. Installs under its own App ID (`com.mountaincastle47.vesperdirect`) and isolated Luna service (`com.mountaincastle47.vesperdirect.service`) so it can coexist side-by-side with Standard.

**How to install on your LG TV / CineBeam projector:**
1. On your LG TV, install **Developer Mode** from the LG Content Store, sign in with a free LG Developer account, turn on **Dev Mode Status**, and turn on **Key Server**.
2. On your PC, download **[webOS Dev Manager](https://github.com/webosbrew/dev-manager-desktop/releases)** (no command line required).
3. Connect webOS Dev Manager to your TV's IP address using the passphrase shown in the TV's Developer Mode app.
4. Click **Install** in webOS Dev Manager and select the `.ipk` file you downloaded from Vesper Releases.
5. *(Optional)* If you use **[webOS Homebrew Channel](https://github.com/webosbrew/webos-homebrew-channel)**, you can also install the `.ipk` directly through Homebrew Channel or Dev Manager without needing to renew Developer Mode every 1,000 hours.

### 3. Android TV & Android Mobile (`Vesper-TV-*.apk` & `Vesper-Mobile-*.apk`)
Both apps use distinct package IDs (`com.mountaincastle47.vesper.tv` and `com.mountaincastle47.vesper.mobile`), so you can install both side-by-side on tablets, foldables, or dual-use devices with zero conflicts.

1. Download `Vesper-TV-<version>.apk` (for Google TV / NVIDIA Shield / Fire TV / Android TV) or `Vesper-Mobile-<version>.apk` (for Android phones & tablets).
2. Enable **Install unknown apps** for your browser or file manager (on Android TV, apps like **Downloader** or **Send Files to TV** make sideloading effortless).
3. Open the APK to install.
4. Launch **Vesper**, sign in with Stremio (or add multiple household profiles), and optionally enter a free TMDB API key or RPDB key in **Settings**.
5. **P2P Control:** Built-in Nuvio P2P torrent streaming is included; toggle **Disable P2P** in **Settings** anytime if you only use Debrid/HTTP addons.

---

## Development & Contributing

See **[CONTRIBUTING.md](CONTRIBUTING.md)** for the full monorepo setup, cross-language parity-fixture workflow, LG webOS Chromium 79 constraints, Android release signing setup, and verification commands.

---

## Credits & License

Vesper is licensed under the **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)**.

Built with gratitude, ideas, and upstream engineering from:
- **[aradhyas8/Alder](https://github.com/aradhyas8/Alder)** — Calm "Press Play" UX philosophy, Android TV architecture, and device-capability stream resolution
- **[allecsc/Stremio-Kai](https://github.com/allecsc/Stremio-Kai)** — Windows `libmpv` presets, Anime4K, Dialogue Boost, skip-intro/outro mechanics, and Volume HUD inspiration
- **[Zaarrg/stremio-community-v5](https://github.com/Zaarrg/stremio-community-v5)** — Desktop tray, PiP, and Stremio desktop integration patterns
- **[mountaincastle47/Stremio-Kai-RTX-VSR](https://github.com/mountaincastle47/Stremio-Kai-RTX-VSR)** — NVIDIA RTX Video Super Resolution integration and conflict-guard scripts

If Vesper saves you time or makes movie night better, consider supporting development:
**[Buy Me a Coffee](https://buymeacoffee.com/fdjs3tizpw)**
