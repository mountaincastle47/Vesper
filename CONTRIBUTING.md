# Contributing to Vesper

Thank you for contributing to **Vesper**! This monorepo builds 5 apps from shared TypeScript and Kotlin cores while enforcing cross-language behavioral parity.

---

## 1. Repository Layout

| Path | Package / Module | Purpose |
| :--- | :--- | :--- |
| `packages/core-ts/` | `@vesper/core` | Platform-agnostic TS domain logic (Stremio API, ranking, metadata, languages, profiles, timeline markers, HTTP-only `streamsResolver`, opt-in tree-shaken `p2pStreams`) |
| `packages/ui-ts/` | `@vesper/ui` | Shared React 19 UI components, i18n, hooks, and 6 browse pages (Chromium 79 & Zero-P2P safe) |
| `apps/windows/` | `vesper-windows` | Tauri v2 + Rust desktop app (`libmpv`, RTX VSR, Anime4K, SMI/charset, embedded `librqbit` HTTP range P2P engine) |
| `apps/webos/` | `vesper-webos` | LG webOS 6.0+ app + ES5 Node.js Luna CORS proxy; builds both Standard (`vesper`) and Direct Zero-P2P (`vesperdirect`) `.ipk` packages |
| `android/core/` | `dev.vesper.core` | Shared Android library (Media3/FFmpeg, Nuvio P2P, `LiveSubtitleAutoSyncer`, `Screen`/`Cards`, `AddonsLogic`, `DetailsLogic`, shared playback controllers) |
| `android/tv/` | `com.mountaincastle47.vesper.tv` | Android TV Leanback UI |
| `android/mobile/` | `com.mountaincastle47.vesper.mobile` | Android Mobile Jetpack Compose Material 3 UI |
| `spec/parity-fixtures/` | JSON specs | Cross-language stream ranking, subtitle ranking, and language-matching fixtures asserted by **both** Vitest and JUnit |

---

## 2. Prerequisites

- **Node.js 22+** and **npm 10+**
- **Rust stable** (`cargo`, MSVC build tools on Windows; no `cmake`, `clang`, or `nasm` required)
- **JDK 21** and **Android SDK** (for `android/` builds & tests)
- **Windows desktop runtime (optional for full NSIS bundling):** run `powershell -ExecutionPolicy Bypass -File apps/windows/scripts/fetch-runtime.ps1` to download `libmpv-2.dll` and Anime4K shaders into `apps/windows/`.

Install JS workspace dependencies from the repo root:
```bash
npm ci
```

---

## 3. Cross-Language Parity Fixtures (`spec/parity-fixtures/`)

Whenever you change stream ranking, subtitle ranking, or language normalization:
1. Add or update test cases in `spec/parity-fixtures/` (`stream-ranking.json`, `subtitle-ranking.json`, `language-matching.json`).
2. Update both `@vesper/core` and `android/core` so both suites stay 100% green:
   ```bash
   npm run test:core
   cd android && ./gradlew :core:testDebugUnitTest --no-daemon
   ```

---

## 4. LG webOS Chromium 79 & Zero-P2P Rules

LG webOS 6.0 runs **Chromium 79** and an older **ES5-compatible Node.js** runtime for Luna services. Keep these hard rules in mind when editing `packages/ui-ts` or `apps/webos`:
1. **Zero CSS flex `gap`:** Chromium 79 does not support `gap` on flexbox containers. Use `margin-left` / `margin-right` sibling spacing (`> * + *`) instead. (`packages/ui-ts/src/ui.test.ts` guards against inline flex `gap`.)
2. **ES5-only Luna service:** `apps/webos/service/service.js` must remain strict ES5 (no `const`/`let`, arrow functions, optional chaining, or `async/await`).
3. **Airtight `VITE_NO_P2P=1` tree-shaking:**
   - Never import `@vesper/core/p2pStreams` from `@vesper/core` (`index.ts`) or `@vesper/ui`.
   - Never destructure `disableP2P` in webOS wrapper props; guard all P2P references behind `if (!__NO_P2P__)` so Rollup dead-code-eliminates every P2P string.
   - `apps/webos/scripts/build-flavor.mjs` (`auditBundle`) and `apps/webos/scripts/run-ipk-virtual.mjs --no-p2p --check-only` automatically fail the build if any forbidden P2P/torrent/magnet string leaks into `vesperdirect`.

---

## 5. TMDB API Key Configuration

Public source and CI contain **no hardcoded TMDB API key**.
- **At runtime:** Users can enter their own free TMDB v3 API key in **Settings** on any platform (or leave it blank for graceful fallback to Cinemeta/addon metadata).
- **Optional build-time injection (private builds only):**
  - TypeScript / Vite: `VITE_TMDB_API_KEY=<your_key>`
  - Android Gradle: `TMDB_API_KEY=<your_key>` (env var or `-PTMDB_API_KEY=...`)

---

## 6. Android Release Signing Setup

Release builds (`:tv:assembleRelease`, `:mobile:assembleRelease`) **fail fast** if no release keystore is configured, preventing accidental debug-key releases in CI.

### Local Debug-Signed Release Testing
Pass `-PdebugKey` explicitly for local testing only:
```bash
cd android
./gradlew :tv:assembleRelease :mobile:assembleRelease -PdebugKey --no-daemon
```

### Creating a Persistent Release Keystore
```bash
keytool -genkeypair -v \
  -keystore vesper-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias vesper
```

### Local Signed Release Builds
Create `android/keystore.properties` (gitignored — **never commit**):
```properties
storeFile=../vesper-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=vesper
keyPassword=YOUR_KEY_PASSWORD
```

### GitHub Actions Release Secrets (Required for Tagged `v*` Releases)
Encode your keystore to base64 and upload the 4 secrets with GitHub CLI:
```bash
# PowerShell:
# [Convert]::ToBase64String([IO.File]::ReadAllBytes("vesper-release.jks")) | gh secret set ANDROID_KEYSTORE_BASE64 -R mountaincastle47/Vesper

# macOS / Linux:
base64 -w 0 vesper-release.jks | gh secret set ANDROID_KEYSTORE_BASE64 -R mountaincastle47/Vesper
gh secret set ANDROID_KEYSTORE_PASSWORD -R mountaincastle47/Vesper
gh secret set ANDROID_KEY_ALIAS -R mountaincastle47/Vesper
gh secret set ANDROID_KEY_PASSWORD -R mountaincastle47/Vesper
```

---

## 7. Full Local Verification Gate

Before opening a pull request, run:

```bash
# 1. TypeScript core, shared UI, Windows & webOS (standard + no-p2p) tests
npm run test:ts

# 2. Windows frontend build & Rust tests / release check
npm --workspace vesper-windows run build
cargo test --manifest-path apps/windows/src-tauri/Cargo.toml
cargo check --release --manifest-path apps/windows/src-tauri/Cargo.toml

# 3. Dual LG webOS IPK builds & virtual IPK verification
npm run build:webos:all
(cd apps/webos && node scripts/run-ipk-virtual.mjs --check-only && node scripts/run-ipk-virtual.mjs --no-p2p --check-only)

# 4. Android core, TV & Mobile tests, lint, and release assembly
(cd android && ./gradlew :core:testDebugUnitTest :tv:testDebugUnitTest :mobile:testDebugUnitTest :tv:lintDebug :mobile:lintDebug :tv:assembleRelease :mobile:assembleRelease -PdebugKey --no-daemon)
```
