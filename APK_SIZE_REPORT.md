# Lumee Browser — Phase 1 APK Size Audit Report

**Audited Artifact:** `app/build/outputs/apk/debug/app-debug.apk`  
**Total File Size:** `570,890,631 bytes` (**544.44 MiB** / **570.89 MB** decimal)  
**Uncompressed Payload Sum:** `626,302,331 bytes` (**597.29 MiB**)  
**Compressed Payload Sum (ZIP):** `570,053,213 bytes` (**543.65 MiB**, excluding central directory & v2 signing block)  
**Estimated Baseline Raw Download Size (HTTP/unsplit):** ~544.4 MiB  

> **Measurement Note:** `apkanalyzer.bat` (`cmdline-tools`) is not installed in the local Android SDK directory; every figure below was measured directly from the ZIP entries and binary artifacts inside `app-debug.apk`.

---

## 1. Root Cause Summary

**92.46%** of the compressed APK (`502.63 MiB` of `543.65 MiB`) is unsplit **Mozilla GeckoView native shared libraries (`.so`) across four CPU architectures (`x86_64`, `arm64-v8a`, `armeabi-v7a`, `x86`)**, stored uncompressed inside a **universal debug APK**. Adding `19` unminified debug DEX files (`25.11 MiB` compressed / `78.04 MiB` raw, largely from unshrunk Compose Material Icons Extended, unused Navigation dependencies, Kotlin stdlib/coroutines, Room, and GeckoView Java wrappers) plus GeckoView's bundled `assets/omni.ja` (`14.38 MiB` compressed / `14.95 MiB` raw) brings the universal debug APK to `544.44 MiB`.

---

## 2. Exact Component Breakdown (`app-debug.apk`)

| Category | Entry Count | Uncompressed Size | Compressed ZIP Size | % of APK Payload |
|---|---:|---:|---:|---:|
| **Native Libraries (`lib/`)** | 53 `.so` files | `502.63 MiB` | `502.63 MiB` (stored) | **92.46%** |
| **DEX Bytecode (`classes*.dex`)** | 19 files | `78.04 MiB` | `25.11 MiB` | **4.62%** |
| **Assets (`assets/omni.ja`)** | 1 file | `14.95 MiB` | `14.38 MiB` | **2.65%** |
| **Resources (`res/`)** | 114 files | `0.84 MiB` | `0.82 MiB` | **0.15%** |
| **Compiled Resource Table (`resources.arsc`)** | 1 file | `0.66 MiB` | `0.66 MiB` | **0.12%** |
| **Metadata / Manifest / Other (`META-INF`, Kotlin, etc.)** | 118 files | `0.17 MiB` | `0.05 MiB` | **<0.01%** |

---

## 3. Native Library Breakdown by CPU Architecture (ABI)

Each target ABI contains 15 GeckoView `.so` libraries plus 2 AndroidX support `.so` libraries (`libdatastore_shared_counter.so` and `libandroidx.graphics.path.so`):

| ABI Directory | `.so` Files | Native Size | % of `lib/` | Role |
|---|---:|---:|---:|---|
| **`x86_64`** | 17 | `193.21 MiB` | **38.44%** | Emulator-only (unneeded on consumer phones) |
| **`arm64-v8a`** | 17 | `174.40 MiB` | **34.70%** | Modern 64-bit Android smartphones |
| **`armeabi-v7a`** | 17 | `135.01 MiB` | **26.86%** | Legacy / budget 32-bit ARM smartphones |
| **`x86`** | 2 | `0.01 MiB` | **<0.01%** | Emulator/legacy AndroidX stub |

### Largest GeckoView Native Libraries (`arm64-v8a`)

| Library | Size (`arm64-v8a`) | Notes |
|---|---:|---|
| `libxul.so` | `148.82 MiB` | Gecko core engine (layout, DOM, SpiderMonkey JS, WebGL, WebRTC) |
| `libcrashtools.so` | `5.76 MiB` | GeckoView crash reporter tooling |
| `libgkcodecs.so` | `4.92 MiB` | Media codecs |
| `libGLESv2_angle.so` | `3.69 MiB` | ANGLE OpenGL ES layer |
| `libcrashhelper.so` | `3.40 MiB` | Crash handler IPC |
| `libnss3.so` | `2.77 MiB` | Mozilla NSS TLS/cryptography |
| `libmozavcodec.so` | `2.03 MiB` | FFmpeg/libav media decoder |
| `libmozglue.so` | `1.15 MiB` | Gecko loader / allocator glue |
| Remaining 9 `.so` libs | `1.86 MiB` | `libfreebl3`, `libmozavutil`, `libsoftokn3`, `liblgpllibs`, `libclearkey`, `libEGL_angle`, AndroidX `.so` |

---

## 4. Resources, Fonts, Images & Dependency Findings

