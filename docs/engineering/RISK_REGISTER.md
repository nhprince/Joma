# Joma Risk Register

> **Audit date:** 22 December 2026  
> **Baseline:** `Mahmud0808/TeleDrive` at `10a6ab7b` (HEAD `81efee4f`)  
> **Classification:** `Critical` (data loss / severe compromise / legal blocker), `High` (serious reliability, security, or compliance impact), `Medium` (meaningful gap with mitigations), `Low` (minor issue / hygiene).

---

## 1. Data Integrity & Storage Reliability Risks

| ID | Risk | Severity | Evidence / Source | Mitigation / Target Phase |
|---|---|---|---|---|
| **DI-01** | **Post-upload `deleteAfterUpload` skips SHA-256 re-check for files > 512 MiB, and `UploadVerifier` checks only size + first 1 MiB frame (skips unencrypted single-part entirely)** | **Critical** | `TransferExecutor.kt:272, 751`; `UploadVerifier.kt` | Re-verify full local hash against pre-upload hash before deleting local original (all sizes); clearly separate `VERIFIED_FULL` vs `VERIFIED_HEADER` vs `UNVERIFIED` before allowing Free Up Space / auto-delete. (Phase 2) |
| **DI-02** | **Multipart upload (`uploadInParts`) lacks idle stall timeout (`.failWhenIdle(180s)`), so a dead socket can hang the single upload slot indefinitely** | **High** | `TransferExecutor.kt:402` (vs single-part upload/download which wrap `.failWhenIdle`) | Wrap per-part uploads in `.failWhenIdle(180_000L)`. (Phase 2) |
| **DI-03** | **Resumed multipart uploads (> 512 MiB) lose `contentHash` (`hasher = null` when `done.isNotEmpty()`), disabling end-to-end download integrity verification** | **High** | `PartUploader.kt:67` | Persist partial hash state or compute full-file SHA-256 before/after when resuming so `contentHash` is always recorded for completed uploads. (Phase 2) |
| **DI-04** | **Source file mutation between consecutive parts inside one continuous `PartUploader.upload()` call can mix old & new bytes** | **High** | `PartUploader.kt` (`sourceChanged` checked only at start of `upload()`) | Re-check `source.length()` and `source.lastModified()` before each part and after final part; restart/fail cleanly on mutation. (Phase 2) |
| **DI-05** | **Cancelled backups (`BackupRepositoryImpl.cancelBackup()`) and idle cancellations do not call `partUploader.discardParts()`, leaking `file_parts` rows & remote Telegram messages** | **Medium** | `BackupRepositoryImpl.kt`, `TransferRepositoryImpl.kt`, `FilePartEntity.kt` (no FK to `files`) | Invoke `discardParts()` (recording `pending_deletes`) on cancellation paths and consider adding FK cascade or periodic orphan-part sweep. (Phase 2) |
| **DI-06** | **Non-atomic post-upload DB sequence (`setRemoteMapping` -> `upsertRecord` -> `setCompleted`) can re-upload on crash and leave duplicate/orphan messages** | **Medium** | `TransferExecutor.kt` | Wrap post-upload DB commits in a single Room transaction. (Phase 2) |
| **DI-07** | **Overlong manifests (> 1024/2048 chars) are never validated/truncated; Telegram `400` causes `PublishOutboxDrainer` to permanently drop `pendingPublish`** | **Medium** | `ManifestCodec.kt`, `PublishOutboxDrainer.kt` | Enforce caption byte/char budget against `TelegramLimits.maxCaptionLength` and handle overflow gracefully (never silently drop dirty state). (Phase 2) |
| **DI-08** | **Multi-file delete stores only `ids.first()` in `PendingDeleteEntity`; partial failure replay could remove wrong local row** | **Low** | `TrashRepositoryImpl.kt`, `PublishOutboxDrainer.kt` | Store exact `fileId` per message row in `pending_deletes` (or guard deletion until all parts for `fileId` are gone). (Phase 2) |
| **DI-09** | **Wall-clock LWW sync & `FolderStateSynchronizer` 600s burst window + `MAX_PAGES = 2000` (200k message cap) limit cross-device convergence on skewed clocks or massive drives** | **Medium** | `FolderStateSynchronizer.kt`, `SyncRepositoryImpl.kt` | Add Lamport/hybrid logical clock in next manifest version (ADR-003); surface `partial` scan warning when hitting 200k messages. (Phase 2/3) |
| **DI-10** | **`FolderStateSynchronizer.publish()` silently returns if encryption key is unavailable, leaving `pendingPublish = 1` without user-visible error** | **Medium** | `FolderStateSynchronizer.kt` | Surface explicit missing-key warning in Storage Health / UI. (Phase 2) |
| **DI-11** | **`CacheRepositoryImpl.clearThumbnails()` isn't guarded against active uploads reading thumbnails** | **Low** | `CacheRepositoryImpl.kt`, `PreviewUploader.kt` | Guard thumbnail wipe with active-transfer awareness or separate `upload-thumbs`. (Phase 2) |
| **DI-12** | **`FileRepositoryImpl.saveNote()` deletes old remote message via `runCatching` without writing `pending_deletes`** | **Low** | `FileRepositoryImpl.kt:671` | Record deletion in `pending_deletes` first. (Phase 2) |
| **DI-13** | **`DesktopTransferScheduler` passes no-op `onTerminalFailure = { }`; ordinary failed transfers don't notify desktop users** | **Low** | `DesktopTransferScheduler.kt:31` | Wire desktop tray/in-app notification for terminal transfer failures. (Phase 3) |

