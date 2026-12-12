<p align="center">
  <img src="src/assets/icons/icon.png" width="120" alt="BitKit Logo">
</p>

<h1 align="center">BitKit</h1>

<p align="center">
  <b>Fast, privacy-focused native media downloader &amp; converter for Windows and Android — powered by yt-dlp &amp; FFmpeg</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Windows-Rust%20%2B%20Tauri%20v2-24C8DB?logo=windows&logoColor=white" alt="Windows — Rust + Tauri v2">
  <img src="https://img.shields.io/badge/Android-100%25%20Native%20Compose-3DDC84?logo=android&logoColor=white" alt="Android — Kotlin + Jetpack Compose">
  <img src="https://img.shields.io/badge/License-MIT-green" alt="MIT License">
  <img src="https://img.shields.io/badge/Version-2.0.3-2A9D8F" alt="Version 2.0.3">
</p>

<p align="center">
  <a href="#-features">Features</a> •
  <a href="#-screenshots">Screenshots</a> •
  <a href="#-installation">Installation</a> •
  <a href="#-tech-stack">Tech Stack</a> •
  <a href="#-license">License</a>
</p>

---

## 🎯 What is BitKit?

BitKit is an all-in-one, privacy-focused media toolkit available as a **native Windows desktop app (Rust + Tauri v2)** and a **100% native Android app (Kotlin + Jetpack Compose)**. It brings the full power of [yt-dlp](https://github.com/yt-dlp/yt-dlp) and [FFmpeg](https://github.com/FFmpeg/FFmpeg) behind a clean, modern dark interface — zero ads, zero telemetry, no command line required.

---

## ✨ Features

### 📥 Downloader
- Download video & audio from **1000+ websites** (YouTube, Instagram, TikTok, X/Twitter, Reddit, and more)
- Analyze any link first to pick exact **video quality** (up to 8K), **audio bitrate**, **output format** (MP4, MKV, WebM, MP3, M4A, Opus, FLAC, WAV, OGG), and **destination folder**
- **Trim before download** — download only the exact timestamp range you need
- **Site Cookies support** — download age-restricted, private, or login-required content (`cookies.txt` import on Windows & Android, plus **1-tap in-app login cookie harvesting** for YouTube, Instagram, TikTok & X on Android)
- Automatic **thumbnail & metadata embedding**
- **Desktop extras:** Batch link mode with clipboard auto-detection & popup, full playlist support, live global bandwidth rate limiting via built-in Tokio Rust proxy
- **Android extras:** Direct **Android Share Sheet** integration, optional **aria2c** multi-connection acceleration, bundled **QuickJS** runtime for modern YouTube extraction, and background **Foreground Service** downloads with live progress notifications

### 🔄 Converter & ⚡ Quick Templates
- Convert between all major video & audio formats: **MP4, MKV, WebM, AVI, MOV, MP3, M4A, FLAC, WAV, Opus, AAC, OGG** and more
- **Pro Mode** with full codec control (H.264, H.265/HEVC, VP9, AV1), CRF quality, bitrate, resolution, FPS, and audio sample rate (plus **NVENC / QSV / AMF GPU acceleration** with automatic CPU fallback on Windows)
- **One-click Quick Templates** (30+ stackable presets on Windows, 24 native FFmpeg templates on Android):

| Category | Templates |
|---|---|
| 🎬 **Format & Export** | Smart Convert, Video Mute, Audio Extract, GIF, Animated WebP, WebM |
| 📱 **Social & Platforms** | Discord (10 MB / 25 MB), WhatsApp (16 MB), TikTok / Reels (9:16), X / Twitter, Web FastStart |
| ✂️ **Edit & Speed** | Trim, Timelapse, Slow Motion, Rotate, Reverse, Split |
| 🔊 **Audio** | Volume Boost, Loudness Normalize (EBU R128), Audio Denoise |
| 🎨 **Filters** | Denoise, Sharpen, Stabilize, Auto-Crop, Grayscale, HDR→SDR, Deinterlace |

### ⚙️ General
- Full **download & conversion history** with instant file open & share
- **11 languages** shared across Windows & Android: English, Türkçe, Español, Deutsch, Français, Русский, Italiano, Português, Polski, 日本語, 中文
- **Seamless updates:** Zero-UAC current-user Windows installer with 1-click passive auto-updater; permanent release-signed Android APK with in-app **yt-dlp** & **BitKit APK** updater

---

## 📸 Screenshots

### 🖥️ Windows Desktop

<p align="center">
  <img src="docs/screenshots/downloader.png" width="800" alt="BitKit Windows — Downloader">
  <br><em>Downloader — Analyze links, select quality/format, and download with live progress</em>
</p>

<p align="center">
  <img src="docs/screenshots/converter.png" width="800" alt="BitKit Windows — Converter & Quick Templates">
  <br><em>Converter — 30+ one-click Quick Templates and full Pro Mode codec control</em>
</p>

<p align="center">
  <img src="docs/screenshots/history.png" width="800" alt="BitKit Windows — History">
  <br><em>History — Track all downloads and conversions</em>
</p>

<p align="center">
  <img src="docs/screenshots/settings.png" width="800" alt="BitKit Windows — Settings">
  <br><em>Settings — 11 languages, cookies, output paths, and built-in engine updates</em>
</p>

### 📱 Android Native

<table>
  <tr>
    <td align="center" valign="top" width="25%">
      <img src="docs/screenshots/android-downloader.png" width="210" alt="BitKit Android — Downloader">
      <br><em><b>Downloader</b><br>Analyze, pick quality, format, folder &amp; trim</em>
    </td>
    <td align="center" valign="top" width="25%">
      <img src="docs/screenshots/android-converter.png" width="210" alt="BitKit Android — Converter">
      <br><em><b>Converter</b><br>24 Quick Templates &amp; Pro Mode</em>
    </td>
    <td align="center" valign="top" width="25%">
      <img src="docs/screenshots/android-history.png" width="210" alt="BitKit Android — History">
      <br><em><b>History</b><br>Filter, open &amp; share saved media</em>
    </td>
    <td align="center" valign="top" width="25%">
      <img src="docs/screenshots/android-settings.png" width="210" alt="BitKit Android — Settings">
      <br><em><b>Settings</b><br>1-tap Site Cookies, aria2c &amp; self-updater</em>
    </td>
  </tr>
</table>

---

## 📦 Installation

### Download Latest Release ([v2.0.3](../../releases/latest))

| Platform | Package | Notes |
|---|---|---|
| **Windows (64-bit)** | `BitKit-Setup-2.0.3.exe` | Zero-UAC current-user NSIS installer, all media binaries bundled, 1-click auto-updates |
| **Android (ARM64)** | `BitKit-Android-2.0.3-arm64.apk` | Android 7.0+ (API 24+), 100% native UI, bundled `yt-dlp` + `FFmpeg` + `aria2c` + `QuickJS`, permanent release signature for in-place updates |

---

### Build from Source

#### Windows Desktop
**Prerequisites:** [Rust toolchain](https://rustup.rs/) (`rustc` & `cargo`), [Node.js](https://nodejs.org/) (for Tauri CLI), and WebView2 (pre-installed on Windows 10/11).

```bash
git clone https://github.com/HolyZephyros/BitKit.git
cd BitKit
npm install

# Download required binaries (yt-dlp, Deno & shared FFmpeg)
npm run fetch-bins

npm run dev       # Development mode (hot reload)
npm run build     # Build release binary + NSIS installer
```

#### Android Native
**Prerequisites:** JDK 17 (Temurin), Android SDK (API 35), Gradle 8.11.1.

```bash
# Bundle latest upstream yt-dlp (overrides default AAR build)
curl -fSL https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp \
  -o android/app/src/main/res/raw/ytdlp

cd android
gradle testDebugUnitTest assembleRelease
# Output: android/app/build/outputs/apk/release/app-release.apk
```

---

## 🧰 Tech Stack

| Platform | Layer | Technology |
|---|---|---|
| **Windows Desktop** | Backend & Core | [Rust](https://www.rust-lang.org/) + [Tauri v2](https://v2.tauri.app/) ([Tokio](https://tokio.rs/) async runtime) |
| **Windows Desktop** | Media Engine | [yt-dlp](https://github.com/yt-dlp/yt-dlp) + [FFmpeg](https://github.com/FFmpeg/FFmpeg) (shared GPL) + [Deno](https://deno.com/) |
| **Windows Desktop** | Frontend & Packaging | Vanilla HTML/CSS/JS (WebView2) • NSIS LZMA (current-user) |
| **Android Native** | UI & Architecture | [Kotlin](https://kotlinlang.org/) + [Jetpack Compose](https://developer.android.com/compose) (Material 3, 120Hz native, zero WebView in main UI) |
| **Android Native** | Media Engine | Native ARM64 `yt-dlp` + `FFmpeg` / `FFprobe` + `aria2c` + `QuickJS` via [youtubedl-android](https://github.com/yausername/youtubedl-android) |
| **Shared** | Localization | 11 flat JSON locales (`src/locales/*.json`) synced automatically to both apps |

---

## 📄 License

The source code is licensed under the **MIT License** — see [LICENSE](LICENSE) for details.
