<div align="center">

# AE-Files (Ae File Explorer)

**Open-source, privacy-first File Manager, Storage Analyzer, Archive Browser, App Manager & Network Client/Server for Android and Android TV.**

Built with **Kotlin · Jetpack Compose · Material 3 · Hilt · Coroutines/Flow · Room · Media3 · Coil**

[![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20Android%20TV-0A66D8?style=flat-square&logo=android&logoColor=white)](#android-tv-companion)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-059669?style=flat-square)](#building--testing)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-35%20(Android%2015)-0284C7?style=flat-square)](#building--testing)
[![Architecture](https://img.shields.io/badge/Modules-11%20Clean%20Modules-7C3AED?style=flat-square)](#module-architecture)

[Download APKs](#download) · [Screenshots](#screenshots) · [Features](#features) · [Android TV](#android-tv-companion) · [Build & Test](#building--testing)

</div>

---

## Download

Pre-built signed APKs for testing are published on **GitHub Releases** (raw `.apk` binaries are kept out of Git history to keep the repository lightweight):

| Variant | Package ID | Target | Download |
| :--- | :--- | :--- | :--- |
| **Mobile (Phone & Tablet)** | `com.aefiles.es` | Android 8.0+ | [Download Mobile APK (v2.4.0)](https://github.com/pk3218353-pixel/AE-Files/releases/download/v2.4.0/AE-Files-v2.4.0-Mobile-Signed-Release.apk) |
| **Android TV** | `com.aefiles.es.tv` | Android TV 8.0+ | [Download TV APK (v1.0.0)](https://github.com/pk3218353-pixel/AE-Files/releases/download/v2.4.0/AE-Files-v1.0.0-TV-Signed-Release.apk) |

> **Tip:** Both apps support independent side-by-side installation and share the same core storage, streaming, archive, and network engines.

---

## Screenshots

### Mobile (Dark & Light Frosted-Glass Themes)

| Local Storage (Dark) | Local Storage (Light) | Network Shares | Storage Analyzer | App Manager (Split APK) |
| :---: | :---: | :---: | :---: | :---: |
| ![Local Storage Dark](docs/screenshots/mobile_files.png) | ![Local Storage Light](docs/screenshots/mobile_files_light.png) | ![Network Shares](docs/screenshots/mobile_network.png) | ![Storage Analyzer](docs/screenshots/mobile_storage.png) | ![App Manager](docs/screenshots/mobile_apps.png) |

### Android TV (10-Foot D-Pad Interface)

| TV Local Files & Live Preview | TV Network Shares |
| :---: | :---: |
| ![TV Local Files](docs/screenshots/tv_files.png) | ![TV Network Shares](docs/screenshots/tv_network.png) |

---

## Features

- **Local File Explorer (`:feature-local-files`)**
  - Browse internal storage, SD cards, SAF folders, and **rootless USB OTG FAT32/exFAT drives** (`libaums`).
  - **Multi-tab folder browsing**, **persistent bookmarks**, **recoverable Recycle Bin** (`.aefiles_trash/`), deep search, sort, hidden files toggle, and **on-demand SHA-256 / MD5 checksum verifier**.
  - **Rich visual previews**: unified category icons & extension pills, **image thumbnails**, **video frame thumbnails** (`coil-video`), and **embedded APK app icons**.
- **Universal Cut / Copy / Paste (`:core-data`, `:feature-local-files`, `:feature-network-client`)**
  - Copy or cut files and folders from **anywhere to anywhere** — **Local → Network**, **Network → Local**, and **Network → Network** (recursive directory support, per-task server routing, and safe Cut cleanup only after transfer succeeds).
- **Direct Network Streaming (`RemoteStreamServer`)**
  - Stream videos, audio, images, and text/code files directly from **SMB, SFTP, FTP, and WebDAV** without downloading to local storage.
  - Loopback-only (`127.0.0.1`) HTTP proxy with **random 32-hex session tokens** and **HTTP `Range` (`206 Partial Content`) byte-seeking** for smooth Media3/ExoPlayer playback.
- **Network Client (`:feature-network-client`)**
  - **SMB2/SMB3** (`smbj 0.14.0`), **FTP/FTPS** (`Commons Net`), **WebDAV** (`Sardine`, HTTP & HTTPS), and **SFTP / SSH** (`sshj` with **TOFU host key pinning**).
  - **Multi-port LAN discovery** (shows all open services per IP), explicit error & retry cards, **remote image thumbnails** (50 MB LRU disk cache), **List / Grid toggle**, horizontally scrollable breadcrumbs, and a preview/properties dialog.
- **Built-in FTP Server (`:feature-network-server`)**
  - Embedded Apache MINA FTP foreground service with QR code sharing, live session/activity monitoring, and safe defaults (`anonymousAccess = false`, `allowWrite = false`).
- **Archive Browser & Compressor (`:feature-archive`)**
  - Browse, extract, and create **ZIP** (with optional AES-256 encryption via `Zip4j`) and **TAR / TAR.GZ / TAR.BZ2 / 7z** (`Commons Compress`), protected by canonical-path **Zip Slip** validation.
- **Media & Text Viewer/Editor (`:feature-media-viewer`)**
  - Zoom/pan image viewer (Coil), Media3 video/audio players with **full TV remote & D-pad controls** (OK/Up/Down overlay, Left/Right ±10s seek, media keys, Back handling), and a **built-in text/code viewer & editor** (line-number gutter, word wrap, 2 MB bounded read guard, atomic saves).
- **Storage Analyzer (`:feature-storage-analyzer`)**
  - **Interactive Canvas storage treemap**, category breakdown, **3-stage duplicate file finder** (size → 64 KB head/tail hash → full SHA-256), largest files list, and empty-folder cleanup.
- **App Manager (`:feature-app-manager`)**
  - User/system app browser, launch/info/uninstall, single & multi-select **batch APK backup** with live progress dialog & MediaScanner refresh, and **Split APK detection** (`SPLIT` badge, combined size, warning dialog, and uncompressed `.apks` bundle export/share).
- **Frosted-Glass Design System (`:core-ui`)**
  - Cool-mist **Light**, slate-navy **Dark**, and **AMOLED** themes with specular glass borders, segmented `[Grid | List | Compact]` controls, dynamic status/navigation bar icon contrast, and **adaptive dual-pane tablet layout**.
- **Security & App Lock (`:core-data`, `:app`)**
  - **Android Keystore AES-256/GCM** encryption for saved network passwords, **salted PBKDF2-HMAC-SHA256** (120k iterations) App Lock PIN with optional **BiometricPrompt** (API 28+), and Shizuku / Root status detection.

---

## Android TV Companion

The `:tv` app (`com.aefiles.es.tv`) brings the full AE-Files experience to Android TV with a clean **10-foot D-pad interface**:
- **4 D-pad tabs**: **Local Files**, **Network** (SMB / FTP / WebDAV / SFTP + direct streaming), **Storage** (Analyzer), and **Apps** (Manager).
- **Two-column Local Files browser** with live image/video/APK thumbnail previews, clear `3dp` focus rings, `Open`, `Copy`, `Cut`, `Rename`, `Info`, `Delete`, `New Folder`, and the universal **Paste Here** bar.
- **Remote-friendly Media Player**: pressing **OK / Up / Down** brings back the Back button and controls, **Left / Right** seeks **-10s / +10s**, and dedicated Play/Pause/Rewind/Fast-Forward/Back keys work seamlessly.
- **All Files Access prompt banner** on Android 11+ TV for quick permission setup.

---

## Module Architecture

```
AE-Files/
├── app/                      # Mobile app shell, navigation, permissions, app lock, settings
├── tv/                       # Android TV app (D-pad local browser, network, storage, apps)
├── core-data/                # Models, prefs, hashing, bookmarks, trash, app lock, universal clipboard
├── core-ui/                  # Design system, themes, glass cards, FileVisualTokens, dual-pane layout
├── feature-local-files/      # Explorer UI, tabs, USB OTG (libaums), APK icon loader, bookmarks & trash
├── feature-network-client/   # SMB, FTP, WebDAV, SFTP (TOFU), stream proxy, thumb cache, transfer queue
├── feature-network-server/   # Embedded Apache MINA FTP server service + QR sharing
├── feature-media-viewer/     # Coil image, Media3 video/audio (D-pad + touch), text/code viewer/editor
├── feature-archive/          # Zip4j & Commons Compress explorer/extractor/compressor
├── feature-storage-analyzer/ # Treemap, 3-stage duplicate finder, categories, cleanup
└── feature-app-manager/      # Installed apps list, batch backup, split APK (.apks) export/share
```

See [ARCHITECTURE.md](ARCHITECTURE.md) for additional architecture notes.

---

## Security & Privacy Highlights

- **Encrypted saved credentials** — Network server passwords are encrypted with Android Keystore (`AES/GCM/NoPadding`, `enc:v1:` format) and excluded from Android Auto Backup / device transfers. Universal clipboard remote entries stay in memory only.
- **Loopback streaming token protection** — `RemoteStreamServer` binds strictly to `127.0.0.1` and requires a random 32-hex session token for every request.
- **Salted PBKDF2 App Lock** — Lock PIN hashes (`120,000` iterations, random salt) are excluded from backups (`aefiles_app_lock.xml`) and verified in constant time.
- **SFTP TOFU Host Key Pinning** — Rejects changed SSH host keys to guard against MITM attacks.
- **Zip Slip & Path Validation** — Canonical-path checks block archive traversal; rename/mkdir reject `.`, `..`, `/`, `\`, and null bytes.
- **Externalized release signing** — Release builds load keystore settings from an untracked `keystore.properties` file or environment variables rather than hardcoded credentials.
- **Safe FTP server defaults** — Anonymous access and write access default to `false`.

---

## Building & Testing

### Prerequisites
- **Android Studio** (or JDK 17+)
- **Android SDK 35** (`compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`)

### Release Signing Setup
Copy `keystore.properties.example` to `keystore.properties` (gitignored) and fill in your signing details, or provide environment variables:
- `AEFILES_KEYSTORE_PATH`
- `AEFILES_KEYSTORE_PASSWORD`
- `AEFILES_KEY_ALIAS`
- `AEFILES_KEY_PASSWORD`

### Commands
```bash
# Run JVM unit tests across all tested modules
./gradlew :core-data:testDebugUnitTest \
          :core-ui:testDebugUnitTest \
          :feature-archive:testDebugUnitTest \
          :feature-storage-analyzer:testDebugUnitTest \
          :feature-network-client:testDebugUnitTest \
          :feature-network-server:testDebugUnitTest \
          :feature-app-manager:testDebugUnitTest \
          :feature-media-viewer:testDebugUnitTest \
          :feature-local-files:testDebugUnitTest

# Build debug APKs
./gradlew :app:assembleDebug :tv:assembleDebug

# Build signed release APKs (with keystore.properties or env vars set)
./gradlew :app:assembleRelease :tv:assembleRelease
```

---

## Open-Source Roadmap Status

- [x] **#1** Real 3-stage Duplicate File Finder + on-demand SHA-256/MD5 Checksum Verifier
- [x] **#2** Persistent Bookmarks + recoverable Recycle Bin (Trash)
- [x] **#3** Biometric / salted PBKDF2 PIN App Lock
- [x] **#4** Built-in Text / Code / Config Viewer & Editor
- [x] **#5** Rootless USB OTG Support (`magnusja/libaums`, Apache-2.0)
- [x] **#6** SFTP / SSH Client (`hierynomus/sshj`, Apache-2.0) with TOFU host key pinning
- [x] **#7** Adaptive Dual-Pane Layout & Multi-Tab Folder Browser
- [x] **#8** Interactive Canvas Storage Treemap Visualization
- [x] **#9** Android TV Full Parity (Local Files, Network + Streaming, Storage Analyzer, Apps, D-pad & Remote Controls)
- [x] **#10** Optional Shizuku / Root Detection & Safe Read-Only Helper
- [x] **UI Polish** Stitch-inspired frosted-glass redesign (Light/Dark/AMOLED), shared category icons/badges, video & APK thumbnails
- [x] **App Manager Upgrades** Batch backup multi-select + progress UI, MediaScanner refresh, Split APK detection (`SPLIT` badge), warning dialogs, and `.apks` bundle export/share
- [x] **Network Streaming & Universal Clipboard** Loopback HTTP `Range` streaming proxy across SMB/SFTP/FTP/WebDAV, remote image thumbnails (LRU cache), List/Grid toggle, `smbj 0.14.0` guest-auth fix, and universal Cut/Copy/Paste (Local ↔ Network ↔ Network)

### Remaining Follow-Ups
- [ ] Optional full **Shizuku binder IPC** integration (for non-root `Android/data` and `Android/obb` writes).
- [ ] Release R8/ProGuard keep rules verification for SMBJ / Sardine / MINA / Zip4j / SSHJ.

---

## Contributing

Issues, bug reports, and pull requests are welcome.