---

## 2. Security & Privacy Risks

| ID | Risk | Severity | Evidence / Source | Mitigation / Target Phase |
|---|---|---|---|---|
| **SEC-01** | **Desktop (macOS/Linux) stores master wrapping key (`master.key`) in plaintext alongside encrypted keys & credentials** | **High** | `desktop/.../crypto/LocalKeyCredentialCipher.kt:21-49` | Integrate macOS Keychain & Linux Secret Service/libsecret; retain file key only as explicit opt-in fallback. (Phase 6) |
| **SEC-02** | **Plaintext JPEG thumbnails remain in `cacheDir/upload-thumbs/` even when `encryptThumbnails` and `encryptFiles` are `true`** | **High** | `AndroidThumbnailStore.kt:125-145`, `DesktopThumbnailStore.kt:127-146`, `PreviewUploader.kt:94-131` | Delete `upload-thumbs` JPEGs in `finally` immediately after upload (or encrypt directly from memory). (Phase 2/6) |
| **SEC-03** | **`KeyBackupCodec` header (`version`, `scope`, `iterations`, `salt`, `hint`) and `StreamCrypto.encryptBytes` lack AAD** | **Medium** | `KeyBackupCodec.kt:23-65`, `StreamCrypto.kt:166-186`, `ManifestCodec.kt:33-53` | Add AAD parameter in a versioned format update (`TDKB` v3 / `TDE2`) to bind headers and context (`chatId`/`messageId`/`prefix`). (Phase 6) |
| **SEC-04** | **`IndexSnapshot` (`teledrive.index.json.gz`) is uploaded unencrypted, leaking channel metadata (message/file IDs, sizes, timestamps; filenames on unencrypted drives)** | **Medium** | `IndexSnapshot.kt:68-86`, `IndexSnapshotEntry.kt:8-17` | Seal snapshots with drive encryption key (`"TDFS"`-style framing) when `driveKeys.shouldEncrypt(chatId)` is true. (Phase 6) |
| **SEC-05** | **Silent plaintext fallbacks in `FolderStateSynchronizer.unseal()` and `ProxyRepositoryImpl.unseal()` allow downgrade on missing magic/prefix** | **Medium** | `FolderStateSynchronizer.kt:126-135`, `ProxyRepositoryImpl.kt:64-73` | Reject unsealed state on encrypted drives once migration completes; remove plaintext proxy fallback after migration. (Phase 6) |
| **SEC-06** | **Incomplete logout/wipe: `filesDir/logs/` retained on both platforms; `filesDir/keys/` & in-memory key cache retained on Android; SQLite DB not deleted/vacuumed** | **Medium** | `AndroidLocalDataWiper.kt:38-40`, `DesktopLocalDataWiper.kt:44` | Clear logs during wipe, isolate/clear keys on Android logout (with explicit backup warning), and delete or `VACUUM` `teledrive.db`/WAL. (Phase 6) |
| **SEC-07** | **App lock is UI-only and fail-open (`BiometricGate` calls `onConfirmed()` when no device credential enrolled); Desktop has no app lock** | **Medium** | `BiometricGate.kt:16-25`, `KeystoreManager.kt:23-32`, `DesktopPlatformCapabilities.kt:23-25` | Fail closed when `appLockEnabled` is true; document UI-only scope clearly; evaluate Desktop vault passphrase lock. (Phase 6) |
| **SEC-08** | **`StreamCrypto.encryptStream` doesn't bind `fileId`/`chatId`/`partIndex` to AAD and uses 64-bit random salt** | **Low** | `StreamCrypto.kt:189-195, 215` | Strengthen in future versioned format (`TDE2`) with HKDF subkeys / larger nonce & context AAD. (Phase 6) |
| **SEC-09** | **Passphrases handled as immutable `String` in UI/ViewModel; `CharArray` not zeroed after `KeyBackupCodec`** | **Low** | `KeyBackupDialog.kt:51`, `SettingsViewModel.kt:275, 326` | Minimize lifetime and zero `CharArray` buffers in `finally`. (Phase 6) |
| **SEC-10** | **`isStorageChat()` trusts `#teledrive-storage` description without re-checking creator/private channel status** | **Low** | `TdLibTelegramClient.kt:753-763`, `DesktopTelegramClient.kt:751-761` | Re-verify `isOwnPrivateChannel` before trusting stored `chatId`. (Phase 2/6) |
| **SEC-11** | **Desktop `ExternalMediaPlayer` passes bearer stream token on process command line; `LocalStreamServer` uses non-constant-time token lookup** | **Low** | `ExternalMediaPlayer.kt:21-25`, `LocalStreamServer.kt:90` | Keep loopback-only + short-lived tokens; switch `LocalStreamServer` to `MessageDigest.isEqual`; never pass future mount bridge token via argv. (Phase 4/6) |
| **SEC-12** | **Unencrypted local Room DB (`teledrive.db`) + broad Android `MANAGE_EXTERNAL_STORAGE` + `file_paths.xml` exposing `cache-path="."`** | **Low** | `AndroidManifest.xml:21-23`, `file_paths.xml` | Narrow `file_paths.xml` to specific subdirs; evaluate SQLCipher/OS protections; verify Play Store vs sideload distribution rules. (Phase 6/11) |
| **SEC-13** | **`FolderStateSynchronizer.read()` / `IndexSnapshot.load()` omit `deleteLocalCopy()`; minor metadata (titles, chat IDs, paths) logged in `SafeLog`** | **Low** | `FolderStateSynchronizer.kt:182-191`, `IndexSnapshot.kt:34-49`, `SafeLog.kt` | Delete temp metadata copies after read; redact paths/chat IDs when exporting diagnostic bundles. (Phase 1/2) |

