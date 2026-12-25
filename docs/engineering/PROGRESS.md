# Joma Engineering Progress Tracker

> **Last updated:** 2026-12-25  
> **Default branch:** `master`; this progress tracker and the current audit commit are on `audit-fixes`.  
> **Workflow policy:** CI-first via GitHub Actions. `push` is configured for `master` only; feature branches are validated through pull requests to `master` or manual `workflow_dispatch`. The latest manual run on `audit-fixes` (run `51724020032`) passed all 4 jobs.

This file tracks completed, in-progress, and remaining work from [`AGENT_BACKLOG.md`](./AGENT_BACKLOG.md) so any AI agent or chat session can resume accurately without repeating work.

---

## Completed Milestones

| Commit | CI Run | Scope | Status |
|---|---|---|---|
| `1a7ffaa2` | Verified | Baseline engineering audit docs & CI workflow setup (`DX-01`) | Done |
| `f430b8ed` | [`51060032244`](https://github.com/nhprince/Joma/actions/runs/51060032244) | **Batch 1:** `FIX-01`, `FIX-02`, `FIX-03`, `FIX-05`, `REL-01`, `REL-03` | Done (4/4 green) |
| `192cdfff` | [`51062405076`](https://github.com/nhprince/Joma/actions/runs/51062405076) | **Batch 2:** `REL-02`, `REL-07a` | Done (4/4 green) |
| `ac858e5b` | [`51065754347`](https://github.com/nhprince/Joma/actions/runs/51065754347) | **Phase 1 Rebrand (`CORE-01`):** Joma branding (38 `strings.xml`), isolated data paths/DB (`joma.db`), warm yellow notebook theme; built `joma-android-debug` & `joma-windows-installers` | Done (4/4 green) |
| `688ab540` | [`51072484771`](https://github.com/nhprince/Joma/actions/runs/51072484771) | **Batch 3:** `REL-04`, `REL-05`, `REL-06`, `REL-07b` | Done (4/4 green) |
| `c93008c6` | [`51084710854`](https://github.com/nhprince/Joma/actions/runs/51084710854) | **Security Quick Wins:** `SEC-03`, `SEC-04`, `SEC-05`, `SEC-06` (core subset) (`5aa2db5f`, `5158a399`, `c93008c6`) | Done (4/4 green) |
| `b3251dfa` | [`51105227312`](https://github.com/nhprince/Joma/actions/runs/51105227312) | **Product & DX Quick Wins:** `FIX-04`, `DX-03`, `DX-04` | Done (4/4 green) |
| `72d4ee8e` | [`51114795737`](https://github.com/nhprince/Joma/actions/runs/51114795737) | **Batch 4 (Reliability):** `REL-08`, `REL-09` | Done (4/4 green) |
| `a4415178` | [`51115922840`](https://github.com/nhprince/Joma/actions/runs/51115922840) | **DX & Governance:** `DX-05`, `CORE-07` (`CONTRIBUTING.md`, `SECURITY.md`, `PRIVACY.md`) | Done (4/4 green) |
| `e0e38c1c` | [`51117477324`](https://github.com/nhprince/Joma/actions/runs/51117477324) | **Security Follow-up (`SEC-06`):** zero `passphrase` & `kek` buffers in `KeyBackupCodec` | Done (4/4 green) |
| `931e6ada` | [`51118836416`](https://github.com/nhprince/Joma/actions/runs/51118836416) | **Diagnostics & `SEC-06` Complete:** `CORE-03` (`DiagnosticRedactor`, `exports/` log path), narrowed `file_paths.xml` | Done (4/4 green) |
| `15f4c9cd` | [`51121266417`](https://github.com/nhprince/Joma/actions/runs/51121266417) | **Windows Mount Foundation:** `FS-01` (`ADR-004..007`), `FS-02` (`:shared` mount contracts) | Done (4/4 green) |
| `cbf060c3` | [`51223233356`](https://github.com/nhprince/Joma/actions/runs/51223233356) | **Loopback Bridge (`FS-03`):** `MountPathValidator`, `MountBridgeServer`, security tests | Done (4/4 green) |
| `19eaf5f2` | [`51226380529`](https://github.com/nhprince/Joma/actions/runs/51226380529) | **Storage Health Audit (`REL-10`):** `StorageHealthRepository`, `StorageHealthAnalyzer`, read-only DAO queries & unit tests | Done (4/4 green) |
| `b7ceb226` | [`51230584103`](https://github.com/nhprince/Joma/actions/runs/51230584103) | **Batch 5 (`SEC-01`, `SEC-02` `TDKB` v3, `CORE-07`, `CORE-02`):** OS keyring cipher (macOS/Linux), `TDKB` v3 header-bound AAD, `ADR-001..003`, Bangla (`bn`) localization (`38d92465`, `b7ceb226`) | Done (4/4 green) |
| `3d206d7e` | [`51233547296`](https://github.com/nhprince/Joma/actions/runs/51233547296) | **Security Complete (`SEC-02` `TDE2`/`ManifestCodec` v2, `SEC-07`):** `StreamAadContext`, `tde2:`/`tdk2:` AAD binding, `EncryptedStagingStore` & tests | Done (4/4 green) |
| `49cc3132` | [`51234839580`](https://github.com/nhprince/Joma/actions/runs/51234839580) | **Named Backup Profiles (`CORE-04`):** `BackupProfileEntity`, `BackupProfileDao`, `BackupProfileRepository`, Room `MIGRATION_30_31` & migration tests | Done (4/4 green) |
| `228be000` | [`51235848958`](https://github.com/nhprince/Joma/actions/runs/51235848958) | **Metadata & Collections (`CORE-05`):** `TagEntity`, `FileTagEntity`, `FolderStyleEntity`, `SmartCollection`, `MetadataRepository`, Room `MIGRATION_31_32` & migration tests | Done (4/4 green) |
| `7cca5f0a` | [`51236743391`](https://github.com/nhprince/Joma/actions/runs/51236743391) | **Media Polish (`CORE-06`):** `AudioQueueController`, `HeicValidator` & `MediaPolishTest` | Done (4/4 green) |
| `12430286` | [`51285556537`](https://github.com/nhprince/Joma/actions/runs/51285556537) | **Windows Mount Service, Staged Writes & Tray Policy (`FS-04..06`):** `WinFspDetector`, `DriveLetterPicker`, `DesktopMountService`, `LocalStagedWriteRepository`, `DesktopBackgroundPolicy` mount flow, `THIRD_PARTY_NOTICES.md` & tests (`1f2b0474`, `74535a56`, `12430286`) | Done (4/4 green) |
| `ea88b7f9` | [`51287147441`](https://github.com/nhprince/Joma/actions/runs/51287147441) | **Upstream Rebrand Cleanup:** Removed upstream TeleDrive/DrDisagree links, `FUNDING.yml`, Buy Me a Coffee badges, rebranded `AppLinks`, `UpdateChecker`, `AboutSection`, `.github/ISSUE_TEMPLATE/`, `README.md`, 17 `docs/README.*.md`, `website/`, and GitHub repo description/homepage | Done (4/4 green) |
| `1acc70eb` | [`51292360333`](https://github.com/nhprince/Joma/actions/runs/51292360333) | **Future Platform Expansion (`FUT-01..05`):** `ShareProvider`, `TelegramChatBrowser` / `SelectiveImportPlanner`, `AccountProfile` / `AccountStorageLayout`, `LinuxFuseDetector` / `LinuxFuseMountService`, tests & `ADR-008..011` | Done (4/4 green) |
| `54802dc4` | [`51295575457`](https://github.com/nhprince/Joma/actions/runs/51295575457) | **UI scaffolding & ADRs:** wired repositories and added settings cards. Storage Health remains available; Backup Profiles and Tags/Metadata cards are now intentionally hidden because their end-to-end user workflows are not complete. `ADR-012` & `ADR-013` added. | CI passed; feature work remains open |

---

## Detailed Checklist

### 1. CI/CD & Developer Experience
- [x] **DX-01** — Verify live Joma CI run on `origin/master` (all 4 jobs pass)
- [x] **DX-02** — Manual `workflow_dispatch` smoke build with `build_artifacts: true` (run `51065754347` uploaded Android debug APK & Windows installers)
- [x] **DX-03** — Verified single `telephoto.zoomable` entry in `desktop/build.gradle.kts` & updated stale `DesktopPreviewScreen.kt` KDoc (`b3251dfa`)
- [x] **DX-04** — Updated `.github/workflows/release.yml` for Joma branding, `environment: release`, and strict `KEYSTORE` secret check (`b3251dfa`)
- [x] **DX-05** — Added `THIRD_PARTY_NOTICES.md` & CI `joma-dependency-inventory` artifact step (`a4415178`)

### 2. Immediate Fixes
- [x] **FIX-01** — Wrap `TransferExecutor.uploadInParts()` in `.failWhenIdle(messages.uploadStalled)` (`f430b8ed`)
- [x] **FIX-02** — Delete plaintext `upload-thumbs` JPEGs in `finally` after preview upload (`f430b8ed`)
- [x] **FIX-03** — `DesktopBackgroundPolicy` observes `MediaStreamServer` (`f430b8ed`)
- [x] **FIX-04** — Wire `onEditNote` in `DesktopPlatformScreens` & add text edit button in `DesktopPreviewScreen` (`b3251dfa`)
- [x] **FIX-05** — Call `telegramClient.deleteLocalCopy()` in `FolderStateSynchronizer` & `IndexSnapshot` (`f430b8ed`)

### 3. Reliability & Data Integrity Hardening
- [x] **REL-01** — Remove `<= 512 MiB` hash-check bypass in `TransferExecutor.releaseLocalCopy()` (`f430b8ed`)
- [x] **REL-02** — Compute full-file SHA-256 `contentHash` on resumed multipart uploads (`192cdfff`)
- [x] **REL-03** — Check `source.length()` / `source.lastModified()` before/after each part in `PartUploader.upload()` (`f430b8ed`)
- [x] **REL-04** — Call `partUploader.discardParts()` on local-only cancellation in `BackupRepositoryImpl.cancelTransfer()` & `TransferRepositoryImpl.cancel()` (`688ab540`)
- [x] **REL-05** — Wrap post-upload DB commit in `database.inImmediateTransaction` in `TransferExecutor` (`688ab540`)
- [x] **REL-06** — Add `ManifestCodec.encodeChecked()`, route oversized captions to `saveOverride()`, exclude `MEDIA_CAPTION_TOO_LONG` from silent permanent drops (`688ab540`)
- [x] **REL-07a** — Store exact owning `fileId` on each `PendingDeleteEntity` in `TrashRepositoryImpl.deleteFilesPermanently()` (`192cdfff`)
- [x] **REL-07b** — Record `PendingDeleteEntity(..., PendingDeleteEntity.NO_FILE)` in `FileRepositoryImpl.saveNote()` (`688ab540`)
- [x] **REL-08** — Surface `FolderStateSynchronizer` missing-key skip, `partial` 200k scan cap, and Desktop `onTerminalFailure` notifications (`72d4ee8e`)
- [x] **REL-09** — Guard `CacheRepositoryImpl.clearThumbnails()` against active uploads (`72d4ee8e`)
- [x] **REL-10** — Read-only Storage Health audit & repair preview (`19eaf5f2`)

### 4. Branding & Core Product Development
- [x] **CORE-01** — Rebrand identity to Joma, isolate data dirs/`joma.db`/installer settings, warm yellow notebook theme (`ac858e5b`)
- [x] **CORE-02** — Add Bangla (`bn`) localization resources (`android`, `desktop`, `ui`), `AppLanguage.BANGLA`, & align `language_labels` across all 20 UI locales (`b7ceb226`)
- [x] **CORE-03** — Redacted diagnostic-bundle export via `DiagnosticRedactor` under `cacheDir/exports/joma-log.txt` (`931e6ada`)
- [ ] **CORE-04** (code exists, not usable in the app) — Named backup profiles (Room migration v30→v31, DAO, repository & migration tests) (`49cc3132`)
- [ ] **CORE-05** (code exists, not usable in the app) — Tags, folder colors, smart collections, folder sizes/counts (Room v31→v32, DAOs, repository & migration tests; UI wiring next) (`228be000`)
- [ ] **CORE-06** (code exists, not usable in the app) — Gallery/media polish: `AudioQueueController` (shuffle/repeat/remove) & `HeicValidator` (ISO BMFF `ftyp` check) + tests (`7cca5f0a`)
- [x] **CORE-07** — Add `CONTRIBUTING.md`, `SECURITY.md`, `PRIVACY.md` (`a4415178`), and `docs/adr/ADR-001..007` (`15f4c9cd`, `38d92465`)

### 5. Security & Privacy Hardening
- [x] **SEC-01** — Integrate macOS Keychain & Linux Secret Service/libsecret via `KeyringCredentialCipher` with explicit logged fallback (`38d92465`)
- [x] **SEC-02** — Versioned AAD hardening: `TDKB` v3 (`38d92465`), `TDE2` / `StreamAadContext` & `ManifestCodec` `tde2:`/`tdk2:` (`3d206d7e`)
- [x] **SEC-03** — Encrypt `IndexSnapshot` with `TDI1` header on encrypted drives & reject plaintext on encrypted drives (`IndexSnapshot.kt`)
- [x] **SEC-04** — Remove silent plaintext fallbacks in `FolderStateSynchronizer.unseal()` (reject unsealed on encrypted drives) & `ProxyRepositoryImpl.unseal()` (reject unsealed pending migration)
- [x] **SEC-05** — Complete logout/wipe: wipe `logs/` & `joma-log.txt`, `VACUUM` after desktop table clear, zero evicted/cleared keys in `FileWrappedKeyRepository`
- [x] **SEC-06** — Fail-closed `BiometricGate` when activity is null, constant-time token lookup in `LocalStreamServer`, verify `isOwnPrivateChannel` before `STORAGE_CHAT_MARKER` in `TdLibTelegramClient.isStorageChat()`, zero `passphrase`/`kek` buffers in `KeyBackupCodec` (`e0e38c1c`), narrow `file_paths.xml` `cache-path` to `clipboard/` & `exports/` (`931e6ada`)
- [ ] **SEC-07** (code exists, not usable in the app) — Encrypted local staging/cache (`EncryptedStagingStore` with `TDE2` per-item AAD & `SecureFileDeleter`) (`3d206d7e`)

### 6. Windows Filesystem Integration
- [x] **FS-01** — Drafted ADRs 004–007 (`docs/adr/`, pending owner sign-off) (`15f4c9cd`)
- [x] **FS-02** — Defined pure `MountService`, `FilesystemOperations`, `StagedWriteRepository` interfaces in `:shared` (`15f4c9cd`)
- [x] **FS-03** — Built authenticated loopback bridge (`127.0.0.1:0`, CSPRNG token, constant-time auth, non-loopback rejection, path validation) & security tests (`cbf060c3`)
- [ ] **FS-04** (code exists, not usable in the app) — Windows mount service foundation: `WinFspDetector`, `DesktopMountService` (with loopback bridge lifecycle & adapter hooks for external WinFsp driver), and unit tests (`1f2b0474`, `74535a56`)
- [ ] **FS-05** (code exists, not usable in the app) — Durable staged write repository (`LocalStagedWriteRepository` with atomic metadata sidecar, restart recovery & tests) (`1f2b0474`, `74535a56`, `12430286`)
- [ ] **FS-06** (code exists, not usable in the app) — `DriveLetterPicker`, WinFsp license attribution (`WinFspDetector.ATTRIBUTION_NOTICE`, `THIRD_PARTY_NOTICES.md`), and `DesktopBackgroundPolicy` optional `mountService` keep-running flow (`1f2b0474`)

### 7. Future Platform Expansion
- [ ] **FUT-01** (code exists, not usable in the app) — Optional self-hosted share-link relay contract (`ShareProvider`, `#fragment` key builder, expiry/revocation & tests) (`1acc70eb`)
- [ ] **FUT-02** (code exists, not usable in the app) — Read-only Telegram chat/channel browser contract & `SelectiveImportPlanner` (zero-bandwidth server-side forward + tests) (`1acc70eb`)
- [ ] **FUT-03** (code exists, not usable in the app) — Multi-account profile isolation model (`AccountProfile`, `AccountStorageLayout`, traversal validation & tests) (`1acc70eb`)
- [ ] **FUT-04** (code exists, not usable in the app) — Linux FUSE mount adapter (`LinuxFuseDetector`, `LinuxFuseMountService` reusing `MountBridgeServer` & tests) (`1acc70eb`)
- [x] **FUT-05** — `ADR-008..011` (AAD versioning, share relay, multi-account isolation, platform capability matrix, macOS FUSE-T/signing/iOS spike & collaboration notes) (`1acc70eb`)

---

## Status Summary
Not release ready. Unchecked items have code that users cannot use yet. See [`AUDIT-2026-12-25.md`](./AUDIT-2026-12-25.md).


## Latest follow-up — 25 December 2026

- **Upload-integrity guard implemented:** commit [c898eea](https://github.com/nhprince/Joma/commit/c898eea19c55efaf035bba6161ba7781ee057fc9) routes plain single-file uploads through UploadVerifier and adds SAMPLED so prefix-only checks cannot authorize automatic source deletion.
- **Safety behavior:** all bytes in a piece must be read back and compared before it is classified VERIFIED. Large pieces that only have their first 1 MiB checked remain SAMPLED; uploads still complete, but the original local copy is retained.
- **Tests added:** full verification of small plain/encrypted pieces, sample-only classification of larger pieces, and a regression case where corruption occurs after the sampled prefix.
- **CI status:** the existing green run predates this source commit. The PR has queued third-party GitHub-app checks, but no Joma Actions workflow run is visible for this commit yet. Do not mark the source patch CI-verified.
- **Next:** implement bounded-memory, chunked full remote read-back verification and its cancellation/cache-cleanup tests. Only then can large-file deleteAfterUpload safely be re-enabled. After that, export Room schema snapshots 31/32 through CI.
