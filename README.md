# Lumee – Native Android Web Browser (v1.0)

**Tagline:** *Your web, your way.*  
**Package:** `com.lumee.browser`

Lumee is a production-quality native Android browser built in Kotlin with Jetpack Compose, Material 3, Hilt DI, Mozilla GeckoView, Room (`v4` with migrations), and Preferences DataStore.

---

## Key Features

- **Mozilla GeckoView Engine (`162.0.20261218144139`)**: Full modern web rendering, JavaScript, CSS, HTML5 audio/video, full-screen playback, WebRTC, PDF viewing where supported, file uploads, and site permissions. No Android WebView fallback.
- **Smart Search / Typing Mode & Intelligent Suggestions**:
  - Focusing or typing in the unified address bar hides home screen widgets/shortcuts and displays a responsive Search Suggestions screen above the soft keyboard (`imePadding()`).
  - Debounced, cancellable remote autocomplete for **Google**, **Yahoo**, **Bing**, and **DuckDuckGo**, combined with local bookmarks, browsing history, and recent searches (`RecentSearchEntity`), with substring match highlighting and keyboard arrow navigation.
- **AI Assistant Launcher**:
  - Dedicated launcher button positioned outside and to the left of the address bar (`[ AI Assistant ] [ Address Bar ] [ Three-Dot Menu ]`).
  - Supports **ChatGPT** (default), **Microsoft Copilot**, **Claude**, and **Perplexity**, with configurable New Tab / Current Tab launch and optional verified Android App Link launch (`FLAG_ACTIVITY_REQUIRE_NON_BROWSER`).
- **Uncluttered Home Screen & Three-Dot Menu**:
  - **Home Screen:** Unified top address/search bar, top-right Three-Dot Menu button, compact Lumee logo & welcome area, search input with subtle provider badge, and **Quick Shortcuts** grid with **Add Shortcut** tile.
  - **Three-Dot Menu (`LumeeMenuSheet`):**
    - **Section A — Quick Actions (3-column grid):** New Tab, Bookmarks, History, Downloads, Settings, New Private Tab.
    - **Section B — Search:** Default Search Engine status and quick switcher (**Google**, **Yahoo**, **Bing**, **DuckDuckGo**).
    - **Section C — Browsing Activity:** Dedicated **Frequently Visited** and **Recently Visited** pages.
- **Quick Shortcuts Full CRUD & Reordering:**
  - Add, Edit, Delete (with confirmation dialog), Long-Press Management Sheet, Drag-and-Drop Reorder mode, URL validation/normalization, duplicate prevention, website favicon loading with crisp fallback initials, and Room persistence (seeded once on first launch; deleted defaults never return).
