# Joma Engineering Backlog (Agent-Ready)

> **Audit date:** 22 December 2026  
> **Workflow policy:** CI-first (`GitHub Actions` verifies every PR; no mandatory local JDK/Android SDK).  
> **Rule:** Complete P0 reliability/integrity items and Phase 1 branding hygiene before starting feature expansion or Windows filesystem writes.

---

## 1. CI/CD & Developer Experience

| ID | Task | Priority | Dependencies | Likely modules / files | Acceptance criteria & tests |
|---|---|---|---|---|---|
| **DX-01** | Verify live Joma CI run on `origin/master` (shared, UI, Android, Windows, Linux jobs) | P0 | Current commit pushed | `.github/workflows/build.yml` | All 4 jobs pass on GitHub Actions; confirm `compileSdk 37.2` and headless `:ui:desktopTest` succeed; record any CI fixes. |
| **DX-02** | Add manual `workflow_dispatch` smoke verification with `build_artifacts: true` | P1 | DX-01 | `.github/workflows/build.yml` | Downloads working universal debug APK and Windows CI `.msi`/`.exe` with 7-day retention. |
| **DX-03** | Remove duplicate `implementation(libs.telephoto.zoomable)` and update stale `README.md` / `DesktopPreviewScreen.kt` KDoc | P2 | DX-01 | `desktop/build.gradle.kts`, `DesktopPreviewScreen.kt` | Clean Gradle build; docs accurately describe desktop inline previews. |
| **DX-04** | Update `release.yml` for Joma branding, strict failure checks, and protected environment secrets | P1 | Branding (Phase 1) | `.github/workflows/release.yml` | No `TeleDrive` names; secrets restricted to maintainer-triggered release environment. |
| **DX-05** | Add automated SBOM / license report step & `THIRD_PARTY_NOTICES.md` | P1 | DX-01 | `.github/workflows/`, `THIRD_PARTY_NOTICES.md` | Explicitly records `vlcj` (GPL-3.0+), `tdlight-java` (LGPL-3.0), `libVLC` plugins, `FFmpeg` flags, and `WinFsp` (when added). |

---

## 2. Immediate Fixes (Recommended First Implementation PRs)

| ID | Task | Priority | Dependencies | Likely modules / files | Acceptance criteria & tests |
|---|---|---|---|---|---|
| **FIX-01** | Wrap `TransferExecutor.uploadInParts()` in `.failWhenIdle(180_000L)` | P0 | DX-01 | `shared/.../core/transfer/TransferExecutor.kt` | Stalled multipart upload times out cleanly instead of hanging upload slot forever; unit test simulating stalled flow passes. |
| **FIX-02** | Delete plaintext `upload-thumbs` JPEGs in `finally` immediately after `PreviewUploader.upload()` | P0 | DX-01 | `shared/.../core/transfer/PreviewUploader.kt`, `AndroidThumbnailStore.kt`, `DesktopThumbnailStore.kt` | After encrypted/unencrypted preview upload finishes or fails, `cacheDir/upload-thumbs/$fileId*.jpg` no longer exists; unit test verifies cleanup. |
| **FIX-03** | Fix `DesktopBackgroundPolicy` to observe `MediaStreamServer` (not just `LocalStreamServer`) | P1 | DX-01 | `desktop/.../DesktopBackgroundPolicy.kt`, `DesktopModules.kt` | Closing window during active inline VLC stream keeps desktop app resident in tray; unit test covers `MediaStreamServer` active state. |
| **FIX-04** | Wire `onEditNote` in `DesktopPlatformScreens` | P2 | DX-01 | `desktop/.../DesktopPlatformScreens.kt` | Editing a note from Desktop preview opens `NoteEditor`. |
| **FIX-05** | Call `telegramClient.deleteLocalCopy()` after reading `FolderStateSynchronizer` & `IndexSnapshot` | P2 | DX-01 | `FolderStateSynchronizer.kt`, `IndexSnapshot.kt` | Temp metadata downloads are removed from TDLib cache after parse; unit test asserts delete call. |

---

