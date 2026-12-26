# AE-Files (Ae File Explorer)

An open-source, modular Android file manager, storage analyzer, archive browser, app manager, and LAN network transfer client/server built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Coroutines & Flow**, and **Room**.

---

## Features

- **Local File Explorer (`:feature-local-files`)** — Browse internal storage, SD cards, and SAF directories; multi-select copy, move, rename, delete (with real error reporting), create folders, search, sort, and view properties.
- **Network Client (`:feature-network-client`)** — Browse and transfer files over **SMB2/SMB3** (`SMBJ`), **FTP/FTPS** (`Commons Net`), and **WebDAV** (`Sardine`) with a transfer queue and LAN discovery. Saved passwords are encrypted at rest with **Android Keystore AES-256/GCM**.
- **Built-in FTP Server (`:feature-network-server`)** — Embedded Apache MINA FTP foreground service with QR code sharing, live session/activity monitoring, and safe defaults (`anonymousAccess = false`, `allowWrite = false`, password required for non-anonymous mode).
- **Archive Browser & Compressor (`:feature-archive`)** — Browse, extract, and create **ZIP** (including AES-256 encryption via `Zip4j`) and **TAR / TAR.GZ / TAR.BZ2 / 7z** (`Commons Compress`), protected by canonical-path **Zip Slip** validation.
- **Media Viewer (`:feature-media-viewer`)** — Built-in image viewer (zoom/pan via Coil), video & audio players (Media3 / ExoPlayer), and external `FileProvider` opener.
- **Storage Analyzer (`:feature-storage-analyzer`)** — Category storage breakdown, largest files list, and empty-folder cleanup.
- **App Manager (`:feature-app-manager`)** — List installed user/system apps, inspect metadata, launch, uninstall, share, and single/batch export APKs.
- **Android TV Companion (`:tv`)** — D-pad-friendly 10-foot local file explorer built with Compose for TV.
- **Theming & Settings (`:core-ui`, `:app`)** — Frosted glass Material 3 theme, light/dark modes, customizable accent colors, hidden file toggle, and cache cleaner.

---

## Module Architecture

```
AE-Files/
├── app/                      # Mobile app shell, navigation, permissions, settings
├── tv/                       # Android TV app variant
├── core-data/                # Shared domain models, preferences, local file repository
├── core-ui/                  # Design system, themes, glass components, adaptive layout
├── feature-local-files/      # Local explorer UI, use cases, dialogs, preview pane
├── feature-network-client/   # SMB, FTP, WebDAV client, Room DB, Keystore cipher, transfers
├── feature-network-server/   # Embedded Apache MINA FTP server service + QR sharing
├── feature-media-viewer/     # Coil image viewer & Media3 video/audio players
├── feature-archive/          # Zip4j & Commons Compress explorer/extractor/compressor
├── feature-storage-analyzer/ # Storage breakdown, largest files, empty-folder cleaner
└── feature-app-manager/      # Installed apps list, APK backup/export, sharing
```

See [ARCHITECTURE.md](ARCHITECTURE.md) for additional architecture notes.

---

## Security & Privacy Highlights

- **Encrypted saved credentials** — Network server passwords are encrypted with Android Keystore (`AES/GCM/NoPadding`, `enc:v1:` format) and excluded from Android Auto Backup / device transfers (`backup_rules.xml`, `data_extraction_rules.xml`).
- **Zip Slip protection** — Canonical-path boundary validation blocks `../` and backslash traversal during ZIP, 7z, and TAR extraction.
- **Safe path validation** — Rename and folder creation reject blank names, `.`, `..`, `/`, `\`, and null characters.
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

Debug builds and unit tests work without a release keystore.

### Commands
```bash
# Run JVM unit tests across all tested modules (30 tests)
./gradlew :core-data:testDebugUnitTest \
          :feature-archive:testDebugUnitTest \
          :feature-storage-analyzer:testDebugUnitTest \
          :feature-network-client:testDebugUnitTest \
          :feature-network-server:testDebugUnitTest \
          :feature-app-manager:testDebugUnitTest

# Build debug APKs
./gradlew :app:assembleDebug
./gradlew :tv:assembleDebug
```

---

## Open-Source Roadmap

We prioritize **open-source, privacy-respecting features** first and list proprietary/closed-service integrations last.

### Planned Open-Source Features (Priority Order)
1. **Real Duplicate File Finder & On-Demand SHA-256/MD5 Checksum Verifier** *(size → partial hash → full SHA-256 pipeline)*
2. **Favorites / Bookmarks & Recycle Bin (Trash)** *(soft delete, restore, empty trash)*
3. **Biometric / PIN App & Folder Lock** *(AndroidX Biometric)*
4. **Built-in Text / Code / Config Viewer & Editor**
5. **USB OTG Support** *(rootless FAT32/exFAT via Apache-2.0 `libaums`)*
6. **SFTP Client (SSH)** *(completing SMB + FTP + WebDAV + SFTP)*
7. **Dual-Pane Commander & Multi-Tab Browsing** *(leveraging `WindowWidthSizeClass`)*
8. **Interactive Storage Treemap / Sunburst Drill-Down**
9. **Root / Shizuku Access** *(optional power-user access to `Android/data` and `Android/obb`)*
10. **Android TV Feature Parity** *(network client & built-in media viewer on `:tv`)*

### Proprietary / Closed-Service Integrations (Deferred / Last)
- Google Drive, Microsoft OneDrive, Dropbox, and other closed-ecosystem cloud connectors (currently placeholder `Cloud` tab).

---

## Contributing & Status

This project is actively evolving. Issues, bug reports, and pull requests are welcome.
