# Joma Architecture Map

> **Audit date:** 25 December 2026  
> **Reviewed source branch:** `audit-fixes` (application source at `c5088783`)  
> **Upstream common ancestor:** `Mahmud0808/TeleDrive` at `10a6ab7b`  
> **Purpose:** Current source map. For known gaps and remediation priority, see [`AUDIT-2026-12-25.md`](./AUDIT-2026-12-25.md).

---

## 1. High-Level Module & Dependency Graph

```mermaid
flowchart TD
    Android[":android (Android App, TdLibTelegramClient, WorkManager, Media3, Keystore, Biometric)"]
    Desktop[":desktop (JVM Desktop, Tray, Watcher, DPAPI/LocalKey, vlcj, MediaStreamServer)"]
    UI[":ui (Compose Multiplatform Screens, 15 ViewModels, Navigation, Material 3, Resources)"]
    Shared[":shared (Domain, Room KMP v30, Repos, Storage/Transfer/Sync/Crypto, DesktopTelegramClient)"]

    Android --> UI
    Android --> Shared
    Desktop --> UI
    Desktop --> Shared
    UI --> Shared
```

Architectural rule: `presentation -> domain <- data`, with `core` shared across layers. **No TDLib/TDLight types cross `core/telegram/TelegramClient`.**

### Dependency Injection (Koin 4.2.2)

- **`:shared`** exposes `sharedFilesModule`, `debugLogModule`, `transferEngineModule` (`shared/src/jvmCommonMain/.../core/transfer/TransferEngineModule.kt`), `daosModule`, `repositoryModule`, `useCaseModule`.
- **`:ui`** exposes `sharedUiModule` (`ui/src/jvmCommonMain/.../presentation/di/SharedUiModule.kt`): `PreviewContentResolver`, `FileClipboard`, `UserNotices`, and 15 ViewModels.
- **`:android`** combines 24 modules in `appModules` (`android/src/main/java/.../di/AppModules.kt`), including `AndroidPlatformCapabilities`, `AndroidStandardFolderPaths`, `AndroidPowerSaveMonitor`, `TdLibTelegramClient`, `KeystoreManager`, and WorkManager factory integration.
- **`:desktop`** wires `desktopModule` (`desktop/src/main/kotlin/.../desktop/di/DesktopModules.kt`), binding `DesktopStoragePaths`, `DpapiCredentialCipher`/`LocalKeyCredentialCipher`, `DesktopTelegramClient`, `BundledSQLiteDriver` Room DB, `MediaStreamServer`, `DesktopFolderWatcher`, `DesktopAutoStart`, `DesktopBackgroundPolicy`, and desktop schedulers.

---

## 2. Presentation & Navigation (`:ui`)

- **Entry point:** `TeleDriveApp` (`ui/src/jvmCommonMain/.../presentation/TeleDriveApp.kt`) manages lifecycle (`ON_START`/`ON_STOP`), theme (`MaterialExpressiveTheme` + `materialKolor` + Liquid Glass shaders), locale/RTL, `LockScreen` gating, `MainScaffold`, and global dialogs (`SessionBrokenDialog`, `DamagedUploadsDialog`, `UpdateDialog`).
- **Navigation:** Type-safe Compose Navigation (`Route.kt`, `AppNavHost.kt`) with adaptive rail vs floating bottom bar (`MainScaffold.kt`).
- **Routes:** `Onboarding`, `Home`, `Files`, `Gallery`, `GalleryAlbum`, `Preview` (delegated to `LocalPlatformScreens.current.Preview`), `Transfers`, `Search`, `Trash`, `Channels`, `NoteEditor`, `Collection`, `Settings`, `SettingsSection` (10 sections), `Exclusions`, `Proxy`.
- **Localization:** English plus the existing translated locales, including the newly added Bangla (`bn`) resources across Android, Desktop and shared UI. RTL is enabled for `ar`, `fa`, and `he`.

---

## 3. Local Database (`TeleDriveDatabase` v32)

- **Class:** `shared/src/commonMain/.../data/local/database/TeleDriveDatabase.kt` (`joma.db`, `exportSchema = true`, 19 entities, database version 32). Migrations `30→31` and `31→32` are present, but only schema snapshots `1.json`–`30.json` are currently tracked; `31.json` and `32.json` still need to be exported and committed.
- **Migrations:** `MIGRATION_1_2` through `MIGRATION_29_30` in `Migrations.kt`, wired on both Android and Desktop without destructive fallback.
- **Driver:** Platform default on Android; `BundledSQLiteDriver` with `Dispatchers.IO` on Desktop.