---

## 3. Licensing, Legal & Platform Risks

| ID | Risk | Severity | Evidence / Source | Mitigation / Target Phase |
|---|---|---|---|---|
| **LIC-01** | **`vlcj` (`4.12.1`) is GPL-3.0-or-later; bundled `libVLC 3.0.21` plugins may include GPL codecs/filters** | **High** | `gradle/libs.versions.toml`, `desktop/build.gradle.kts` (excludes only `gui/` & `lua/`), `build-appimage.sh` | Confirm Joma's distribution license compatibility (GPLv3 vs Apache-2.0) and audit every bundled VLC plugin before public release. (Phase 1/11) |
| **LIC-02** | **`tdlight-java` is LGPL-3.0; transitive native notices (`tdlight-natives`, `tdlibx/td`, OpenSSL, zlib) not yet audited** | **Medium** | `shared/build.gradle.kts`, `android/build.gradle.kts` | Create `THIRD_PARTY_NOTICES.md` and run automated SBOM/license audit before Phase 11 beta. (Phase 1/11) |
| **LIC-03** | **Copying Tele2Drive code violates restrictive/unclear terms** | **High** | `docs/plan.md` §1.2, §7.4 | Strict clean-room implementation of Joma's filesystem adapter using WinFsp (GPLv3+FLOSS) / FUSE / optional MIT rclone. (Phase 4) |
| **LIC-04** | **WinFsp FLOSS exception forbids mixing with proprietary components and requires explicit UI/doc attribution** | **Medium** | WinFsp license (`winfsp/winfsp`) | Keep Joma open source under OSI-approved license and display required WinFsp notice/link if bundled/used. (Phase 4) |
| **LIC-05** | **Telegram API Terms of Service, account bans, rate limits, and face-recognition/AI restrictions** | **High** | `docs/plan.md` §7.3 | BYO `api_id`/`api_hash`, clear unofficial disclaimer, no guaranteed-storage claims, defer face grouping pending legal review. (Ongoing) |