## 3. Reliability & Data Integrity Hardening (Phase 2)

| ID | Task | Priority | Dependencies | Likely modules / files | Acceptance criteria & tests |
|---|---|---|---|---|---|
| **REL-01** | Harden `releaseLocalCopy` & `UploadVerifier`: require full hash re-check before auto-delete on files > 512 MiB; track verification level explicitly | P0 | DX-01 | `TransferExecutor.kt`, `UploadVerifier.kt`, `FileEntity` (if persisted — ADR-003) | Files > 512 MiB with modified source are NEVER deleted; unverified single-part uploads cannot trigger unsafe cleanup; tests cover > 512 MiB boundary. |
| **REL-02** | Preserve `contentHash` across resumed multipart uploads | P0 | DX-01 | `PartUploader.kt`, `TransferExecutor.kt` | Resuming a split upload after interruption still yields a valid full-file SHA-256 `contentHash` (recomputed or checkpointed); test in `PartResumeTest`. |
| **REL-03** | Check `source.length()` and `source.lastModified()` before/after each part in `PartUploader.upload()` | P0 | DX-01 | `PartUploader.kt` | Source mutation between part 0 and part 1 inside one continuous run aborts/restarts cleanly without mixing bytes; unit test reproduces mutation mid-upload. |
| **REL-04** | Call `partUploader.discardParts()` on `BackupRepositoryImpl.cancelBackup()` and idle cancellation paths | P1 | DX-01 | `BackupRepositoryImpl.kt`, `TransferRepositoryImpl.kt` | Cancelled split backup leaves zero orphaned `file_parts` rows and records `pending_deletes`; test in `CancelledBackupCleanupTest`. |
| **REL-05** | Wrap post-upload DB commit (`setRemoteMapping`, `upsertRecord`, `setCompleted`) in one Room transaction | P1 | DX-01 | `TransferExecutor.kt`, `TeleDriveDatabase` DAOs | Simulated crash between writes leaves no inconsistent state; unit test verifies atomicity. |
| **REL-06** | Enforce `TelegramLimits.maxCaptionLength` in `ManifestCodec` & handle overflow without silently dropping `pendingPublish` | P1 | DX-01 | `ManifestCodec.kt`, `PublishOutboxDrainer.kt`, `FileManifestPublisher.kt` | Overlong filenames/metadata never fail silently with dropped dirty state; unit tests at 1024/2048 boundary. |
| **REL-07** | Fix `PendingDeleteEntity` multi-file `ids.first()` mapping & `FileRepositoryImpl.saveNote()` missing `pending_deletes` | P1 | DX-01 | `TrashRepositoryImpl.kt`, `PublishOutboxDrainer.kt`, `FileRepositoryImpl.kt` | Exact `fileId` tracked per remote message; note edit deletion survives offline crash. |
| **REL-08** | Surface `FolderStateSynchronizer` missing-key skip, `partial` 200k scan cap, and Desktop `onTerminalFailure` notifications | P1 | DX-01 | `FolderStateSynchronizer.kt`, `SyncRepositoryImpl.kt`, `DesktopTransferScheduler.kt` | Users receive actionable status instead of silent failures. |
| **REL-09** | Guard `CacheRepositoryImpl.clearThumbnails()` against active uploads | P2 | DX-01 | `CacheRepositoryImpl.kt` | Clearing thumbnails mid-upload never breaks preview upload; add test to `CacheClearTest`. |
| **REL-10** | Read-only Storage Health audit & repair preview (missing parts, orphan messages, index consistency) | P1 | REL-01..07 | New `StorageHealthRepository` + `ui/` screen | Generates non-destructive report; repair requires explicit user confirmation. |

---

## 4. Branding & Core Product Development (Phases 1, 3, 5, 7)

