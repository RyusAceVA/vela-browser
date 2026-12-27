<div align="center">

# Vela Browser

### Fast, Private, Material 3 Expressive Browser for Android, Tablets & ChromeOS

**Fluid 120Hz Jetpack Compose M3E** · **Built-in Ad & Tracker Blocker** · **WebExtensions & Userscripts** · **Deep Menu & Gesture Customization** · **Zero Telemetry**

[![License](https://img.shields.io/badge/License-Apache--2.0-4F52D6?style=for-the-badge)](./LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20%7C%20120Hz%20M3E-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/RyusAceVA/vela-browser/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4%20%2B%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](./app)
[![Privacy](https://img.shields.io/badge/Telemetry-Zero-1F7A3E?style=for-the-badge)](#privacy-first-by-design)
[![Download APK](https://img.shields.io/badge/Download-APK%20v1.1.10-B84C19?style=for-the-badge)](https://github.com/RyusAceVA/vela-browser/releases/latest)

<br />

**[Télécharger l'APK (GitHub Releases)](https://github.com/RyusAceVA/vela-browser/releases/latest)** · **[Téléchargement direct APK](./releases/vela-browser-v1.1.10.apk)** · **[Expressive Kit](https://github.com/RyusAceVA/expressive-kit)**

</div>

---

## Screenshots — Pixel 9 Pro (120Hz Material 3 Expressive)

| Greeting & Live Shield | Live Theme & Bar Studio | Interactive Sandbox | Home & Floating Pill |
| :---: | :---: | :---: | :---: |
| <img src="./docs/media/onboarding-hero.png" width="205" alt="Vela Onboarding Hero" /> | <img src="./docs/media/onboarding-studio.png" width="205" alt="Vela Live Studio" /> | <img src="./docs/media/onboarding-sandbox.png" width="205" alt="Vela Interactive Sandbox" /> | <img src="./docs/media/home-m3e.png" width="205" alt="Vela Home M3E" /> |

---

## Why Vela instead of Chrome?

| Feature | **Vela Browser** | Chrome Android |
| :--- | :---: | :---: |
| **Material 3 Expressive (120Hz springs, morphing shapes, Circular Theme Reveal)** | **Yes** | Partial |
| **Built-in Lock-Free Ad, Tracker & Cookie Banner Blocker** | **Yes** | No |
| **WebExtensions (`.zip` / `.crx` / `.xpi`) & Userscripts (`.user.js`)** | **Yes** | No |
| **Fully Customizable Menus (drag-and-drop order, pin to top icon bar, hide)** | **Yes** | No |
| **Sneak Peek (Live Link Preview Sheet without leaving Search/Page)** | **Yes** | Limited |
| **Immersive Image Long-Press Preview + Copy Image to Clipboard** | **Yes** | Basic |
| **Floating Pill or Docked Address Bar (Bottom or Top)** | **Yes** | Limited |
| **Drag-to-Group Colored Tab Groups + Swipe-to-Close** | **Yes** | Basic |
| **Zero Telemetry, Zero Forced VPN / Crypto / AI Bloat** | **100% Guaranteed** | No |
| **Adaptive Tablet / ChromeOS / Android Desktop Mode + Shortcuts** | **Yes** | Yes |

---

## Highlights & Capabilities

### Material 3 Expressive UI (Powered by [`expressive-kit`](https://github.com/RyusAceVA/expressive-kit))
- **5 Display Modes**: `System`, `Light`, `Dark`, `Dusk`, and pure black `OLED` — with **Circular Theme Reveal** transitions.
- **Material You + 6 Curated OKLCH Palettes** (`Cobalt`, `Ocean`, `Forest`, `Terracotta`, `Orchid`, `Slate`).
- **Alive Home Emblem**: smoothly morphing `MaterialShapes` (`Cookie9Sided` → `Clover4Leaf` → `Sunny` → `Flower` → `SoftBurst`) with gentle 120Hz float and tap bounce.
- **True Edge-to-Edge + Progressive Edge Blur**: content dissolves cleanly behind the status bar and floating pill toolbar.

### Deep Customization
- **Drag-and-Drop Menu Editor (`⋮⋮`)**: reorder, hide, or **pin any action** as a top icon button in the `⋮` overflow menu, plus full customization of **Link** and **Image** long-press menus.
- **Address Bar Ergonomics**: choose **Floating Pill** or **Docked**, **Bottom** or **Top**, with **0 ms instant tap** to search, 1-tap `+` new tab (opens search + keyboard immediately), and long-press URL copy.
- **Customizable Gestures**:
  - Swipe URL bar **Left / Right** → switch tabs
  - Swipe URL bar **Up** or **Down** → custom actions (*Tabs Grid*, *New Tab*, *Reload*, *Home*, *Close Tab*)
  - Swipe any tab card **Left / Right** → close tab with *Undo* snackbar
  - **Long-press & drag** one tab onto another → create a **Tab Group** with custom **name & primary color**
- **Customizable Home Bookmarks**: *Icon Only*, *Icon + Title*, *Icon + URL*, or *Full List* in *Small*, *Medium*, or *Large* tiles — with real cached site favicons.

### Real Extensions & Userscripts
- Import local **Manifest V2/V3 WebExtensions** (`.zip`, `.crx`, `.xpi`) and **Greasemonkey/Tampermonkey Userscripts** (`.user.js`), or write scripts inline.
- Local `GM_addStyle`, `GM_getValue`, `GM_setValue`, and `chrome.storage.local` bridge.
- 4 transparent, inspectable open-source extensions pre-packaged (toggleable anytime): *Auto-Refus Cookies*, *YouTube Sans Shorts & Pubs*, *Contrôle Vitesse Vidéo*, and *Mode Sombre Universel*.

### Privacy-First by Design
- **Lock-free O(1) Network Ad & Tracker Blocker** (`shouldInterceptRequest`) + cosmetic CSS filtering + cookie banner hiding + custom EasyList/hosts blocklist import + 1-tap per-site whitelist.
- **Automatic URL Tracking Stripper** (`utm_*`, `fbclid`, `gclid`, `igshid`, `si`…), **HTTPS Upgrade**, third-party cookie blocking, `Sec-GPC: 1` & `DNT: 1`, and ephemeral **Private Tabs**.
- **Pre-warmed Chromium Engine** with Safe Browsing network check disabled for Chrome-class loading speed and zero background phone-home.
- **Zero Telemetry, Zero Analytics SDKs, Zero Forced VPN / Crypto**.

### Adaptive Tablet, ChromeOS & Android Desktop Ready
- Automatically adapts on wide screens (`≥ 600dp`) to a **Desktop Horizontal Tab Strip** (with favicons & group color dots) + full navigation toolbar + centered Home + adaptive multi-column Tab Grid.
- **Hardware Keyboard Shortcuts**: `Ctrl+T` (New Tab), `Ctrl+Shift+N` (Private Tab), `Ctrl+W` (Close Tab), `Ctrl+L` (Address Bar), `Ctrl+R` (Reload), `Ctrl+F` (Find in Page).

### Multilingual (Auto-Detect + Instant Switch)
Automatically matches your system language and supports live switching between **Français**, **English**, **Español**, **Deutsch**, **Italiano**, **Português**, **العربية** (with native RTL), **中文**, and **日本語**.

---

## Install & Build

### Option 1 — Download the APK
Download the R8-optimized Release APK directly from **[GitHub Releases](https://github.com/RyusAceVA/vela-browser/releases/latest)** or [`releases/vela-browser-v1.1.6.apk`](./releases/vela-browser-v1.1.6.apk).

### Option 2 — Build from Source
The repository is 100% self-contained (vendored `expressive-kit` modules included under `vendor/expressive-kit/`):

```bash
git clone https://github.com/RyusAceVA/vela-browser.git
cd vela-browser

# Build optimized Release APK
./gradlew :app:assembleRelease

# Or install directly on a connected Android device
./gradlew :app:installDebug
```

**Requirements**: JDK 21, Android SDK (compileSdk 37, minSdk 26).

---

## License

Licensed under the [Apache License 2.0](./LICENSE). Built with [Expressive Kit](https://github.com/RyusAceVA/expressive-kit).