- **Fonts & Video:** `0` bundled custom font or video files.
- **Images (`res/`):** `57` PNG files totaling **`818.42 KiB`** (`0.80 MiB`) across the finalized brand assets (`lumee_logo_official.png` `292.5 KB`, `ic_launcher_bg_bitmap.png` `143.4 KB`, `lumee_splash_icon.png` `67.4 KB`, `ic_launcher_fg_bitmap.png` `58.8 KB`, plus `53` density mipmap/monochrome PNGs) and `57` XML files (`43.89 KB` raw). Converting PNG bitmaps to lossless/lossy WebP (`minSdk = 26`) cuts image footprint significantly without quality loss.
- **Translations:** Unfiltered `resources.arsc` (`0.66 MiB`) bundles 80+ non-English translations from AndroidX/Material/GeckoView dependencies even though Lumee Version 1.0 is English-only.
- **Unused Dependencies & Debug Artifacts:**
  - `androidx.navigation:navigation-compose` and `androidx.hilt:hilt-navigation-compose` were declared in `app/build.gradle.kts` despite zero usage in `app/src` (`MainActivity` uses `LumeeRoute` enum switching).
  - Unminified debug build includes `DebugProbesKt.bin`, `Compose UI Tooling`, unshrunk `material-icons-extended` (all ~3,000+ icon vectors in 19 DEX files = `25.11 MiB` compressed), and unshrunk `META-INF/*.version` metadata.

---

## 5. Optimization Plan Executed in Phases 2–11

1. **ABI Splitting:** Split standalone Release APKs strictly to `arm64-v8a` and `armeabi-v7a` (`isUniversalApk = false`), removing `x86_64`/`x86` (`193.22 MiB`) and separating 64-bit vs 32-bit binaries (`-65%` to `-73%` native weight per APK), plus build an **Android App Bundle (`.aab`)** for compressed Play delivery.
2. **R8 & Resource Shrinking + Unused Dependency Removal:** Enable R8 code/resource shrinking on Release builds, keep exact GeckoView/Room/Coroutines ProGuard rules, drop unused `navigation-compose` / `hilt-navigation-compose`, filter resources strictly to English (`localeFilters += "en"`), and exclude debug/license metadata in `packaging`.
3. **Native Packaging:** Keep `jniLibs { useLegacyPackaging = false }` (explicitly configured for `minSdk = 26` compatibility and zero duplicate `/data` `.so` extraction) — verified against both release APK size and on-device storage efficiency.
4. **WebP Asset Conversion:** Convert `drawable-nodpi` brand PNGs and launcher bitmaps to crisp WebP (`lossless`/`q95`) while keeping `branding/lumee_official_logo.jpg` outside `res/`.
---

## 6. Post-Optimization Results (Phases 2–11 Measured Output)

### Release Packages Built & Verified

| Artifact | File Path | Exact Size (Bytes) | Size (MiB / Decimal MB) | Reduction vs `544.44 MiB` Baseline |
|---|---|---:|---:|---:|
| **Baseline Universal Debug APK** | `app/build/outputs/apk/debug/app-debug.apk` | `570,890,631` | `544.44 MiB` (`570.89 MB`) | — |
| **Release `arm64-v8a` APK (Primary)** | `app/build/outputs/apk/release/Lumee-1.0.0-arm64-v8a-release.apk` | `201,578,607` | `192.24 MiB` (`201.58 MB`) | **-64.69%** |
| **Release `armeabi-v7a` APK (32-bit Compat)** | `app/build/outputs/apk/release/Lumee-1.0.0-armeabi-v7a-release.apk` | `160,288,121` | `152.86 MiB` (`160.29 MB`) | **-71.92%** |
| **Release App Bundle (Play Store)** | `app/build/outputs/bundle/release/Lumee-1.0.0-release.aab` | `258,054,986` | `246.10 MiB` (`258.05 MB`) | **-54.80%** (contains both ABIs compressed for split Play delivery) |

### Internal Component Comparison (`Baseline` → `Lumee-1.0.0-arm64-v8a-release.apk`)

| Component | Baseline Debug | Optimized `arm64-v8a` Release | Optimization Applied |
|---|---:|---:|---|
| **Native Libraries (`lib/`)** | `502.63 MiB` (4 ABIs) | **`174.40 MiB`** (`arm64-v8a` only) | ABI splitting (`x86_64` & `x86` removed) + `useLegacyPackaging = false` |
| **DEX Bytecode** | `25.11 MiB` comp (`78.04 MiB` raw, 19 files) | **`2.77 MiB`** comp (`5.63 MiB` raw, **1 file**) | R8 full shrinking/minification + unused dependency removal |
| **`resources.arsc`** | `0.66 MiB` | **`0.02 MiB`** | `localeFilters += "en"` + R8 resource shrinking |
| **Resources (`res/`)** | `0.82 MiB` | **`0.48 MiB`** | Asset resolution tuning + PNG crunching + unused resource shrinking |
| **Assets (`assets/omni.ja`)** | `14.38 MiB` | `14.37 MiB` | GeckoView core web runtime asset (kept intact) |

### Which Package to Install

- **`Lumee-1.0.0-arm64-v8a-release.apk` (`192.24 MiB`):** Install on all modern 64-bit ARM Android smartphones (`Android 8.0+`).
- **`Lumee-1.0.0-armeabi-v7a-release.apk` (`152.86 MiB`):** Install on older/budget 32-bit ARM Android phones (`armeabi-v7a`).
- **`Lumee-1.0.0-release.aab` (`246.10 MiB`):** Upload to Google Play Console for compressed per-device split delivery.

*(Note: Uncompressed page-aligned `jniLibs { useLegacyPackaging = false }` avoids extracting a duplicate `174 MiB` `.so` copy onto `/data` during installation, saving substantial internal storage on 2 GB / 3 GB / 4 GB smartphones while keeping the app archive integrity intact. Both Release APKs were verified signed with `apksigner.bat verify --verbose` using APK Signature Scheme v2.)*