---

## 4. Architecture, Branding & CI/CD Risks

| ID | Risk | Severity | Evidence / Source | Mitigation / Target Phase |
|---|---|---|---|---|
| **ARC-01** | **Upstream `TeleDrive` branding/data dirs hardcoded (`%APPDATA%\TeleDrive`, `teledrive.db`, `com.drdisagree.teledrive`) — installing Joma alongside TeleDrive collides on user data!** | **High** | `DesktopStoragePaths.kt`, `DesktopAutoStart.kt`, `desktop/build.gradle.kts`, `android/build.gradle.kts` | Rebrand package IDs, data directories, DB name, and installer UUIDs together in Phase 1 before external beta testing. (Phase 1) |
| **ARC-02** | **`DesktopBackgroundPolicy.keepRunning` observes `LocalStreamServer` instead of `MediaStreamServer`, risking tray/exit issues during inline desktop VLC streaming** | **Medium** | `DesktopBackgroundPolicy.kt`, `DesktopModules.kt` | Observe both servers (or unify loopback server). (Phase 1/3) |
| **ARC-03** | **`DesktopPlatformScreens` ignores `onEditNote` callback** | **Low** | `desktop/.../DesktopPlatformScreens.kt` | Wire note editor navigation on Desktop. (Phase 3) |
| **CI-01** | **Previous CI skipped `:shared:desktopTest` & `:ui:desktopTest` (124/139 test files) and ignored `.yml` edits** | **High** | `.github/workflows/build.yml` (fixed in this commit) | Validate live GitHub Actions execution immediately after push. (Phase 0) |
| **CI-02** | **CI cannot test physical Android devices, Windows Explorer/WinFsp mounts, or real Telegram accounts; `compileSdk 37.2` availability on `ubuntu-latest` unverified until live run** | **Medium** | `docs/plan.md` §12.2, `android/build.gradle.kts` | Maintain manual device test checklist; verify SDK 37.2 provisioning on live CI run. (Phase 0/11) |
| **CI-03** | **Upstream `release.yml` still targets `TeleDrive` names/secrets and allows `continue-on-error: true` on Linux/AppImage/macOS** | **Medium** | `.github/workflows/release.yml` | Update during Phase 1/11 release-signing setup. (Phase 1/11) |
| **CI-04** | **`org.gradle.caching=false` increases CI build times on Windows/Linux** | **Low** | `gradle.properties` | Rely on `gradle/actions/setup-gradle@v5` dependency caching; re-evaluate build cache only if Windows file-mode bug is fixed upstream in Gradle. (Ongoing) |