| Table / Entity | Primary / Key Columns & Indices | Role |
|---|---|---|
| `files` (`FileEntity`) | PK `id`; FK `folderId -> folders(id) ON DELETE SET NULL`; indices on `folderId`, `name`, `category`, `backupState`, `trashedAt`, `remoteUniqueId`, `localPath`, `contentHash`, `pendingPublish` | Master file index; stores `remoteBase` (3-way merge base), `manifestExtra`, `partCount`, `iconFileId`, `nameKey` (natural sort) |
| `file_parts` (`FilePartEntity`) | PK `(fileId, partIndex)`; **no FK to `files`** | Multipart upload/download part map (`chatId`, `messageId`, `remoteFileId`, `plainOffset`, `plainSize`, `storedSize`, `uploadedAt`) |
| `folders` (`FolderEntity`) | PK `id`; FK `parentId -> folders(id) ON DELETE CASCADE` | Folder tree with `changedAt` clock, `pendingPublish`, `icon`, `extra` |
| `folder_tombstones` (`FolderTombstoneEntity`) | PK `id` | Deleted/merged folder markers (180-day retention) |
| `caption_overrides` (`CaptionOverrideEntity`) | PK `(chatId, messageId)` | Fallback metadata overrides for messages Telegram refuses to edit (`400 MESSAGE_ID_INVALID`, added in v30) |
| `transfers` (`TransferEntity`) | PK `id`; indices `state`, `fileId`, `createdAt` | Durable upload/download queue, progress, partial download `localPath` token, `telegramFileId`, `errorMessage` |
| `backup_sessions` / `backup_records` | Unique `(sourcePath, chatId)` | Backup history & already-backed-up source tracking |
| `pending_deletes` (`PendingDeleteEntity`) | PK `(chatId, messageId)` | Durable remote delete outbox (replayed on startup/sync) |
| `storage_channels` (`StorageChannelEntity`) | PK `chatId` | Per-drive settings (`ownKey`, `sharedKey`, `encryptUploads`, backup folders, paused/replacing flags) |
| `cache_entries` / `thumbnails` | File cache metadata | LRU cache & encrypted thumbnail index |
| `backup_profiles` | Named profile metadata | Data-layer profile records exist; the backup engine does not yet consume them, so the related UI is hidden |
| `tags`, `file_tags`, `folder_styles` | User metadata | Entities/repositories exist; assignment and styling are not yet fully wired into file/folder workflows |
| `exclusions` / `proxies` / `playback_positions` | Policy & state | Backup exclusions, sealed proxy configs, media resume positions |

**Query Layer:** `FileQueryBuilder.kt` generates `RoomRawQuery` SQL with recursive CTEs for nested hidden/archived/offline folder semantics, gallery day grouping, albums, natural sort via `nameKey`, and escaped `LIKE` search.

---

## 4. Storage Engine, Upload, Download & Sync Flows

### 4.1 Upload Lifecycle

```mermaid
flowchart LR
    Src["Source File (Import / Backup Scan)"] --> Val["ValidateUploadUseCase + Hash (<=512 MiB)"]
    Val --> Queue["transfers DB (QUEUED) + TransferQueueDrainer"]
    Queue --> Exec["TransferExecutor (max 1 upload at a time)"]
    Exec -->|Single-part| Enc1["Optional AES-256-GCM to cacheDir/staging/*.tde"]
    Exec -->|Multipart 512 MiB| Part["PartUploader + RangeInputStream + HashAccumulator"]
    Enc1 --> Tg["TelegramClient.uploadDocument (TelegramPacer)"]
    Part --> Tg
    Tg --> Ver["UploadVerifier (storedSize + first 1 MiB frame)"]
    Ver --> Db["Set remoteMapping, remoteBase, backupRecord, pendingPublish"]
    Db --> Prev["PreviewUploader (icon doc) + releaseLocalCopy"]
```

