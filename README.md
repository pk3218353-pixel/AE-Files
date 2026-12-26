# AE-Files (Ae File Explorer)

An open-source, modular Android file manager, storage analyzer, archive browser, app manager, and LAN/SSH network transfer client/server built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Coroutines & Flow**, and **Room**.

---

## Implemented Features

- **Local File Explorer (`:feature-local-files`)** — Browse internal storage, SD cards, SAF directories, and **rootless USB OTG FAT32/exFAT drives** (`libaums`); **multi-tab folder browsing**; multi-select copy/move/rename/delete (with real error reporting); **persistent bookmarks**; **recoverable Recycle Bin** (`.aefiles_trash/`); search, sort, and **on-demand SHA-256 / MD5 checksum verifier**.
- **Adaptive Dual-Pane Layout (`:core-ui`, `:app`)** — On wide/tablet screens (`WindowWidthSizeClass.Expanded`), renders Local Files and Network Client side-by-side.
- **Network Client (`:feature-network-client`)** — Browse and transfer files over **SMB2/SMB3** (`SMBJ`), **FTP/FTPS** (`Commons Net`), **WebDAV** (`Sardine`), and **SFTP / SSH** (`sshj` with **TOFU host key pinning**), plus LAN discovery and a transfer queue. Saved passwords are encrypted at rest with **Android Keystore AES-256/GCM**.
- **Built-in FTP Server (`:feature-network-server`)** — Embedded Apache MINA FTP foreground service with QR code sharing, live session/activity monitoring, and safe defaults (`anonymousAccess = false`, `allowWrite = false`).
- **Archive Browser & Compressor (`:feature-archive`)** — Browse, extract, and create **ZIP** (including AES-256 encryption via `Zip4j`) and **TAR / TAR.GZ / TAR.BZ2 / 7z** (`Commons Compress`), protected by canonical-path **Zip Slip** validation.
- **Media & Text Viewer/Editor (`:feature-media-viewer`)** — Coil image viewer (zoom/pan), Media3 video/audio players, **built-in text / code / config viewer & editor** (line-number gutter, word wrap, 2 MB preview safety guard, atomic saves), and external `FileProvider` opener.
- **Storage Analyzer (`:feature-storage-analyzer`)** — **Interactive Canvas storage treemap**, category breakdown, **3-stage duplicate file finder** (size → 64 KB head/tail hash → full SHA-256), largest files list, and empty-folder cleanup.
- **App Manager (`:feature-app-manager`)** — List installed user/system apps, inspect metadata, launch, uninstall, share, and single/batch export APKs.
- **Security & App Lock (`:core-data`, `:app`)** — Salted **PBKDF2-HMAC-SHA256** (120k iterations) PIN lock with optional **BiometricPrompt** unlock on API 28+, plus Shizuku / Root status detection for Android 13+ restricted paths.
- **App Shell & Settings (`:app`, `:core-ui`)** — **3-tab layout** (`Files`, `Network`, `Settings`), **Stitch-inspired frosted-glass design system** (specular glass borders, cool-mist light `#F2F5FA` & slate-navy dark `#080D16` / AMOLED themes, royal azure accent, dynamic status/navigation bar icon contrast via `WindowInsetsControllerCompat`), segmented `[Grid | List | Compact]` controls, grouped File Inspector card, hidden file toggle, and cache cleaner.
- **Android TV Companion (`:tv`)** — D-pad-friendly 10-foot experience with Local Files, **Network Client (SMB/FTP/WebDAV/SFTP)**, and **built-in Media & Text Viewer**.

---

## Module Architecture

```
AE-Files/
├── app/                      # Mobile app shell, navigation, permissions, app lock, settings
├── tv/                       # Android TV app variant (files, network, media/text viewer)
├── core-data/                # Models, prefs, hashing, bookmarks, trash, app lock, privileged helper
├── core-ui/                  # Design system, themes, glass components, adaptive dual-pane layout
├── feature-local-files/      # Explorer UI, multi-tab strip, USB OTG (libaums), bookmarks & trash UI
├── feature-network-client/   # SMB, FTP, WebDAV, SFTP (sshj TOFU), Room DB, Keystore cipher
├── feature-network-server/   # Embedded Apache MINA FTP server service + QR sharing
├── feature-media-viewer/     # Coil image, Media3 video/audio, and text/code viewer/editor
├── feature-archive/          # Zip4j & Commons Compress explorer/extractor/compressor
├── feature-storage-analyzer/ # Treemap, 3-stage duplicate finder, categories, cleanup
└── feature-app-manager/      # Installed apps list, APK backup/export, sharing
```

See [ARCHITECTURE.md](ARCHITECTURE.md) for additional architecture notes.

---

## Security & Privacy Highlights

- **Encrypted saved credentials** — Network server passwords are encrypted with Android Keystore (`AES/GCM/NoPadding`, `enc:v1:` format) and excluded from Android Auto Backup / device transfers.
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

### Release Signing Setup (Optional)
Copy `keystore.properties.example` to `keystore.properties` (gitignored) and fill in your signing credentials, or provide environment variables:
- `AEFILES_KEYSTORE_PATH`
- `AEFILES_KEYSTORE_PASSWORD`
- `AEFILES_KEY_ALIAS`
- `AEFILES_KEY_PASSWORD`

### Commands
```bash
# Run JVM unit tests across all 8 tested modules (58 tests)
./gradlew :core-data:testDebugUnitTest \
          :feature-archive:testDebugUnitTest \
          :feature-storage-analyzer:testDebugUnitTest \
          :feature-network-client:testDebugUnitTest \
          :feature-network-server:testDebugUnitTest \
          :feature-app-manager:testDebugUnitTest \
          :feature-media-viewer:testDebugUnitTest \
          :feature-local-files:testDebugUnitTest

# Build debug APKs
./gradlew :app:assembleDebug
./gradlew :tv:assembleDebug
```

---

## Open-Source Roadmap Status

### Completed (Open-Source, Tiers 1–3)
- [x] **#1** Real 3-stage Duplicate File Finder + on-demand SHA-256/MD5 Checksum Verifier
- [x] **#2** Persistent Bookmarks + recoverable Recycle Bin (Trash)
- [x] **#3** Biometric / salted PBKDF2 PIN App Lock
- [x] **#4** Built-in Text / Code / Config Viewer & Editor
- [x] **#5** Rootless USB OTG Support (`magnusja/libaums`, Apache-2.0)
- [x] **#6** SFTP / SSH Client (`hierynomus/sshj`, Apache-2.0) with TOFU host key pinning
- [x] **#7** Adaptive Dual-Pane Layout & Multi-Tab Folder Browser
- [x] **#8** Interactive Canvas Storage Treemap Visualization
- [x] **#9** Android TV Parity (Local Files + Network Client + Media & Text Viewer)
- [x] **#10** Optional Shizuku / Root Detection & Safe Read-Only Helper
- [x] **UI Polish** Stitch-inspired frosted-glass redesign (Light/Dark/AMOLED), segmented view switcher, grouped File Inspector, and light-mode status/nav bar icon contrast fix

### Remaining Open-Source Follow-Ups
- [ ] Optional full **Shizuku binder IPC** integration (for non-root `Android/data` and `Android/obb` writes if desired).
- [ ] Release R8/ProGuard keep rules verification for SMBJ / Sardine / MINA / Zip4j / SSHJ.

---

## Contributing

Issues, bug reports, and pull requests are welcome.
