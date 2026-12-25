# Joma — Product & Engineering Plan

> **Status:** Product plan / implementation blueprint  
> **Version:** 1.2  
> **Prepared:** 22 December 2026  
> **Product name:** Joma (selected and locked; legal/domain/app-store clearance remains pending)  
> **Primary foundation:** [`Mahmud0808/TeleDrive`](https://github.com/Mahmud0808/TeleDrive)  
> **Product benchmark:** [Telefy Cloud](https://telefy.cloud/)  
> **Filesystem-integration reference:** [`dimzfrantic/Tele2Drive`](https://github.com/dimzfrantic/Tele2Drive)

---

## 1. Executive decision

We will build a feature-rich, cross-platform personal cloud-drive application on top of **Mahmud0808/TeleDrive**, preserving its Kotlin Multiplatform architecture and mature Telegram storage engine. The product will combine:

1. **TeleDrive's technical foundation:** storage engine, Telegram integration, local database, transfer queue, resumable multipart transfers, backup engine, encryption, file manager, gallery and desktop/Android clients.
2. **Telefy Cloud's product ambition:** polished cloud-drive UX, rich media organization, automation, private vaults, sharing, multi-drive workflows and broader device coverage.
3. **Tele2Drive's filesystem concept:** an optional drive/mount point that appears in the operating system's normal file manager, with Windows File Explorer integration as a first-class requirement.

The product should feel like a complete cloud-storage suite, while remaining local-first: a user's Telegram account is the remote storage provider; the project should not need to operate a mandatory storage server or hold users' Telegram sessions centrally.

### 1.1 Repository choice

**Fork `Mahmud0808/TeleDrive`.** As inspected on 22 December 2026, its repository is Apache-2.0 licensed and already targets Android, Windows, Linux and Apple-Silicon macOS. It uses Kotlin Multiplatform, Compose Multiplatform, Room KMP, TDLib/tdlight, coroutines/Flow and platform-specific background/native integrations. Its current source includes the bulk of the difficult functionality we want.

- Source: <https://github.com/Mahmud0808/TeleDrive>
- License: <https://github.com/Mahmud0808/TeleDrive/blob/master/LICENSE>
- README / architecture: <https://github.com/Mahmud0808/TeleDrive/blob/master/README.md>

### 1.2 How the other projects will be used

- **Telefy Cloud:** feature and UX reference only. We can independently implement similar user-facing capabilities, but must not copy proprietary code, brand assets, wording or private implementation details.
- **Tele2Drive:** filesystem architecture and behavior reference only. Its upstream lineage has restrictive terms that do not clearly authorize public distribution of modified builds. Do **not** copy its source code into this fork without explicit permission and a legal review. Implement our own filesystem adapter using the selected open-source components and documented interfaces.

### 1.3 Product principles

- **Reliability before feature count.** No advanced feature is worth silently losing files.
- **Local-first by default.** The client talks to Telegram directly; optional sharing/web services are separate and self-hostable.
- **Encryption must be real and understandable.** Use authenticated encryption, clear recovery warnings and protected temporary files.
- **Never claim unlimited or guaranteed storage.** Telegram limits, API rules, availability and account restrictions remain outside our control.
- **Preserve upstream compatibility where possible.** Avoid unnecessary changes to the remote manifest, encryption format and database schema.
- **Independent product identity.** New name, package IDs, icons, theme, installer, documentation and release pipeline.
- **Modular delivery.** Keep optional services and native filesystem drivers out of the core storage engine.

---

## 2. Product vision and positioning

### 2.1 Product description

**Joma** is a personal cloud workspace powered by the user's own Telegram account. It provides organized file storage, automatic backup, private encrypted drives, media browsing and playback, resilient transfers, and optional operating-system filesystem integration.

Suggested positioning line:

> **Your files. Your account. Your control.**

Avoid positioning the product as an official Telegram product or implying that Telegram guarantees unlimited capacity, permanent archival or conventional cloud-drive service levels.

### 2.2 Target users

- Individuals who want personal cloud-like storage without creating another storage-provider account.
- Android users who want automatic photo, video and document backup.
- Desktop users who want a normal file manager and optional mounted drive.
- Privacy-conscious users who want client-side encryption and an independent vault per drive.
- Power users who need a robust transfer queue, large-file support and multiple storage workspaces.
- Later: families and small teams who need controlled shared drives.

### 2.3 Product pillars

1. **Drive:** multiple organized storage spaces and fast file management.
2. **Backup:** automatic, scheduled and policy-driven folder backups.
3. **Vault:** client-side encryption, device lock and recoverable key management.
4. **Gallery:** timeline, albums, media preview and streaming.
5. **Transfer Center:** durable queues, pause/resume, retries, verification and diagnostics.
6. **Mount:** optional drive letter / filesystem mount integrated with the local OS.
7. **Share:** controlled links and optional self-hosted relay.
8. **Connect:** Telegram account/channel integration and, later, collaboration.

---

## 3. Scope, priorities and delivery strategy

Priority definitions:

- **P0 — Foundation:** must be correct before the first usable branded beta.
- **P1 — Core product:** required for the first feature-complete public release.
- **P2 — Advanced:** differentiating features after the core is reliable.
- **P3 — Future:** larger integrations or features requiring policy, infrastructure or platform research.

### 3.1 Platform strategy

| Platform | Target | Initial scope | Later scope |
|---|---|---|---|
| Windows 10/11 x64 | P0 desktop | Branded desktop client; Explorer virtual drive; tray; auto-start | Advanced mount cache, context-menu polish, installer signing |
| Android 8+ | P0 mobile | Existing client; backup profiles; gallery; share-sheet; vault | richer automation, widgets/notifications, more importers |
| Linux x64 | P1 desktop | Existing desktop client; FUSE mount path | distro packaging, desktop integration refinements |
| macOS Apple Silicon | P1/P2 desktop | Existing supported desktop client | polished mount integration and signed/notarized releases |
| iOS/iPadOS | P3 | Research and platform feasibility | native client if KMP/Telegram stack and background constraints permit |
| Web | P2/P3 | Public marketing/docs; optional share-link landing pages | optional self-hosted authenticated browser file manager |

**First delivery focus:** Windows + Android. Linux and macOS support should not be broken; they should be kept building and tested as the codebase evolves. iOS is a separate feasibility milestone, not a promise for the first release.

### 3.2 Product tiers

The app should remain useful without any project-operated backend:

- **Core / local-first:** Telegram sign-in, drives, files, backup, encryption, gallery, transfers and filesystem mount.
- **Optional self-hosted services:** public share links, web access, controlled relay downloads and team-drive coordination.
- **No mandatory vendor cloud:** no mandatory user account on our own server, no central storage bucket, and no central storage billing requirement for the basic product.

---

## 4. Feature catalogue

This is the complete feature scope discussed so far. Status reflects the TeleDrive source inspected on 22 December 2026, not an assertion that every existing implementation is production-perfect. Every inherited capability still needs regression tests and security review.

### 4.1 Accounts, authentication and drives

| ID | Feature | Priority | Baseline / work |
|---|---|---:|---|
| ACC-01 | Telegram phone/code and QR sign-in | P0 | Existing; regression-test and polish onboarding |
| ACC-02 | Persistent Telegram session and recovery | P0 | Existing; verify secure storage per OS |
| ACC-03 | Bring-your-own `api_id` / `api_hash` | P0 | Preserve; never bundle shared credentials |
| ACC-04 | Proxy configuration (MTProto/SOCKS5/HTTP where supported) | P1 | Inspect existing proxy seams; improve validation and failover |
| ACC-05 | Multiple Telegram accounts | P2 | New account profiles with isolated sessions, databases, keys and caches |
| DRV-01 | Multiple independent drives/channels | P0 | Existing foundation; test lifecycle and isolation |
| DRV-02 | Create, rename, archive and remove drive from app | P0 | Existing/extend; distinguish unlinking from remote deletion |
| DRV-03 | Per-drive labels, color and icon | P1 | New UX and metadata |
| DRV-04 | Separate Personal, Work, Photos and Vault drives | P1 | Templates on top of drive management |
| DRV-05 | Import/recover drive on a new device | P0 | Existing key/index recovery; test end-to-end |
| DRV-06 | Drive health / status overview | P1 | New presentation over existing storage and transfer metadata |

**Isolation requirement:** every account/drive must have its own Telegram session context, storage-channel reference, local index scope, encryption-key namespace and cache namespace. Switching drives must never accidentally apply one drive's key or settings to another.

### 4.2 File manager and organization

| ID | Feature | Priority | Baseline / work |
|---|---|---:|---|
| FILE-01 | Folder tree, grid/list views, sorting and filtering | P0 | Existing; polish and test at scale |
| FILE-02 | Search by name/type/date/size | P0 | Existing search/query layer; improve ranking and filters |
| FILE-03 | Favorites, hidden and archived items | P1 | Existing; verify semantics and recovery |
| FILE-04 | Trash with restore and retention rules | P0 | Existing; audit deletion paths carefully |
| FILE-05 | Bulk select, copy, move, rename and delete | P0 | Existing; test large batches and failure rollback |
| FILE-06 | Custom folder colors and icons | P1 | New metadata/UI |
| FILE-07 | File/folder tags independent of path | P1 | New Room metadata and smart-filter UI |
| FILE-08 | Recent, largest, newest, media and document smart collections | P1 | New query-backed collections |
| FILE-09 | Folder size and item counts | P1 | New aggregate queries; compute without blocking UI |
| FILE-10 | Duplicate detection using hashes | P1 | Existing hashing/dedup foundations; audit false positives and cross-drive scope |
| FILE-11 | Batch export/download and folder download | P1 | Existing download pieces; improve destination selection and progress |
| FILE-12 | Archive inspection and optional extraction | P1 | Existing archive preview; add safe extract/create workflows |
| FILE-13 | File metadata/details panel | P1 | Extend MIME, dates, dimensions, duration, hash, source and encryption status |
| FILE-14 | In-app forward/import picker from Telegram chats | P2 | New Telegram browse/import experience |

**File operation safety:** move/rename should generally update the local index/manifest without re-uploading file bytes. Copy may create another logical reference when safe. Deleting a local reference must not delete an original Telegram message unless the user explicitly chooses a remote delete operation and the app verifies there are no other references.

### 4.3 Backup and automation

| ID | Feature | Priority | Baseline / work |
|---|---|---:|---|
| BKP-01 | Select folders for backup | P0 | Existing Android/desktop backup engine |
| BKP-02 | Automatic background backup | P0 | Existing schedulers/workers; validate OS restrictions |
| BKP-03 | Multiple backup profiles | P1 | New named profiles with isolated rules |
| BKP-04 | Schedule: manual, interval and daily time | P1 | Extend scheduler UI and persisted rules |
| BKP-05 | Include/exclude patterns and hidden-file rules | P1 | Existing exclusion model; complete coverage and previews |
| BKP-06 | Per-folder backup policy: replace or retain versions | P1 | Existing capability; expose clearly and test restore |
| BKP-07 | Network conditions: Wi-Fi-only / allow metered | P1 | Existing network monitor/policy; improve user controls |
| BKP-08 | Power conditions: charging/battery-saving rules | P1 | Existing power monitor; platform-specific validation |
| BKP-09 | Camera, Pictures, Downloads, Documents and custom folders | P0/P1 | Standard paths + custom folder permissions |
| BKP-10 | WhatsApp media backup | P1 | User-selected folder/document-tree access; avoid hard-coded paths where restricted |
| BKP-11 | Windows folder watcher and scheduled scan | P1 | Existing desktop watcher; add robust reconciliation and debounce |
| BKP-12 | Backup history and per-file status | P1 | Existing session records; present understandable reports |
| BKP-13 | Safe Free Up Space after backup | P1 | Existing cleanup components; strengthen verification and consent |
| BKP-14 | Import Google Photos Takeout with JSON metadata | P2 | New importer; preserve capture time, albums and sidecar association |
| BKP-15 | Backup rules by file type, max size and date | P2 | New profile policy controls |
| BKP-16 | Backup empty folders and folder structure | P1 | Verify manifest and empty-folder persistence |

**Free Up Space invariant:** the local original may only be removed after the remote upload is completed, the remote object/parts have been verified, the metadata/index is committed, the file is still the same file that was scanned, and the user has explicitly enabled/confirmed cleanup. Failed, interrupted, unverified, changed or ambiguous files remain local.

### 4.4 Transfer Center and reliability

| ID | Feature | Priority | Baseline / work |
|---|---|---:|---|
| XFR-01 | Persistent upload/download queue | P0 | Existing Room transfer queue |
| XFR-02 | Pause/resume/cancel | P0 | Existing; verify every state transition |
| XFR-03 | Resume after application/device restart | P0 | Existing; validate single-part and multipart behavior |
| XFR-04 | Multipart files beyond Telegram per-message limit | P0 | Existing; test boundaries and failures |
| XFR-05 | Parallel transfer concurrency control | P1 | Existing configurable queue concurrency; expose safe setting |
| XFR-06 | Priority queue and per-drive queues | P1 | Extend scheduler and UI |
| XFR-07 | Retry with exponential backoff and Telegram FloodWait compliance | P0 | Existing pacing/error handling; test server-provided wait durations |
| XFR-08 | Network/bandwidth controls | P1 | New global/per-drive limits and metered policy |
| XFR-09 | Transfer speed, ETA, current stage and error explanations | P1 | Existing events; improve observability |
| XFR-10 | Upload verification and corruption detection | P0 | Existing verifier; define verified/unverified/damaged statuses |
| XFR-11 | Automatic retry/recovery of damaged uploads | P1 | Extend existing damaged-upload handling |
| XFR-12 | Queue filters, history and clear completed | P1 | Existing transfer DAO; UX improvements |
| XFR-13 | Export diagnostic bundle with secrets redacted | P1 | New support tool |
| XFR-14 | Transfer scheduler that avoids UI blocking | P0 | Preserve coroutine/background architecture |

Transfer errors must be actionable: rate-limit wait, network unavailable, proxy error, source file changed, insufficient local space, permission lost, Telegram file missing, encryption key unavailable, or integrity verification failed.

### 4.5 Encryption, vault and device security

| ID | Feature | Priority | Baseline / work |
|---|---|---:|---|
| SEC-01 | Optional client-side AES-256-GCM file encryption | P0 | Existing authenticated framed encryption; audit design and implementation |
| SEC-02 | Encrypted metadata/manifests and names | P0 | Existing manifest codec; preserve compatibility |
| SEC-03 | Independent encryption key per drive | P0 | Existing DriveKeys foundation; test strict isolation |
| SEC-04 | Passphrase-protected key backup/recovery | P0 | Existing; improve recovery UX and tests |
| SEC-05 | OS-protected local credential storage | P0 | Existing platform wrappers; validate keyring/DPAPI/Keystore behavior |
| SEC-06 | Private Vault with separate lock and timeout | P1 | New user-facing vault policy atop per-drive keys |
| SEC-07 | Biometric unlock where platform supports it | P1 | Existing Android biometric gate; desktop platform-specific research |
| SEC-08 | Automatic vault lock after inactivity/backgrounding | P1 | New policy and state handling |
| SEC-09 | Encrypted local cache and temporary upload/download files | P0 | Critical gap to audit; protected scratch/staging design |
| SEC-10 | Secure logout / local data wipe | P1 | Existing wiper; make scope explicit and test |
| SEC-11 | Screenshot blocking on supported mobile surfaces | P2 | Android platform feature; not universally enforceable |
| SEC-12 | Per-folder encryption policy | P2 | Requires compatible metadata/key model; avoid ambiguous mixed encryption |
| SEC-13 | Security audit and threat model | P0 | Required before beta |

**Cryptographic rules:** use authenticated encryption; never introduce AES-CTR-only encryption for new formats. Use unique nonces/IVs correctly, bind chunk index/order/final markers as authenticated data, version every format, and ensure tampered/truncated/reordered chunks are rejected. Key backup must be recoverable only with the user's passphrase. Never log credentials, auth tokens, passphrases, raw keys, decrypted manifests or private file paths unnecessarily.

### 4.6 Gallery, media and previews

| ID | Feature | Priority | Baseline / work |
|---|---|---:|---|
| MED-01 | Photo/video timeline grouped by date | P0/P1 | Existing gallery data model; UX polish |
| MED-02 | Albums and hidden/archived albums | P1 | Existing album query model |
| MED-03 | Favorites album | P1 | Existing repository feature |
| MED-04 | Image viewer with zoom and navigation | P0 | Existing preview/viewer |
| MED-05 | HEIC/HEIF previews | P1 | Validate decoders across OSes |
| MED-06 | RAW photo metadata/previews | P2 | Add supported formats incrementally |
| MED-07 | Video streaming with seeking | P0 | Existing Telegram media data source/player; verify encrypted multipart streams |
| MED-08 | Audio player, queue, play-all and shuffle | P1 | Extend player and playlist state |
| MED-09 | Captions, subtitles, audio tracks and quality controls | P1 | Existing desktop/mobile player; improve parity |
| MED-10 | Remember playback position and resume | P1 | Existing persistence foundation; validate cross-device semantics |
| MED-11 | PDF, text and document preview | P1 | Existing previews; large-file memory/security tests |
| MED-12 | ZIP/TAR content preview and extraction | P1 | Existing archive UI; safe extraction rules |
| MED-13 | Thumbnail rebuild and cache controls | P1 | Existing thumbnail store; UI and failure recovery |
| MED-14 | Slideshow and media export | P2 | New UX |
| MED-15 | On-device face grouping | P3 / policy gate | Do not implement for Telegram-derived data until Telegram API terms and applicable law have been reviewed; no model training on Telegram data |

### 4.7 Sharing and publishing

| ID | Feature | Priority | Baseline / work |
|---|---|---:|---|
| SHR-01 | Native Android share-sheet import | P0 | Existing pending-share/import path |
| SHR-02 | Share file through Android/desktop system | P1 | Existing share hooks; improve behavior |
| SHR-03 | Public share links | P2 | Requires optional backend/relay or user-hosted service |
| SHR-04 | Private encrypted links | P2 | Client-side encryption; decryption key should remain in URL fragment/client, never server logs |
| SHR-05 | Link expiry and instant revocation | P2 | Backend metadata and enforcement required |
| SHR-06 | Optional password and max-download count | P2 | Backend enforcement; rate limiting and audit log |
| SHR-07 | Share history and access statistics | P2 | Backend metadata; disclose what is collected |
| SHR-08 | Self-hosted share service | P2 | Documented container/service and minimal API |
| SHR-09 | Telegram-native forwarding to Saved Messages/chats | P1/P2 | Prefer server-side forwarding when supported; preserve original message semantics |

**Sharing architecture:** keep share links out of the core Telegram-storage engine. Define a `ShareProvider` interface. A self-hosted relay can store link metadata and deliver encrypted bytes or proxy Telegram downloads. The relay must not receive private decryption keys. For encrypted links, the client should place the key in the URL fragment or another client-only secret channel. Add expiry, revocation, abuse throttling, download counters, content-size limits and privacy disclosures.

### 4.8 Telegram integration and discovery

| ID | Feature | Priority | Baseline / work |
|---|---|---:|---|
| TLG-01 | Private storage channel management | P0 | Existing |
| TLG-02 | Import existing Telegram documents from Saved Messages/chats/channels | P1 | Existing import foundations; improve selection UX |
| TLG-03 | Browse joined chats/channels read-only | P2 | New conversation browser |
| TLG-04 | Select files from a chat and import into a chosen drive/folder | P2 | New picker; avoid unnecessary download/re-upload where Telegram server-side forwarding permits |
| TLG-05 | Proxy support and connection diagnosis | P1 | Extend existing proxy support |
| TLG-06 | Telegram message reconciliation and missing-file detection | P0 | Existing sync/reconciliation; harden |
| TLG-07 | Account/device/session diagnostics | P1 | New safe status display |

### 4.9 Collaboration and shared drives

| ID | Feature | Priority | Baseline / work |
|---|---|---:|---|
| COL-01 | Shared drive backed by Telegram group/channel | P3 | New; design after single-user model stabilizes |
| COL-02 | Roles: owner/admin/editor/viewer | P3 | New permission model |
| COL-03 | Invite/manage/remove members | P3 | Telegram group/channel permission integration |
| COL-04 | Uploader attribution and activity history | P3 | Metadata/manifest addition |
| COL-05 | Conflict resolution and concurrent edits | P3 | New merge policy and UI |
| COL-06 | Key distribution and revocation for encrypted shared drives | P3 | Separate cryptographic design review |

Shared drives are not merely folders with a channel ID. The design must account for Telegram permissions, user removal, key rotation, manifest ownership, simultaneous operations and the fact that revoking a member cannot erase copies they already downloaded.

### 4.10 Operating-system filesystem integration

This is a **major product requirement**, not a minor convenience feature.

| ID | Feature | Priority | Baseline / work |
|---|---|---:|---|
| FS-01 | Windows drive letter in File Explorer (e.g. `M:`) | P0/P1 | New adapter using WinFsp plus local authenticated filesystem bridge |
| FS-02 | Linux mount point using FUSE | P1 | New adapter using FUSE/rclone-compatible bridge |
| FS-03 | macOS mount point | P2 | Research supported filesystem framework/mount helper and packaging |
| FS-04 | Custom mount location/drive letter/volume label | P1 | New settings |
| FS-05 | Read-only and read/write modes | P0 | Define safe semantics |
| FS-06 | Streaming range reads and seeking | P0 | Map filesystem reads to Telegram ranged downloads |
| FS-07 | Atomic write/close/commit semantics | P0 | Stage writes locally; publish only after complete upload + verification |
| FS-08 | Disk cache policy and cache size/location | P1 | Protected cache; cache can be disabled only where semantics remain safe |
| FS-09 | Background write-back/retry and restart recovery | P1 | Persist mount write queue and staging records |
| FS-10 | Open-file/lock/rename/delete semantics | P1 | Explicitly map OS operations to core use cases |
| FS-11 | Tray mount/unmount/status controls | P1 | Use existing desktop shell/tray |
| FS-12 | Startup mount and clean unmount | P1 | Platform-specific lifecycle and recovery |

#### Filesystem design recommendation

Implement a separate adapter between the native filesystem and the existing TeleDrive repositories/use-cases. The adapter must not create a second storage engine or a second Telegram manifest format.

Recommended first implementation to evaluate:

1. **Filesystem adapter:** WinFsp on Windows; FUSE on Linux; macOS-specific option after feasibility testing.
2. **Local bridge:** authenticated WebDAV or a purpose-built local protocol that maps filesystem operations to TeleDrive's file/folder use-cases.
3. **Transport:** bind only to `127.0.0.1`, choose a random local port, generate a per-mount bearer token, and keep the token out of process command-line arguments and logs.
4. **Read path:** support `GET`, `HEAD`, byte ranges and metadata listing; stream reads from Telegram without downloading the entire file when possible.
5. **Write path:** stage incoming data in a controlled local scratch/cache area; on close, upload multipart pieces, verify them, then atomically publish the manifest/index update. Do not expose an incomplete file as a completed remote object.
6. **Rename/move:** update the metadata/index when possible; do not re-upload content unnecessarily.
7. **Delete:** use the app's reference-counted delete/trash logic. Do not delete Telegram messages if other logical files still reference them.
8. **Offline behavior:** show unavailable/offline state and preserve local staged writes. Never report a successful remote commit while data is only in cache.

**Important:** direct streaming writes without a local staging file can conflict with random writes, seeks, sparse writes and filesystem flush semantics. Start with a safe staged-write model. A low-disk “direct” mode can be added only after the adapter's semantics are proven. Make cache behavior explicit and visible.

**Windows acceptance target:** after mounting, a named drive letter appears in Explorer. Users can browse remote folders, copy files in/out, open supported media, rename/move items and unmount cleanly. Test in normal user permissions and document the WinFsp driver requirement and installer behavior.

### 4.11 Web, integrations and future platform work

| ID | Feature | Priority | Scope |
|---|---|---:|---|
| WEB-01 | Product landing page and documentation | P1 | Static hosting; no account/session handling |
| WEB-02 | Share-link landing/download pages | P2 | Part of optional share service |
| WEB-03 | Browser file manager | P3 | Optional; requires careful session custody architecture |
| PLAT-01 | iOS/iPadOS client | P3 | Feasibility spike for Telegram library, background upload and platform APIs |
| PLAT-02 | Windows Explorer context-menu integration | P2 | Optional shell integration after core mount works |
| PLAT-03 | Linux desktop notifications/autostart integration | P1 | Existing desktop foundation |
| PLAT-04 | macOS menu bar/autostart integration | P2 | Existing desktop foundation; polish |

**Web security decision:** do not put Telegram session strings or user decryption keys into a mandatory central service. A web client, if developed, must have a documented threat model. Prefer local browser access, user-hosted services or a client-held authorization model. Do not build server-side decryption into the default architecture.

---

## 5. Technical architecture

### 5.1 Keep the TeleDrive architecture

Retain the current Clean Architecture / MVVM boundaries:

- `shared/src/commonMain`: domain contracts, models, interfaces and platform-neutral logic.
- `shared/src/jvmCommonMain`: JVM storage/Telegram/crypto/transfer implementations used by desktop and Android where appropriate.
- `android/`: Android services, WorkManager, Keystore, MediaStore, biometric and share-sheet integration.
- `desktop/`: desktop shell, DPAPI/local key integration, filesystem/mount adapter, tray, background schedulers and packaging.
- `ui/`: shared Compose UI and view models.

Do not replace Compose Multiplatform with a React/Electron shell. A separate web UI may use web technologies later, but the native client should preserve its current shared codebase.

### 5.2 Existing modules to inspect and reuse

Exact paths should be reconfirmed against the checked-out fork before work begins. Important existing areas include:

| Existing area | Representative source paths | Reuse / extension |
|---|---|---|
| Telegram abstraction/client | `shared/src/commonMain/.../core/telegram/TelegramClient.kt`; platform `TdLibTelegramClient.kt` files | Preserve abstraction and credential/session handling |
| Transfer engine | `shared/src/jvmCommonMain/.../core/transfer/PartUploader.kt`, `PartDownloader.kt`, `TransferExecutor.kt`, `TransferQueueDrainer.kt` | Add tests, repair/retry diagnostics and filesystem integration |
| Upload verification | `.../core/transfer/UploadVerifier.kt` | Make integrity status a required input to cleanup/commit |
| Encryption | `.../core/crypto/StreamCrypto.kt`, `DriveKeys.kt`, `PassphraseKdf.kt`, key repositories | Preserve format; audit nonce/key handling and protected scratch files |
| Manifest | `.../data/remote/telegram/ManifestCodec.kt` | Version changes; maintain forward/backward compatibility |
| Local DB | `shared/src/commonMain/.../data/local/dao/` and entities | Add schema migrations only when needed |
| Backup engine | `.../data/repository/BackupRepositoryImpl.kt`; Android workers; desktop watchers | Add profiles and robust rules |
| File/gallery queries | `.../FileRepositoryImpl.kt`, `FileQueryBuilder.kt` | Add tags, smart collections and new filters |
| Media streaming | `core/media/`, Android streaming service, desktop `MediaStreamServer.kt` | Preserve ranged/fragmented streaming and encrypted seeking |
| Security / app lock | `core/security/`, Android `BiometricGate.kt` | Extend vault lock and clear-on-lock behavior |
| Platform schedulers | Android `core/transfer/` workers; desktop `transfer/` schedulers | Keep transfer engine independent of UI lifecycle |

### 5.3 Proposed new modules / interfaces

Add modules behind interfaces instead of tightly coupling features to Telegram:

- `FilesystemProvider` / `MountService`: mount, unmount, status, mount options and health.
- `FilesystemOperations`: list/stat/readRange/stageWrite/commitWrite/move/copy/trash/restore.
- `StagedWriteRepository`: durable staging state, temp path, expected size, checksum, commit status and recovery state.
- `BackupProfileRepository`: named profiles, source roots, exclusions, schedule and policy.
- `StorageHealthRepository`: index audit, missing remote parts, orphan references, cache usage and verification summaries.
- `VaultPolicyRepository`: drive/folder encryption rules, lock timeout and protected cache settings.
- `ShareProvider`: create/revoke/resolve link; optional backend implementation.
- `AccountProfileRepository`: multiple Telegram account contexts and isolated state.
- `ChatImportRepository`: read-only chat listing and import/forward workflows.

### 5.4 Filesystem adapter architecture

```text
Windows Explorer / Linux file manager / macOS Finder
                      |
           WinFsp / FUSE / macOS mount layer
                      |
          Filesystem adapter (new module)
                      |
     Authenticated local bridge (loopback only)
                      |
        TeleDrive application use-cases
                      |
   Room index + transfer queue + encryption + media
                      |
          Telegram client / private channels
```

Keep the native adapter thin. It should translate OS filesystem operations into the same domain operations used by the app. The bridge must never bypass the transfer engine, manifest codec, encryption or integrity verifier.

#### Required filesystem semantics

- `stat` / attributes, directory listing and stable virtual file IDs.
- `read` with offset/length, including cross-part reads.
- `write` to local staging, including random write/seek behavior if the OS requests it.
- `flush` and `close` with explicit durable/remote commit distinction.
- `mkdir`, `rmdir`, rename/move and copy.
- Delete-to-trash vs permanent remote delete.
- Case sensitivity/case preservation policy and Windows reserved-name handling.
- Unicode path normalization and safe path traversal rejection.
- Open-handle semantics when a file is renamed or deleted.
- Correct timestamps, size and content type.
- Cancellation when the OS closes a handle or user cancels a transfer.

#### Mount profiles

- **Read-only:** lowest risk; suitable for initial integration test.
- **Read/write with protected staging:** recommended first production mode.
- **Read/write with persistent disk cache:** faster repeated access and local writes; must expose cache usage and cleanup policy.
- **Low-cache/direct mode:** future optimization only; do not ship until random-write and interrupted-transfer behavior pass tests.

Do not advertise fake “infinite” capacity. If the OS requires volume size/free-space information, show a configurable virtual capacity or a clearly labeled estimate, and explain that it is not a Telegram quota or guaranteed available space.

### 5.5 Local bridge security

- Bind explicitly to `127.0.0.1` (IPv4 and/or IPv6 loopback only).
- Use an unpredictable per-mount token; rotate on remount.
- Keep credentials out of command-line arguments, crash dumps and ordinary logs.
- Restrict accepted methods and validate canonicalized paths to prevent traversal.
- Reject requests from non-loopback peers even if they possess a stale token.
- Set conservative timeouts, body-size limits and concurrency controls.
- Store any bridge config containing secrets with restrictive OS permissions.
- Close the listener and revoke token on unmount/shutdown.

### 5.6 Database, metadata and compatibility

- Preserve existing TeleDrive tables and remote manifest format unless an audited migration is required.
- All Room schema changes require explicit migrations and migration tests.
- All remote manifest changes require versioning and compatibility tests against older clients.
- Include unknown-field preservation where the existing codec supports it.
- Keep local metadata as a cache/index that can be reconstructed or repaired from remote manifests where possible.
- Never treat a local index write as proof that a Telegram upload succeeded.
- Use idempotency keys/transfer IDs to prevent duplicate commits after retries.

---

## 6. UX and branding plan

### 6.1 Product name and identity

The product name is **Joma (জমা)**. The project owner has selected and locked this name for development. It uses a familiar Bangla word associated with keeping, saving or accumulating things, giving the product a simple and approachable identity.

- Use **Joma** as the primary written brand name. Do not append generic words such as “Cloud” or “Drive” unless the project owner explicitly approves a product-line variant.
- GitHub organization/repository availability.
- Domain and social handle availability.
- Trademark conflicts and app-store naming.
- Telegram API naming and branding requirements.

Do not use Telegram's official logo as the app logo or imply endorsement. Clearly state that the product is independent and uses Telegram's API.

### 6.2 Visual direction

- Premium, clean, minimal, modern and consistent across desktop/mobile.
- Deep navy / neutral background options with indigo, blue and cyan accents.
- Light and dark themes.
- Subtle glass effects used selectively; prioritize contrast and accessibility over blur.
- Clear Drive, Backup, Gallery, Vault, Transfers and Settings navigation.
- Consistent iconography, spacing, typography, empty states and error states.
- Responsive desktop layouts with keyboard navigation and useful density controls.

### 6.3 Main navigation proposal

1. **Home** — drive overview, storage health, recent activity and backup summary.
2. **Drives** — drive switcher and file manager.
3. **Gallery** — photo/video/audio timeline and albums.
4. **Backups** — profiles, sources, schedules, history and Free Up Space.
5. **Transfers** — active, paused, failed and completed operations.
6. **Vault** — protected drives, unlock and key-recovery state.
7. **Shares** — created links and revocation controls (only when share service configured).
8. **Settings** — accounts, proxies, appearance, cache, mount, security and diagnostics.

### 6.4 Onboarding

- Explain that the user connects their own Telegram account.
- Ask for their own API ID/hash; never use official client credentials.
- Offer QR and phone-code login where supported.
- Explain normal storage vs encrypted drive behavior.
- Make passphrase recovery consequences explicit before enabling a vault.
- Offer to create the first drive and choose initial backup folders.
- Explain the optional filesystem driver requirement on Windows.
- Explain that Free Up Space is opt-in and only deletes verified backups.

### 6.5 Localization

- English and Bangla should be first-class languages.
- Preserve existing translations where maintainable, but centralize strings and avoid hard-coded text.
- Number/date/size formatting should follow locale.
- Do not translate cryptographic warnings into ambiguous language; use reviewed terminology.

---

## 7. Data safety and security requirements

These are product invariants, not optional polish.

### 7.1 Data-loss prevention

1. Never delete a local source before successful remote upload and verification.
2. Never publish a completed file entry before all required remote parts are stored and recorded.
3. Never delete remote parts before the new manifest/index reference is durable.
4. Never delete a remote message if another file reference still uses it.
5. Keep interrupted writes recoverable or explicitly mark them as incomplete; never present staged bytes as remotely backed up.
6. Make destructive operations require clear confirmation and explain whether deletion affects only the app index, local source, Telegram message or all references.
7. Maintain a recoverable trash state and test restore paths.
8. Preserve failed cache/staging records if cleanup cannot prove they are safe to remove.

### 7.2 Threat model

Protect against:

- Lost/stolen device with local data directory access.
- Malicious local process attempting to access the loopback bridge.
- Leaked Telegram API credentials or session strings.
- Modified/tampered/truncated/reordered encrypted chunks.
- Stale or corrupted local index.
- Concurrent changes from multiple devices.
- Partial upload and network interruption.
- Accidental deletion and duplicate references.
- Malicious share-link enumeration or abuse.

Document out-of-scope guarantees clearly: a compromised OS/user account, keylogger, unlocked device, or user sharing their own decryption key cannot be fully protected by the app. Telegram account suspension, API limits and service outages are external dependencies.

### 7.3 Privacy and Telegram API compliance

Before release, review the current Telegram API Terms of Service and API documentation. At minimum:

- Register our own Telegram API application and keep its API hash secret.
- Clearly disclose Telegram API usage and the unofficial relationship.
- Do not use Telegram's official app identity/logo in a misleading manner.
- Disclose any monetization and optional backend services.
- Do not scrape, resell or repurpose Telegram data in ways prohibited by Telegram's terms.
- Do not implement face recognition, model training or other AI/ML processing on Telegram-derived data unless a current legal/API policy review explicitly confirms it is permitted. The default plan defers face grouping.
- Provide a privacy policy explaining what data stays local, what is sent to Telegram, and what optional self-hosted sharing services can see.

References:
- Telegram API Terms: <https://core.telegram.org/api/terms>
- Telegram API documentation: <https://core.telegram.org/api>
- Telegram FAQ: <https://telegram.org/faq>

### 7.4 Third-party licenses and distribution

- Preserve TeleDrive's Apache-2.0 license and notices in the fork.
- Maintain a third-party dependency inventory and license report.
- Review TDLib (BSL-1.0), tdlight and all packaging/native dependencies separately; do not assume the project's top-level license overrides dependency terms.
- WinFsp, FUSE, rclone and macOS filesystem components each have their own license, distribution and installer obligations.
- Do not copy Tele2Drive code, icons, copy, name or other assets into the fork without explicit permission. Reimplement the integration based on documented protocols and properly licensed dependencies.
- Keep a `THIRD_PARTY_NOTICES.md` and release-time SBOM/license scan.

---

## 8. Milestone roadmap

Milestones are deliverable-based, not fixed calendar promises. Each phase ends with a review and test gate. Avoid implementing new modules while the existing baseline is not reproducible.

### Phase 0 — Repository intake and baseline audit (P0)

**Goal:** understand the code and prove that an untouched fork builds and tests.

Tasks:

- Fork `Mahmud0808/TeleDrive` into the chosen GitHub account/organization.
- Keep the original repository as the `upstream` remote; use a separate `origin` for the new fork.
- Record upstream commit SHA and release version used as the baseline.
- Clone cleanly and document JDK, Gradle, Android SDK/NDK, Node/tools if any, and platform prerequisites.
- Verify Android debug APK, desktop builds, and the shared, UI, desktop, and Android unit tests through GitHub Actions (Joma's primary build and test environment).
- Record all existing failures without changing product code.
- Map the storage path from UI → use-case → repository → Telegram client → manifest/transfer → Room.
- Inventory all license notices and native binaries.
- Inspect current open issues/known limitations, especially sync, encryption cache, large files, Windows packaging and API rate limits.

**Exit criteria:** a clean checkout builds and passes baseline verification in GitHub Actions; baseline tests are reproducible; the agent has produced an architecture map and risk register.

### Phase 1 — Branding shell and project hygiene (P0)

**Goal:** create an independent product identity without destabilizing storage.

Tasks:

- Keep **Joma** as the product name across the app, repository, documentation and release assets. Before public launch, verify domain, social-handle, trademark and app-store availability. If a material conflict is found, bring it to the project owner for a decision; do not silently rename the product.
- Change application labels, package/bundle IDs, icons, splash, installer metadata and release metadata.
- Keep upstream copyright/Apache notices and attribution.
- Add `CONTRIBUTING.md`, `SECURITY.md`, `PRIVACY.md` draft, `THIRD_PARTY_NOTICES.md` and development docs.
- Add CI for Kotlin/Gradle tests, Android debug build and desktop build.
- Add crash-safe, secret-redacted logging and a diagnostics export.
- Establish design tokens and navigation direction; avoid a full UI rewrite in this phase.

**Exit criteria:** branded debug builds launch, sign-in still works, data directories are isolated from upstream TeleDrive, and tests pass.

### Phase 2 — Reliability, integrity and recovery hardening (P0)

**Goal:** make the existing core trustworthy before feature expansion.

Tasks:

- Multipart boundary tests around Telegram file-size limits and very large files.
- Upload-source mutation detection while an upload is in progress.
- Transfer queue state-machine audit: queued/running/paused/failed/cancelled/completed.
- Rate-limit and FloodWait tests using server-provided wait time.
- Network drop/reconnect tests.
- Upload verifier tests for plain and encrypted objects.
- Index/manifest consistency checker and read-only audit report.
- Safe repair/rebuild flow with preview and explicit confirmation.
- Cross-device concurrent rename/move/delete conflict tests.
- Orphan-message reconciliation and reference-count checks.
- Cache/staging cleanup audit; do not delete uncertain data.
- End-to-end restore on a fresh install/device with encrypted and unencrypted drives.

**Exit criteria:** no known data-loss path remains untriaged; all P0 transfer, verification, backup-cleanup and restore tests pass; unrecoverable cases are clearly surfaced.

### Phase 3 — Core cloud-drive UX (P0/P1)

**Goal:** ship a polished daily-use file manager.

Tasks:

- Redesign home dashboard and drive switcher.
- Improve file manager, selection, batch operations and details panel.
- Add folder colors/icons, favorites, tags and smart collections.
- Improve search filters and paging for large libraries.
- Improve trash/restore, recently opened and largest-file views.
- Improve archive preview and extraction safety.
- Add Storage Health Center with index, remote-reference and cache health.

**Exit criteria:** users can organize a large drive, search and perform bulk operations without UI stalls or unintended remote deletes.

### Phase 4 — Windows filesystem integration (P0/P1)

**Goal:** make the drive appear as a separate Windows drive in File Explorer.

Tasks:

1. Write an interface/ADR for `MountService`, `FilesystemOperations` and `StagedWriteRepository`.
2. Build a read-only proof of concept using WinFsp and the TeleDrive repository layer.
3. Add the loopback bridge with random port, per-mount token and strict request validation.
4. Implement `stat`, list, `GET`, `HEAD` and byte-range reads.
5. Implement staged `PUT` writes with durable local state.
6. On close/flush, enqueue upload, verify remote parts, and atomically publish manifest/index.
7. Implement folder create, rename, move, copy and safe delete-to-trash.
8. Implement unmount, restart recovery and pending-write indicators.
9. Add optional persistent cache and configurable location/size.
10. Build installer flow for WinFsp dependency; explain requirement and uninstall behavior.
11. Add tray controls, drive-letter selection, volume label and auto-mount option.
12. Test real Explorer interactions, Office/document opens, media seeking, large-file copy, cancellation and sleep/resume.

**Exit criteria:** a mounted drive letter works for normal browse/copy/open/move operations; incomplete uploads are never shown as completed; app/driver crashes do not silently lose staged files; clean unmount works.

**Do not ship:** fake infinite free-space numbers, unsafe direct-write mode, or auto-delete of local source files from mounted uploads.

### Phase 5 — Backup profiles and space recovery (P1)

**Goal:** make backup control comparable to mature personal-cloud apps.

Tasks:

- Named backup profiles and profile dashboard.
- Multiple source roots per profile.
- Include/exclude patterns and hidden-file handling.
- Replace-vs-version policy per profile/folder.
- Schedule, Wi-Fi/metered, charging/battery and manual controls.
- Backup session history and per-file state.
- Android Camera/Photos/Downloads/Documents and custom-folder presets.
- Desktop folder watcher + periodic full reconciliation.
- Free Up Space preview, verified deletion and restore UX.
- Google Photos Takeout importer spike with JSON metadata pairing.

**Exit criteria:** a user can configure independent backup profiles and trust that source deletion only happens after remote verification.

### Phase 6 — Vault and privacy controls (P1)

**Goal:** deliver a clear, robust protected-storage experience.

Tasks:

- Validate per-drive key isolation and migration behavior.
- Private Vault creation and unlock flow.
- Automatic lock timeout and background lock behavior.
- OS biometric integration where supported.
- Encrypt/decrypt scratch and cache files; prevent readable leftovers after cancellation/crash.
- Secure logout and local wipe scopes.
- Passphrase strength/recovery warnings and key backup diagnostics.
- Add security tests and independent review before claiming strong E2EE.

**Exit criteria:** each drive's key is isolated; recovery has been tested on a fresh device; protected temporary files are not left readable; threat model is published.

### Phase 7 — Gallery, media and advanced previews (P1)

**Goal:** deliver a polished media-centric experience.

Tasks:

- Improve timeline, albums, favorites and archive/hidden views.
- Add supported HEIC/RAW preview paths.
- Improve audio queue, play-all, shuffle and background controls.
- Improve video quality/track selection and subtitle handling where supported.
- Persist playback position and restore it safely.
- Improve PDF/text/ZIP/TAR preview and extraction.
- Add thumbnail rebuild and cache controls.
- Benchmark large libraries and low-memory devices.

**Exit criteria:** gallery paging remains responsive at large scale, media can seek in multipart/encrypted files, and preview failures fall back cleanly.

### Phase 8 — Sharing service (P2)

**Goal:** implement controlled links without making the app depend on our own hosted service.

Tasks:

- Define provider API and threat model.
- Build optional self-hosted share relay (minimal API, database and download endpoint).
- Add random unguessable share tokens, expiry, revocation and optional password/download limits.
- Implement encrypted link payload where key is delivered client-side only.
- Add abuse protections, rate limits, logs minimization and admin controls.
- Add share creation/management UI and link landing page.
- Document hosting, backups, secrets, upgrades and removal.

**Exit criteria:** links can be created, revoked and expired; server operators cannot decrypt private-link payloads; no Telegram session or file decryption key is stored by default.

### Phase 9 — Telegram discovery, accounts and collaboration (P2/P3)

**Goal:** add power-user and team workflows.

Tasks:

- Read-only joined-chat/channel browser.
- Selective import picker targeting a chosen drive/folder.
- Multi-account profiles with strict state isolation.
- Shared-drive research using Telegram group/channel permissions.
- Role/permission mapping and uploader attribution.
- Key distribution, revocation and collaboration conflict model.
- Implement only after security and manifest schema reviews.

**Exit criteria:** importing chats is safe and explicit; account switching cannot mix data; collaboration permissions are enforced by both the app and Telegram where possible.

### Phase 10 — Linux/macOS mount, web and iOS feasibility (P2/P3)

**Goal:** extend platform coverage without destabilizing the shared engine.

Tasks:

- Linux FUSE mount integration and packaging.
- macOS mount technology evaluation and signed/notarized packaging research.
- Optional browser file manager architecture and threat model.
- iOS feasibility spike for Telegram library availability, background transfer limits, file-provider APIs and encryption portability.
- Document capability differences by platform.

**Exit criteria:** each platform has a tested support matrix and a release path; unsupported features are clearly marked instead of silently degraded.

### Phase 11 — Public beta and stable release (P1/P2)

**Goal:** make the product installable, supportable and maintainable.

Tasks:

- CI release matrix for Windows installer/portable, Android APK/AAB, Linux packages and macOS package where supported.
- Code signing/notarization plan and reproducible build metadata.
- Privacy policy, terms, security contact and support guide.
- Storage, encryption and recovery documentation.
- Migration guide from upstream TeleDrive if remote format is compatible.
- Beta channel, issue templates and user diagnostics.
- Release checklist and rollback strategy.

**Exit criteria:** clean install/upgrade/uninstall/recovery tested on supported platforms; notices and licenses included; no known critical data-loss or security issue open.

---

## 9. Testing strategy and release gates

### 9.1 Test layers

- **Unit tests:** naming, file parts, crypto framing, KDF, manifest codecs, conflict resolution, backup decisions, filters, tags and path normalization.
- **Repository tests:** Room DAOs, migrations, transactions, reference counts, trash and transfer states.
- **Transfer tests:** multipart boundary sizes, source mutation, upload cancellation, pause/resume, FloodWait, connection drop, verification and recovery.
- **Filesystem tests:** protocol methods, range reads, random writes, staging, commit, move, copy, delete, lock/open-handle behavior and Unicode paths.
- **Integration tests:** fake Telegram client for deterministic tests; real Telegram account smoke tests kept opt-in and never run in public CI with user secrets.
- **Cross-device tests:** two desktop clients and Android client editing the same drive; index convergence and conflict handling.
- **Security tests:** auth token rejection, non-loopback bind check, path traversal, malformed HTTP requests, tampered crypto frames, secret redaction and cache inspection.
- **UI tests:** onboarding, drive switcher, vault lock, backup profiles, transfer retry, gallery and mount states.
- **Packaging tests:** clean install, update, uninstall, data preservation and dependency install/uninstall.

### 9.2 Mandatory data-safety test scenarios

1. Kill the app during a multipart upload.
2. Disconnect network midway through the last part.
3. Source file changes while upload is running.
4. Device reboots with queued and running transfers.
5. Telegram rate-limits an upload.
6. Remote part upload succeeds but local DB write fails.
7. Local DB writes but remote manifest publish fails.
8. Two devices rename/move/delete the same file concurrently.
9. User deletes a logical duplicate while another reference remains.
10. Local cache cleanup runs while upload/download is active.
11. Encryption key is unavailable or wrong.
12. One encrypted frame is modified, removed, reordered or truncated.
13. Free Up Space tries to remove a source whose upload is unverified.
14. Mounted drive is unmounted or process crashes with pending writes.
15. Drive index is corrupted and must be repaired from remote metadata.

### 9.3 Release-blocking criteria

Do not publish a stable release if any of the following are true:

- A known critical data-loss path is open.
- Encryption can accept tampered data without detection.
- Secrets appear in logs, process arguments or crash reports.
- A mounted write is shown as backed up before remote commit and verification.
- A backup cleanup path can delete an unverified source.
- Fresh-device restore has not been tested for encrypted drives.
- Room or remote manifest migrations have no regression coverage.
- The installer omits required third-party notices or dependencies.

---

## 10. Risks and mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Telegram API policy or rate limits change | High | Own API credentials; comply with terms; FloodWait pacing; clear limits and fallback behavior |
| Telegram bans/limits an account or channel | High | User-owned storage; diagnostics; no guarantee of permanence; export/recovery docs |
| Remote index and local Room DB diverge | High | Versioned manifests, idempotent operations, reconciliation and repair tooling |
| Filesystem semantics exceed remote storage capabilities | High | Staged writes, explicit cache modes, safe commit model and extensive WinFsp/FUSE tests |
| Cache fills system drive | High | Configurable cache location/limits; health warnings; protect dirty data from cleanup |
| Encryption cache leaves plaintext | High | Encrypt scratch/staging; secure cleanup; crash recovery tests |
| Multi-device concurrent changes conflict | High | Stable IDs, version stamps, tombstones, merge tests and conflict UI |
| Share relay becomes an operational/security burden | Medium/High | Optional self-hosting; minimal metadata; client-side encryption; no mandatory SaaS |
| iOS background restrictions prevent parity | Medium | Separate feasibility spike; document differences; don't promise full parity early |
| Copying Tele2Drive implementation violates terms | High | Reimplement adapter independently; use compatible dependencies; preserve TeleDrive Apache notices |
| Product scope becomes unmanageable | High | Milestone gates; P0 reliability first; defer P3 collaboration/iOS/face grouping |

---

## 11. Technical decisions to record as ADRs

Create `docs/adr/` and record each decision before implementation.

- **ADR-001:** Repository base and upstream synchronization policy.
- **ADR-002:** Final app name, package IDs and branding rules.
- **ADR-003:** Remote manifest and database compatibility policy.
- **ADR-004:** Filesystem adapter protocol (WebDAV vs purpose-built bridge).
- **ADR-005:** Windows driver and packaging strategy (WinFsp or alternative).
- **ADR-006:** Staged write, cache and atomic commit semantics.
- **ADR-007:** Local bridge authentication and threat model.
- **ADR-008:** Per-drive and per-folder encryption policy.
- **ADR-009:** Share-link service architecture and key handling.
- **ADR-010:** Multi-account isolation model.
- **ADR-011:** Shared-drive permissions and key distribution.
- **ADR-012:** Data retention, trash and remote deletion semantics.
- **ADR-013:** Supported platform matrix and release packaging.

---

## 12. Repository and development workflow

### 12.1 Fork setup

```bash
# Use the fork URL after creating it in GitHub.
git clone https://github.com/nhprince/Joma.git
cd Joma

git remote add upstream https://github.com/Mahmud0808/TeleDrive.git
git fetch upstream

git remote -v
git status
```

Keep upstream history. Do not replace the repository with a fresh code dump. Sync upstream changes deliberately and resolve conflicts in a dedicated branch.

### 12.2 Official CI-first development workflow

Joma formally adopts a **CI-first development workflow**. This is the official project engineering policy unless changed later by the project owner.

Because developer machines may have limited memory and no local Java/Android toolchain, all routine compilation, testing, and packaging are offloaded to **GitHub Actions** using standard GitHub-hosted runners.

#### Tooling responsibilities

| Category | Tools / Environment | Status |
|---|---|---|
| **MANDATORY (Local)** | Git, VS Code, GitHub repository access, GitHub CLI (`gh`), ability to push branches | Required for every contributor |
| **PRIMARY (Remote CI)** | GitHub Actions (`ubuntu-latest`, `windows-latest`) running `./gradlew` | Official build, test, and verification environment |
| **OPTIONAL (Local)** | Locally installed JDK 21, platform SDKs, or IDE Kotlin/Android language servers | Optional only for advanced local debugging or richer editor intelligence |

Do **not** require contributors to install a JDK, standalone Gradle, Android Studio, Android SDK, Android emulator, or native desktop build toolchains on their local machine.

#### Verified toolchain versions (from repository configuration)

- **JDK:** Java 21 (Temurin on CI) — required by `jvmToolchain(21)` in `shared/build.gradle.kts`, `ui/build.gradle.kts`, `desktop/build.gradle.kts`, and `JavaVersion.VERSION_21` in `android/build.gradle.kts`.
- **Gradle entry point:** Repository Gradle Wrapper (`./gradlew` / `gradlew.bat`) pinned to **Gradle 9.7.0** (`gradle/wrapper/gradle-wrapper.properties`). Do not require a standalone system Gradle installation.
- **Android / Kotlin / KMP stack:** AGP `9.4.1`, Kotlin `2.4.21`, KSP `2.3.11`, Compose Multiplatform `1.13.0`, Room `2.8.5`, Android `compileSdk = 37` (minor `2`), `minSdk = 26`, `targetSdk = 37`.
- **Automatic CI provisioning:** GitHub Actions installs JDK 21 via `actions/setup-java`, manages Gradle caching and wrapper distributions via `gradle/actions/setup-gradle`, and uses the runner-provided Android SDK (installing additional SDK components only if required by a build).

#### Runner selection and caching strategy

- **`ubuntu-latest`:** Shared KMP/UI tests (`:shared:desktopTest`, `:ui:desktopTest`), Android unit tests and debug APK assembly (`:android:testDebugUnitTest`, `:android:assembleDebug`), and Linux desktop tests/optional `.deb` packaging (`:desktop:test`, `:desktop:packageDebUser`).
- **`windows-latest`:** Windows desktop tests (`:desktop:test`) and optional Windows installer packaging (`:desktop:packageMsi`, `:desktop:packageExe -PciBuild`).
- **macOS:** Not mandatory in initial CI; macOS desktop packaging remains optional/deferred until needed for release milestones.
- **Caching:** Rely on `gradle/actions/setup-gradle` for Gradle dependencies and wrapper distributions (do not add duplicate `~/.gradle` caches). Cache `desktop/build/vlc` only when packaging Windows installers. Note that Gradle build caching (`org.gradle.caching`) is intentionally disabled in `gradle.properties` due to a Windows file-mode packaging bug.

#### Workflow triggers

- **Push** to `master` (ignoring documentation-only/asset paths so prose updates do not consume CI minutes, while workflow `.yml` changes *do* run CI).
- **Pull requests** targeting repository branches (same path filters).
- **Manual `workflow_dispatch`** with opt-in inputs for artifact builds (`build_artifacts`), optional Android FFmpeg decoder cross-compilation (`build_ffmpeg_decoder`), and Linux `.deb` packaging (`package_linux`).

#### CI security and secrets policy

- Use minimum workflow permissions (`permissions: contents: read`) for standard CI workflows.
- Never use `pull_request_target` to execute untrusted pull-request code.
- Never expose repository secrets, signing keystores, Telegram credentials, or personal tokens to pull requests or normal build workflows.
- Debug APK builds must work without any signing keystore secret (using Android's default debug keystore).
- Never print secrets in logs or command-line arguments.
- Never automatically publish releases or commit generated files from ordinary CI workflows.

#### Artifact retention strategy

- Do not upload build outputs on every push or pull request.
- Upload purposeful installable artifacts (universal debug APK, Windows CI `.msi`/`.exe`, optional Linux `.deb`) only on explicit `workflow_dispatch` runs with `build_artifacts: true`.
- Upload test HTML/XML reports only when a job fails (`if: failure()`).
- Keep artifact retention short (**7 days** for CI artifacts and failure reports).

#### Limitations — what CI does not replace

GitHub Actions handles compilation, unit tests, KMP/Compose desktop tests, static checks, and packaging, but it does **not** replace:

- Interactive UI/UX verification and visual QA on real screens.
- Physical Android device testing (MediaStore, `MANAGE_EXTERNAL_STORAGE`, biometrics, Doze/background WorkManager, share sheets, PiP, `FLAG_SECURE`, TV/leanback).
- Windows Explorer virtual-drive / WinFsp mount testing, Explorer shell behavior, sleep/resume, and real file-locking semantics.
- Live Telegram end-to-end tests with real accounts (kept strictly opt-in outside public CI).

#### Future release signing and deployment

When Joma enters public beta/release (Phase 11), signing credentials (Android release keystore, Windows Authenticode certificate, Linux/macOS signing/notarization) must be stored in protected GitHub Environments/Secrets restricted exclusively to manual release workflows triggered by maintainers, never exposed to PRs or routine CI runs.

### 12.3 Branch strategy

- `master`: current default branch; keep it buildable and releasable unless the repository default is deliberately changed.
- `develop`: optional integration branch if the team needs it.
- `feat/<area>-<short-name>`: feature work.
- `fix/<area>-<short-name>`: bug fixes.
- `security/<short-name>`: security fixes with restricted disclosure when appropriate.
- `upstream-sync/<date-or-sha>`: upstream merges/rebases reviewed separately.

Every feature PR should include tests, migration notes where applicable, UI screenshots for visible changes, and a statement about data-loss/security impact.

### 12.4 Coding-agent rules

- First inspect the repository; do not assume the README is the whole implementation.
- Do not rewrite working subsystems merely to match personal preferences.
- Before adding a dependency, inspect existing libraries and license.
- Do not change remote manifest formats without an ADR, versioning and compatibility tests.
- Do not change crypto formats without security review and test vectors.
- Never delete or migrate user data without a tested migration/rollback path.
- Never run real Telegram operations in tests unless explicitly configured with a test account.
- Do not put secrets in `.env` examples, logs, screenshots, commits or CI artifacts.
- Keep platform-specific code behind interfaces; preserve Android/desktop behavior.
- Work in small reviewable commits and report changed files, tests run and known limitations.

---

## 13. Historical first AI-agent kickoff task (completed)

This was the original onboarding task. Its baseline audit, architecture map, filesystem proposal, risk register and agent backlog were created on 22 December 2026. Do not rerun it unchanged. The current source review and prioritized remediation list are in [`docs/engineering/AUDIT-2026-12-25.md`](./engineering/AUDIT-2026-12-25.md). The original prompt is retained below as historical context:

```text
You are the lead engineer onboarding to a new project called Joma.
The codebase is a fork of https://github.com/Mahmud0808/TeleDrive. Read PLAN.md/plan.md
(if present) and the upstream README before making changes.

TASK 0: REPOSITORY AUDIT — DO NOT IMPLEMENT PRODUCT FEATURES YET.

Goals:
1. Inspect the complete repository structure and identify the actual current branch, commit,
   Gradle/JDK/Kotlin/Compose/Room/TDLib versions and platform targets.
2. Map the real code paths for authentication, drives/channels, file upload/download, multipart
   storage, manifest encoding, encryption/key backup, Room schema/migrations, transfer queue,
   automatic backup, gallery/media streaming, app lock, packaging and CI.
3. Identify the exact modules/files that can be reused for each major feature in plan.md.
4. Identify existing feature gaps, TODOs, known bugs and open issues relevant to data integrity,
   large files, encrypted caches, Windows mounting, cross-device sync and Telegram rate limits.
5. Verify which tests/build commands can run in the current environment. Run read-only baseline
   checks and tests where practical. Do not use real Telegram credentials or modify user data.
6. Produce a proposed Windows filesystem integration design that reuses TeleDrive's domain/use-case
   layer. Compare WinFsp + local WebDAV/rclone bridge with a purpose-built adapter. Explicitly
   handle range reads, random writes, staged writes, flush/close, atomic remote commit, cache,
   mount auth and crash recovery.
7. Audit license obligations for TeleDrive and its dependencies. Do not copy Tele2Drive source;
   it is an architectural reference only unless explicit permission is confirmed.
8. Produce a prioritized technical risk register and a milestone implementation backlog.

Deliverables:
- docs/engineering/BASELINE_AUDIT.md
- docs/engineering/ARCHITECTURE_MAP.md
- docs/engineering/FILESYSTEM_ADAPTER_PROPOSAL.md
- docs/engineering/RISK_REGISTER.md
- docs/engineering/AGENT_BACKLOG.md

Constraints:
- Do not rename packages, change branding, change database schemas or remote manifests yet.
- Do not add dependencies or implement features in this task.
- Do not delete, rewrite or migrate data.
- Do not expose secrets in logs or reports.
- Keep the working tree clean except for the requested documentation outputs.
- State every command executed, result, skipped test and reason. Do not claim tests passed if they
  were not actually run.

At the end, recommend the smallest safe first implementation PR with exact files and acceptance
criteria. Stop and wait for human review before coding that PR.
```

---

## 14. Definition of the first public beta

The first branded beta should be ambitious in polish but disciplined in scope.

### Required

- Independent branding and clean installer.
- Telegram sign-in with user-owned API credentials.
- Multiple drive profiles with correct key and data isolation.
- File manager with search, bulk operations, favorites and trash.
- Reliable multipart transfers with persistent queue, resume and verification.
- Automatic backup profiles with exclusions and schedules.
- Per-drive encryption and tested key recovery.
- Gallery and in-app media streaming.
- Storage Health Center and repair diagnostics.
- Windows virtual drive in File Explorer with safe staged writes and explicit mount status.
- Android client usable for backup and file access.
- Clear privacy, API and recovery documentation.

### Optional for first beta if quality permits

- Linux mount preview.
- Folder colors and tags.
- Audio play-all/shuffle.
- HEIC previews.
- Read-only Telegram chat import browser.

### Not required for first beta

- Public share links and hosted relay.
- Collaborative/team drives.
- Full browser-based file manager.
- iOS/iPadOS client.
- Face grouping or AI analysis of Telegram-derived content.
- macOS filesystem mount if it risks delaying reliable Windows/Android delivery.

---

## 15. Success metrics

Measure quality rather than raw feature count.

- **Data integrity:** zero known silent data-loss bugs; every completed upload has a clear verification status.
- **Recovery:** test restores succeed on fresh installations for plain and encrypted drives.
- **Transfer resilience:** interrupted uploads resume or fail explicitly without corrupting the index.
- **Filesystem correctness:** no staged write is misreported as remotely committed; clean unmount and restart recovery pass.
- **Performance:** large libraries are paged; UI remains responsive; background work does not block navigation.
- **Resource use:** cache usage is visible and bounded; no uncontrolled temporary-file growth.
- **Security:** no secrets in logs/arguments; tampered encrypted chunks are rejected; local bridge is inaccessible from LAN.
- **Maintainability:** automated builds/tests and documented release steps for every supported platform.
- **User experience:** clear errors, transparent backup state and understandable encryption/recovery setup.

---

## 16. Reference links

### Primary source and license

- TeleDrive repository: <https://github.com/Mahmud0808/TeleDrive>
- TeleDrive README: <https://github.com/Mahmud0808/TeleDrive/blob/master/README.md>
- TeleDrive Apache-2.0 license: <https://github.com/Mahmud0808/TeleDrive/blob/master/LICENSE>
- TeleDrive releases: <https://github.com/Mahmud0808/TeleDrive/releases>
- TeleDrive issue tracker: <https://github.com/Mahmud0808/TeleDrive/issues>

### Product inspiration

- Telefy Cloud: <https://telefy.cloud/>
- Telefy FAQ (if available): <https://telefy.cloud/faq>
- Telefy product comparison (if available): <https://telefy.cloud/compare>

### Filesystem reference (architecture only)

- Tele2Drive repository: <https://github.com/dimzfrantic/Tele2Drive>
- Tele2Drive README: <https://github.com/dimzfrantic/Tele2Drive/blob/main/README.md>
- Tele2Drive license/terms: <https://github.com/dimzfrantic/Tele2Drive/blob/main/LICENSE>

### Platform / dependency references

- WinFsp: <https://winfsp.dev/>
- rclone: <https://rclone.org/>
- TDLib: <https://github.com/tdlib/td>
- Kotlin Multiplatform: <https://kotlinlang.org/multiplatform/>
- Compose Multiplatform: <https://www.jetbrains.com/compose-multiplatform/>

### Telegram policy and API

- Telegram API Terms: <https://core.telegram.org/api/terms>
- Telegram API docs: <https://core.telegram.org/api>
- Telegram FAQ: <https://telegram.org/faq>

---

## 17. Final execution order

The repository fork, branding baseline and CI-first workflow are already in place. Continue in small, test-backed increments using this order:

1. Export and commit the missing Room schema snapshots `31.json` and `32.json` using GitHub Actions.
2. Review upstream drift and selectively port data-integrity and backup fixes; begin with deleted-folder reconciliation and backup cancellation/notification behavior. Do not merge upstream wholesale.
3. Strengthen upload verification so destructive source cleanup requires a clearly defined full-remote verification result, not a sample check or local-only hash.
4. Resolve the `vlcj`/GPL distribution decision and correct installer/package license metadata before publishing desktop binaries.
5. Build a genuinely read-only Windows WinFsp vertical slice with a real adapter, Koin binding, user-visible mount state and physical Explorer testing.
6. Add encrypted durable staged writes and remote commit semantics only after read-only mounting is proven.
7. Implement backup-profile scheduling/rules and file/folder metadata workflows end to end before restoring their hidden settings cards.
8. Complete real-device, live Telegram opt-in, Windows mount and Linux FUSE smoke testing; keep CI green after each batch.
9. Choose a Joma-owned version/tag scheme and complete notices, signing and release checks before beta distribution.

See [`docs/engineering/PROGRESS.md`](./engineering/PROGRESS.md) for implementation status and [`docs/engineering/AUDIT-2026-12-25.md`](./engineering/AUDIT-2026-12-25.md) for confirmed findings. The original kickoff prompt above is historical; future agents should start from the current audit and backlog rather than repeating Task 0.