- **Concurrency & gating:** `TransferQueueDrainer` (`shared/src/jvmCommonMain/.../core/transfer/`) runs up to `MAX_CONCURRENCY = 6` workers with **at most 1 concurrent upload** (`includeUploads = !uploading`), honoring `BackupGate`, metered policy, exponential backoff (`2s..300s`), and server-provided FloodWait (`retryAfterSeconds`).
- **Pacing:** `TelegramPacer` maintains a global token bucket (`PER_MINUTE = 20`, `BURST = 5`, `MIN_WAIT_MS = 50`) and global `@Volatile floodUntil` shared by paced calls (`SendMessage`, `EditMessageCaption`, `DeleteMessages`).
- **Multipart splitting:** `FileParts.PART_SIZE = 512 MiB`. `PartUploader` resumes recorded parts, restarts via `discardParts()` if `source.length()`/offsets changed or `uploadedAt < source.lastModified()` (`6028bd5e`), and fails on early EOF via `RangeInputStream` (`81e8c79f`).
- **Mid-upload metadata preservation:** `publishChangesMadeDuringUpload()` (`3d667e1b`) diffs DB `FileBase` against the uploaded manifest and marks `pendingPublish = 1` if edited during upload.
- **Verification:** `UploadVerifier` checks remote `storedSize` and decrypts/compares the first `<= 1 MiB` frame (skips unencrypted single-part uploads).
- **Cleanup / Free Up Space:** `releaseLocalCopy()` deletes staged imports unconditionally; for `BACKUP`, deletes source only if `deleteAfterUpload`, verified, not kept offline, same size, and (only for `<= 512 MiB`) matching SHA-256. Manual Free Up Space uses `MediaStore.createDeleteRequest` on Android 11+ or `file.delete()` on Desktop.

### 4.2 Download & Ranged Streaming Lifecycle

- **Full download (`TransferExecutor.executeDownload`):**
  1. Checks space (`size + 100 MiB`; multipart also requires `needed + 256 MiB` dest + `768 MiB` `filesDir`).
  2. Attempts local duplicate reuse (`downloadWriter.findCopy`).
  3. Single-part: `downloadDocument().failWhenIdle(180s)` -> `finalizeDownload` streams & decrypts -> verifies size & SHA-256 -> deletes TDLib copy.
  4. Multipart: `PartDownloader` resumes from whole-part boundary (`MediaStorePartialDownload` on Android Q+ or `FilePartialDownload` `.part`), decrypts/appends each part, verifies `part.plainSize`, deletes TDLib part copy, then verifies full-file size + SHA-256 before committing (`IS_PENDING = 0` or rename).
- **Ranged streaming (`MediaSourceFactory.sourceFor`):**
  - Unencrypted single-part -> `TelegramMediaByteSource` (`requestFileRange` / `readFilePart`, 30s timeout).
  - Encrypted single-part or any multipart -> `PartedMediaByteSource` (O(1) seek math via fixed `TDE1` frame sizes, decrypts and caches 1 MiB frame, preloads next part within 8 MiB of boundary).

### 4.3 Remote Metadata, Manifests & Sync

- **`ManifestCodec`** supports plain `td1:<json>` plus versioned encrypted `tde1`/`tdk1` and newer AAD-bound `tde2`/`tdk2` formats, preserving unknown fields via `ExtraFields`.
- **`FileManifestPublisher`** edits captions; on `400 MESSAGE_ID_INVALID` for an existing message, falls back to `caption_overrides` (`72159264`).
- **`FolderStateSynchronizer`** publishes/pulls `teledrive.folders.json` (prefix `"TDFS"` when encrypted) carrying folders, 180-day tombstones, caption overrides, and `indexMessageId`.
- **`IndexSnapshot`** publishes gzipped `teledrive.index.json.gz` (when >= 100 docs and >= 24h old). Encrypted drives wrap the snapshot with the `TDI1` marker and drive key; unencrypted drives store the gzip payload without that wrapper.
- **`SyncRepositoryImpl`** performs paginated scans (cap `MAX_PAGES = 2000`, i.e., 200k messages), live updates via `followRemoteChanges()` + `ChangeBatcher(2s)`, and 3-way field merges (`FieldChoice` + `FileBase`).
- **`PublishOutboxDrainer`** replays `pending_deletes`, pushes dirty file captions (re-read guarded against double-publish, `7d2ef3cf`), and pushes dirty folder state/overrides.

---

## 5. Cryptography & Security Boundaries

- **File encryption (`StreamCrypto.kt`):** `AES/GCM/NoPadding`, 256-bit key, 128-bit tag.
  - Stream (`TDE1`): `MAGIC(4) | VER(1) | SALT(8) | [len(4, MSB=isFinal) | ciphertext+tag(16)]*` with `CHUNK_SIZE = 1 MiB`, nonce `salt(8) || chunkIndex(4)`, AAD `version(4) || chunkIndex(4) || isFinal(1)`.
  - Single-blob (`encryptBytes`/`decryptBytes`): `nonce(12) || ciphertext+tag` (no AAD).