- **Compact Chrome, Centered URL & Synchronized Auto-Hide:** Slim `35dp` AI Assistant badge, compact `44dp` address bar with centered website domain/URL and accessible left/right security and reload controls, plus unified 4-action bottom navigation (`BrowserBottomBar`) shown on both Home Screen and webpages. Top and bottom bars smoothly auto-hide together on downward webpage scroll (observed via GeckoView `CompositorScrollDelegate` + `ScrollDelegate`, never hiding on Home) and can each be toggled under **Settings > Appearance** (`Compact Toolbar`, `Auto-Hide Top Toolbar`, `Auto-Hide Bottom Navigation`, `Pull-to-Refresh`).
- **Pull-to-Refresh:** Deliberate top-edge pull gesture gated by GeckoView `PanZoomController.onTouchEventForDetailResult` (`!INPUT_RESULT_HANDLED_CONTENT` and `!SCROLLABLE_FLAG_TOP`) and compositor `scrollY <= 4px`, triggering native `GeckoSession.reload()` with a circular progress indicator that stops automatically on load completion or error.
- **Modern Settings Screen:** Searchable Settings organized into **General**, **Appearance** (Light, Dark, Follow System, Toolbar Position, Auto-Hide Browser Toolbar, Accent Color), **Privacy and Security** (Tracking Protection, Private Browsing, Clear Browsing Data, Clear Cache, Cookie Management, Website Permissions), **Browsing**, and **About Lumee**.
- **Four Complete Material 3 Themes:** Choose from **Light** (clean white & soft blue), **Dark** (deep slate & luminous blue), **Dark Grey** (`#25282E` background, `#343940` surface, `#40464F` secondary surface, `#FFFFFF` primary text, `#AEB9C8` accent), and **Orange** (`#FFF7EF` / `#F28C28` warm amber), plus optional Follow System mode in **Settings > Appearance** with synchronized status and navigation bars.
- **Camera-Based Visual Search & Slim Toolbar:** `31dp` AI Assistant badge, `42dp` compact address bar with centered website URL and integrated **Camera** Visual Search action on Home & search-entry states. Opens a **Visual Search** sheet (`Take Photo` via runtime-permissioned `TakePicture` temp cache URI or `Choose from Gallery` via permissionless Android Photo Picker), displays a preview + provider disclosure before opening **Bing Visual Search** (default) or **Google Lens** with GeckoView `onFilePrompt` upload assistance and automatic temporary file cleanup.
- **Bing-First Search Engine Order:** Onboarding and Settings present **Bing**, **Google**, **Yahoo**, and **DuckDuckGo** in exact order, defaulting new installs to **Bing** while preserving explicit saved user preferences across updates.
- **Advanced Download Dashboard & Live Speed Meter:** Modern dashboard with Total / Active / Completed / Storage summary metrics, Download search, **Downloading** & **Completed** tabs (plus Failed/Cancelled filters), live smoothed download speed (`B/s`, `KB/s`, `MB/s`), remaining ETA (`MM:SS`), HTTP Range `Pause`/`Resume` (shown only when supported), `Retry`, `Cancel`, `Open`, `Share`, record removal, storage file deletion with confirmation, and Android download notifications.
- **Recent Searches Deletion & Modern Suggestions UI:** Individual `[ X ]` delete, swipe-to-dismiss, `Clear All` confirmation dialog, and reactive Room deletion without affecting bookmarks or normal browsing history; distinct icons for Recent Searches (Clock), Bookmarks (Bookmark), History/Website suggestions (Globe), and Remote suggestions (Search).
- **Advanced Multi-Tab Manager & Private Session Isolation:**
  - Bidirectional **Swipe Left / Swipe Right to Close** tab cards (`SwipeToDismissBox`) with confirmation-free quick dismissal and an **Undo Snackbar** that restores closed Normal tabs at their exact index along with their GeckoView `SessionState`.
  - Two-column **Modern Tab Cards** displaying website title, favicon, live webpage preview bitmap (or domain-tinted favicon fallback — never the Lumee logo for external sites), domain name, active tab indicator, Close button, and 3-dot context menu (**Switch to this tab**, **Reload**, **Duplicate tab**, **Open in Normal mode** for private tabs, **Close tab**).
  - Segmented **`[ Normal (N) ] [ Private (M) ]`** mode switcher preserving separate Normal and Private collections, mode-scoped Clear All confirmation dialogs, and transient in-memory-only private downloads.
- **Bookmarks, History & Downloads:** Full Room & DataStore persistence with MediaStore/FileProvider downloads and HTTP Range pause/resume.

---

## Build & Test Commands

```bash
# Run JVM unit tests (42 tests across 10 suites)
./gradlew testDebugUnitTest

# Build ABI-split R8-minified Release APKs:
# - app/build/outputs/apk/release/Lumee-1.0.0-arm64-v8a-release.apk (modern 64-bit phones)
# - app/build/outputs/apk/release/Lumee-1.0.0-armeabi-v7a-release.apk (32-bit phones)
./gradlew assembleRelease

# Build compressed Release Android App Bundle (.aab) for Play distribution:
# - app/build/outputs/bundle/release/Lumee-1.0.0-release.aab
./gradlew bundleRelease

# Build Debug APKs
./gradlew assembleDebug

# Run Android Instrumentation & Compose UI tests (requires device or emulator)
./gradlew connectedDebugAndroidTest
```