| ID | Task | Priority | Dependencies | Likely modules / files | Acceptance criteria & tests |
|---|---|---|---|---|---|
| **CORE-01** | Rebrand identity to **Joma** (package/bundle IDs, data dirs `%APPDATA%\Joma`, DB name, installer UUIDs, icons, resources) while preserving Apache-2.0 notices | P0 | ADR-002 | `android/`, `desktop/`, `ui/`, `shared/` | Side-by-side install with upstream TeleDrive has zero directory/DB/registry collision; CI builds pass. |
| **CORE-02** | Add Bangla (`bn`) localization resources & `AppLanguage` entry | P1 | CORE-01 | `ui/src/commonMain/composeResources/values-bn/`, `AppLanguage.kt` | All primary onboarding, file, backup, vault, and security strings translated and reviewed. |
| **CORE-03** | Add redacted diagnostic-bundle export (strips tokens, paths, chat IDs, secrets) | P1 | CORE-01 | `DebugLogRecorder.kt`, `AdvancedSection.kt` | Exported zip/text passes secret-redaction unit test. |
| **CORE-04** | Named backup profiles (sources, exclusions, schedule, replace-vs-version policy) | P1 | REL-01..04 | `shared/` Room migration v31 + `BackupProfileRepository`, `ui/` | Migration test v30→v31; multiple profiles run independently without cross-contamination. |
| **CORE-05** | Tags, folder colors, smart collections, folder sizes/counts, metadata panel | P1 | CORE-01 | `FileQueryBuilder.kt`, `shared/` migrations, `ui/` | Paging stays responsive on large synthetic datasets; unit/UI tests. |
| **CORE-06** | Gallery/media polish (audio queue/shuffle, playback resume parity, HEIC validation, thumbnail rebuild) | P1 | CORE-01 | `ui/`, `android/`, `desktop/` | Regression tests for seeking encrypted multipart streams & playback persistence. |
| **CORE-07** | Add `CONTRIBUTING.md`, `SECURITY.md`, `PRIVACY.md`, and `docs/adr/` (ADR-001..013) | P1 | DX-01 | Root docs, `docs/adr/` | Documents CI-first workflow, threat model, Telegram API disclaimers, and upstream sync policy. |

---

## 5. Windows Filesystem Integration (Phase 4)