- **Per-drive key isolation (`DriveKeys.kt`):** Shared key (`content.bin`) or per-drive key (`content-<chatId>.bin`), wrapped by platform `CredentialCipher` in `filesDir/keys/`.
- **Key backup (`PassphraseKdf.kt`, `KeyBackupCodec.kt`):** `PBKDF2WithHmacSHA256` (600,000 iterations, 16-byte salt, 256-bit key), versioned `TDKB` v3 with authenticated header binding.
- **Platform `CredentialCipher`:**
  - Android: `KeystoreManager` (AES-256-GCM in `AndroidKeyStore`, no `setUserAuthenticationRequired`).
  - Windows: `DpapiCredentialCipher` (Win32 DPAPI bound to OS user).
  - macOS/Linux: `LocalKeyCredentialCipher` (plaintext `filesDir/keys/master.key`, POSIX `0600` best effort).
- **Loopback streaming servers:**
  - `LocalStreamServer` (`shared`, `ServerSocket`, `127.0.0.1:0`, random token, max 3 streams, used by Android `StreamingService` and `PreviewViewModel`).
  - `MediaStreamServer` (`desktop`, `com.sun.net.httpserver.HttpServer`, `127.0.0.1:0`, constant-time UUID token check, single active stream, used by VLC inline/external playback).

---

## 6. Platform Integrations & Filesystem Mount Seams

- **Android (`:android`):** `TeleDriveApplication` runs startup recovery & scheduling. 10 WorkManager workers (`TransferQueueWorker` expedited `dataSync` FG service, `ScheduledBackupWorker`, `MediaSweepWorker`, `MediaWatchWorker`, `BackupResumeWorker`, `CacheCleanupWorker`, `TrashCleanupWorker`, `FreeUpSpaceWorker`, `PublishOutboxWorker`, `UpdateCheckWorker`). `MediaStoreWatcher` (`ContentObserver` 2s debounce), `MediaStoreDownloadWriter`, `AndroidFileImporter`, `AndroidPendingShare`, `StreamingService`, `PipController`, `BiometricGate`, `BootCompletedReceiver`.
- **Desktop (`:desktop`):** `Main.kt` manages `SingleInstanceLock` (`app.lock`), `InstanceSignal` (`show.request`), `--background` tray launch, `WindowsTitleBar`/`WindowsFullscreen`, `DesktopAutoStart` (Win Run key / macOS LaunchAgent / Linux XDG), `DesktopFolderWatcher` (`WatchService`, 30s debounce), `DesktopMaintenanceScheduler`, `DesktopTransferScheduler`, `VlcPlayback`/`ExternalMediaPlayer`, `DesktopThumbnailStore` (PDFBox + VLC frame grabber).
  - `DesktopBackgroundPolicy` now observes both `LocalStreamServer` and `MediaStreamServer`, fixing the prior tray/exit mismatch. Its optional `MountService` dependency is not currently registered in Desktop Koin.
- **Mount implementation status:** current mount files are scaffolding, not a usable OS mount. There is no registered concrete `MountService`, no real WinFsp/FUSE adapter or user-facing mount UI; adapter hooks default to success. `MountBridgeServer` currently exposes stat/list/range-read/mkdir/trash/rename, not content write/flush/commit. See the 25 December audit before treating any mount milestone as complete.

- **Reusable seams for a future Windows mount adapter (`MountService` / `FilesystemProvider`):`
  1. `MediaSourceFactory.sourceFor(file): MediaByteSource?` — already provides random-access decrypted range reads across single/multipart/encrypted objects.
  2. `FileDao`, `FolderDao`, `FilePartDao`, `FileRepository`, `FolderRepository`, `ChannelRepository`, `SyncRepository` (`followRemoteChanges()`).
  3. `FileImporter` + `TransferRepository` / `TransferScheduler` — reuse existing durable upload pipeline.
  4. `TrashRepository` — safe trash/restore semantics.
  5. `DesktopBackgroundPolicy.keepRunning` — add `mounted` StateFlow so app stays resident in tray while mounted.
  6. `Main.kt` lifecycle & tray menu — add centralized shutdown/unmount hook and mount status controls.
  7. `DpapiCredentialCipher`, `DriveKeys`, `DesktopStoragePaths` — reuse OS-protected custody for per-mount bridge tokens/config and staging directory.
