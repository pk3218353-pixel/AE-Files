# Architecture & Tech Stack Documentation — AeFiles (Ae File Explorer)

AeFiles is a next-generation Android file manager, storage analyzer, app manager, and multi-protocol network transfer station engineered with Jetpack Compose, Material 3, Clean Architecture + MVVM, Kotlin Coroutines & Flow, and Hilt Dependency Injection.

---

## 1. Module Structure

```
AeFiles/
├── app/                        # Main Application shell, Navigation, Deep Links & Intent Filters
├── core-ui/                    # Design System (Frosted Glass, Themes, Tokens, Common Components)
├── core-data/                  # Storage Repository, Database Entities, Shared Domain Models
├── feature-local-files/        # Local Storage File Explorer, Multi-Select, Inotify System Watcher
├── feature-network-client/     # SMB (SMBJ), FTP (Commons-Net), WebDAV (Sardine) Client Engine
├── feature-network-server/     # Apache Mina FTP Server daemon, QR Code LAN sharing
├── feature-media-viewer/       # Universal Built-in Media Player (Coil, Media3/ExoPlayer, System Intent Chooser)
├── feature-archive/            # Zip4j (ZIP + AES-256 password) & Commons-Compress (7z, TAR, GZ, RAR)
├── feature-storage-analyzer/   # Space usage categorization, Segmented bars, Largest files, Junk cleanup
├── feature-app-manager/        # Installed packages, APK backup & export, Package sharing, App launcher
└── tv/                         # Android TV variant with androidx.tv.material3 and D-Pad focus
```

---

## 2. Tech Stack & Dependencies

| Category | Technology / Library | Version | Purpose |
|---|---|---|---|
| **Language & Platform** | Kotlin | `2.0.21` | Modern, expressive type-safe code |
| **UI Framework** | Jetpack Compose + BOM | `2024.10.01` | Declarative UI paradigm |
| **Design System** | Material 3 + WindowSizeClass | `1.3.1` | Translucent glass UI, Dynamic theming |
| **Android TV** | androidx.tv:tv-material | `1.0.0` | D-pad optimized 10-foot experience |
| **Dependency Injection** | Hilt / Dagger | `2.51.1` | Modular compile-time DI |
| **Asynchronous Streams** | Kotlin Coroutines & Flow | `1.9.0` | Non-blocking reactive I/O operations |
| **Local Persistence** | AndroidX Room | `2.6.1` | Persisting network accounts & transfer queue |
| **Network Storage Protocols** | SMBJ | `0.13.0` | SMB2 / SMB3 network browsing and streaming |
| | Apache Commons Net | `3.11.1` | FTP / FTPS client operations |
| | Sardine Android | `0.9` | WebDAV HTTP/HTTPS network protocol |
| **Embedded Server Daemon** | Apache Mina FTPServer | `1.2.0` | Built-in Wi-Fi LAN FTP Server |
| **Image & Media Viewing** | Coil Compose | `2.7.0` | Asynchronous image loading with Pan & Zoom |
| | AndroidX Media3 / ExoPlayer | `1.5.0` | Hardware-accelerated Video & Audio playback |
| **Archive Engines** | Zip4j | `2.11.5` | ZIP compression/decompression with AES-256 encryption |
| | Apache Commons Compress | `1.27.1` | 7z, TAR, TAR.GZ, TAR.BZ2, RAR reading & extraction |
| **App & Package Management**| Android PackageManager | Android 14/15 | Query packages, extract & backup APKs |
| **QR Code Generation** | ZXing Core | `3.5.3` | Displaying Wi-Fi hotspot connection endpoints |

---

## 3. Feature Breakdown

### `:feature-archive`
- **ZIP Operations**: Full reading, streaming extraction, and creation with optional AES-256 key encryption via `net.lingala.zip4j`.
- **7z & TAR Operations**: Reading and extraction of `.7z`, `.tar`, `.tar.gz`, `.tgz`, `.tar.bz2`, and `.tbz2` via `org.apache.commons.compress`.
- **Archive Explorer UI**: Browse nested archive directory hierarchies with breadcrumb navigation without extracting the entire archive to disk.
- **Compression Dialog**: Configurable archive creation with format selection (ZIP, TAR, TAR.GZ), compression levels, and password protection.

### `:feature-storage-analyzer`
- **Visual Breakdown**: Interactive segmented progress bar dividing storage into Images, Videos, Audio, Documents, APKs, Archives, and Other.
- **Category Deep Dive**: Tap any category card to view and manage all files matching that category.
- **Largest Files Identifier**: Quick list of large files (>25 MB) with direct options to open, delete, or inspect.
- **Maintenance Cleaner**: One-tap scan and deletion of empty folders and temporary junk files.

### `:feature-app-manager`
- **Package Indexer**: Enumerates installed user and system applications using `PackageManager` and `QUERY_ALL_PACKAGES`.
- **App Details**: Displays package name, version, APK size, install date, and system/user app badges.
- **APK Export & Backup**: Backs up single or batch APKs to `Documents/AeFiles/APKs` with full progress reporting.
- **Sharing & Launching**: Share APKs via FileProvider, launch apps directly, or open system App Info settings.

---

## 4. UI Design Aesthetic: AeFiles Frosted Glass

- **Layered Glassmorphism**: Cards and floating navigation bars use high-translucency surfaces with tinted borders and glowing drop shadows.
- **Adaptive Layout**: `WindowWidthSizeClass` scales seamlessly between Phone and Tablet multi-pane list + preview layouts.
- **Responsive Animations**: Micro-animations on selection, progress bars, and tab transitions.