| ID | Task | Priority | Dependencies | Likely modules / files | Acceptance criteria & tests |
|---|---|---|---|---|---|
| **FS-01** | Approve ADRs 004–007 (bridge protocol, WinFsp licensing/installer, staged-write semantics, auth threat model) | P0 | CORE-01 | `docs/adr/ADR-004..007.md` | Signed off by project owner; no Tele2Drive code copied. |
| **FS-02** | Define `MountService`, `FilesystemOperations`, `StagedWriteRepository` interfaces in `:shared` | P1 | FS-01 | `shared/src/commonMain/.../core/mount/` | Pure domain contracts; zero native/driver imports in `:shared`. |
| **FS-03** | Build authenticated loopback bridge (`127.0.0.1:0`, CSPRNG token, constant-time auth, non-loopback rejection, no argv token) | P1 | FS-02 | New `:desktop` bridge service | Security tests: reject missing/wrong token, non-loopback peer, path traversal (`..`), reserved Windows names. |
| **FS-04** | Read-only Windows mount PoC (WinFsp + Explorer browse + ranged video seeking via `MediaSourceFactory`) | P1 | FS-03 | Desktop mount adapter module | Browse `M:\`, copy out, seek encrypted multipart video, clean unmount on exit. |
| **FS-05** | Durable staged read/write (`StagedWriteRepository` -> `PartUploader` -> `UploadVerifier` -> atomic manifest publish) | P1 | FS-04, REL-01..05 | Room migration, bridge, WinFsp adapter | > 512 MiB copy-in survives crash/restart; incomplete write never shown as backed up; delete lands in Trash. |
| **FS-06** | Tray controls, drive-letter picker, auto-mount, WinFsp detection/attribution, `DesktopBackgroundPolicy` `mounted` flow | P1 | FS-05 | `desktop/.../Main.kt`, `DesktopBackgroundPolicy.kt`, `ui/` settings | Unmounts cleanly on quit; UI shows WinFsp license attribution and pending staged writes. |

---

## 6. Security & Privacy Hardening (Phase 6)

| ID | Task | Priority | Dependencies | Likely modules / files | Acceptance criteria & tests |
|---|---|---|---|---|---|
| **SEC-01** | Integrate macOS Keychain & Linux Secret Service/libsecret to replace plaintext `master.key` default | P1 | CORE-01 | `desktop/.../crypto/` | Credentials/keys stored in OS keyring; `LocalKeyCredentialCipher` used only as explicit fallback with warning. |
| **SEC-02** | Versioned AAD hardening (`TDKB` v3, `TDE2` / `ManifestCodec` AAD binding `chatId`, `messageId`, `prefix`, `fileId`, `partIndex`) | P1 | ADR-003, ADR-008 | `KeyBackupCodec.kt`, `StreamCrypto.kt`, `ManifestCodec.kt` | Backward-compatible reading of v1/v2; tests verify modified header/scope/swapped frame is rejected. |
| **SEC-03** | Encrypt `IndexSnapshot` (`teledrive.index.json.gz`) on encrypted drives | P1 | DX-01 | `IndexSnapshot.kt` | Encrypted drives never upload plaintext JSON index; round-trip test. |
| **SEC-04** | Remove silent plaintext fallbacks in `FolderStateSynchronizer.unseal()` and `ProxyRepositoryImpl.unseal()` | P1 | Migration gate | `FolderStateSynchronizer.kt`, `ProxyRepositoryImpl.kt` | Encrypted drive rejects unsealed `teledrive.folders.json`; regression tests. |
| **SEC-05** | Complete logout/wipe: delete `filesDir/logs/`, `VACUUM`/delete `teledrive.db`/WAL, clear DataStore keys, clear/account-scope Android `filesDir/keys/` & in-memory cache | P1 | CORE-01 | `AndroidLocalDataWiper.kt`, `DesktopLocalDataWiper.kt`, `FileWrappedKeyRepository.kt` | Unit test verifies zero residual logs, cached keys, or DB records post-wipe. |
| **SEC-06** | Make `BiometricGate` fail-closed when enabled; zero passphrase `CharArray` buffers; narrow `file_paths.xml`; constant-time `LocalStreamServer` token lookup; re-check `isOwnPrivateChannel` in `isStorageChat()` | P1 | CORE-01 | `BiometricGate.kt`, `KeyBackupCodec.kt`, `file_paths.xml`, `LocalStreamServer.kt`, `TdLibTelegramClient.kt` | Targeted unit tests for each fix. |
| **SEC-07** | Encrypted local staging/cache for mounted & encrypted transfers (activate `CryptoKeys.CACHE`) | P1 | FS-05 | `TransferExecutor.kt`, `PartUploader.kt`, `StagedWriteRepository` | No plaintext leftovers in staging/cache on encrypted drives after cancel or crash. |

---

## 7. Future Platform Expansion (Phases 8–10)

| ID | Task | Priority | Dependencies | Likely modules / files | Acceptance criteria & tests |
|---|---|---|---|---|---|
| **FUT-01** | Optional self-hosted share-link relay (`ShareProvider`, key in URL fragment, expiry/revocation) | P2 | CORE-01, ADR-009 | New interface + optional server | Zero Telegram sessions or decryption keys stored on relay. |
| **FUT-02** | Read-only Telegram chat/channel browser & selective import picker | P2 | CORE-01 | `shared/`, `ui/` | Server-side forward where possible without re-upload. |
| **FUT-03** | Multi-account profiles with isolated `tdlib/`, DB, keys, caches | P2 | SEC-05, ADR-010 | `shared/`, `android/`, `desktop/` | Switching accounts cannot mix keys/data. |
| **FUT-04** | Linux FUSE mount adapter reusing the `:desktop` loopback bridge | P2 | FS-05 | New Linux adapter | Mounts cleanly on Ubuntu/Fedora with same semantics as Windows. |
| **FUT-05** | macOS mount evaluation, signed/notarized builds, iOS feasibility spike, shared-drive collaboration ADR | P3 | Phase 7+, ADR-011 | Research / ADRs | Documented platform capability matrix before committing code. |
