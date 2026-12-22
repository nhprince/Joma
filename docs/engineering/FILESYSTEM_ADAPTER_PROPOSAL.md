# Windows Filesystem Adapter Proposal (Joma Mount)

> **Status:** Design proposal / architectural RFC (NOT implemented)  
> **Audit date:** 22 December 2026  
> **Target platform:** Windows 10/11 x64 first; Linux FUSE and macOS deferred to later phases.  
> **Constraint:** Must reuse Joma's existing domain layer, repositories, transfer queue, `MediaSourceFactory`, `ManifestCodec`, `StreamCrypto`, and `UploadVerifier`. **No second storage engine.** No Tele2Drive source code may be copied.

---

## 1. Architectural Goal

Allow users to mount a Joma drive as a Windows drive letter (e.g., `M:\`) inside File Explorer and ordinary desktop apps, starting with a **read-only proof of concept** before enabling safe **staged read/write**.

---

## 2. Candidate Approaches Compared

| Criterion | A. WinFsp + Custom Adapter (in-process/helper talking to local Joma bridge) | B. WinFsp + Local Authenticated WebDAV Bridge + `rclone mount` | C. Windows Cloud Files API (`CfApi` / `cldapi`) | D. Dokany + Custom Adapter |
|---|---|---|---|---|
| **Performance** | High (direct callback mapping, minimal hops) | Good (mature VFS caching in rclone, extra HTTP/WebDAV hop) | Very high for Explorer integration (native placeholders, sync-root) | Good, historically higher kernel stability burden than WinFsp |
| **Random-access reads** | Direct mapping to `MediaSourceFactory.sourceFor()` byte ranges | HTTP `Range` requests mapped to `MediaSourceFactory` | Hydration callbacks on byte ranges; Explorer-friendly | Direct mapping to `MediaSourceFactory` |
| **Large-file handling** | Clean streaming via `PartedMediaByteSource` (1 MiB frames, 512 MiB parts) | Clean with `Range` + rclone VFS sparse cache | Good, but placeholder hydration complicates huge media seeking | Clean streaming |
| **Upload staging / write & flush** | Full control over `StagedWriteRepository`, explicit commit on `close` | rclone VFS write-back (`--vfs-cache-mode writes`) hides staging inside rclone unless disabled; risks dual state machines | Native sync engine, hard to prevent apps treating local placeholder writes as committed | Full control, more native code |
| **File locking / open handles** | Explicit Windows oplock/share-mode control via WinFsp | Limited by WebDAV semantics (optional locks, rclone approximations) | Native Windows semantics | Explicit, complex |
| **Rename / move** | Instant metadata-only call to `FileRepository` / `FolderRepository` | HTTP `MOVE` mapped cleanly to metadata-only update | Native sync-root callback; tricky conflict handling | Metadata-only |
| **Delete / trash semantics** | Direct call to `TrashRepository.moveFilesToTrash()` | HTTP `DELETE` -> trash (must suppress permanent delete ambiguity) | Explorer Recycle Bin interaction needs careful tuning | Direct call to `TrashRepository` |
| **Directory listing** | Fast Room `FileDao`/`FolderDao` query | Fast `PROPFIND` backed by Room DAOs | Fast placeholder sync; extra registration state | Fast Room query |
| **Offline behavior** | Explicit offline state + preserved `StagedWriteRepository` queue | Confusing if rclone caches separately from Joma's Room DB | Best-in-class offline pins, high complexity | Explicit offline state |
| **Local caching** | Single cache controlled by Joma (`CacheRepository` + encrypted staging option) | **Risk of double caching** (rclone VFS cache + Joma cache) | OS-managed placeholder files on NTFS | Single cache |
| **Auth / security** | Loopback IPC/HTTP with per-mount token (`127.0.0.1:0`) | Loopback WebDAV (`127.0.0.1:0`) with per-mount token (keep out of CLI argv!) | Runs in user session (no TCP listener needed) | Loopback IPC/HTTP |
| **Crash recovery** | Joma owns durable staging table + transfer queue directly | Risk of orphaned files inside rclone's cache vs Joma's DB | Complex sync-root repair on crash | Joma owns durable staging table |
| **Maintenance complexity** | Moderate (thin C/Rust/C#/.NET or JNA WinFsp shim) | **Lowest for PoC**, moderate for long-term rclone subprocess lifecycle | High (deep Win32 COM/CfApi semantics, Windows-only) | Moderate–High (less active ecosystem than WinFsp) |
| **Packaging / deployment** | Requires WinFsp runtime MSI (signed driver, standard installer) | Requires **both** WinFsp MSI **and** bundling `rclone.exe` | No 3rd-party driver! Built into Windows 10/11 | Requires Dokany driver installer |
| **Open-source license** | **WinFsp: GPLv3 + FLOSS exception** (Apache-2.0 OK if no proprietary mix + attribution) | WinFsp (GPLv3+FLOSS) + **rclone (MIT)** | Windows OS API (no driver license) | **Dokany: LGPL** (driver/DLLs) + **MIT** (tools) |
| **Cross-platform path** | WinFsp (Win) + FUSE (Linux) sharing the same loopback bridge protocol | Same WebDAV bridge works with rclone/FUSE on Linux & macOS | Windows-only (zero reuse on Linux/macOS) | Windows-only |

---

## 3. Recommended Architecture

**Hybrid staged recommendation:**

1. **Core invariant — Design one thin loopback bridge API inside `:desktop` (or a new `:mount-core` KMP/JVM module) first.**
   - Bind strictly to `127.0.0.1` port `0` (ephemeral loopback only; reject any non-loopback peer).
   - Generate a CSPRNG per-mount bearer token (256-bit), rotate on every remount, verify with `MessageDigest.isEqual`.
   - Keep tokens out of command-line arguments and logs (pass via stdin/env/named pipe with restrictive ACLs or DPAPI-protected temp config).
   - Reuse existing Joma interfaces directly — **never bypass `TransferQueueDrainer`, `ManifestCodec`, `StreamCrypto`, or `UploadVerifier`**.
2. **Phase 4A (Read-Only PoC — fastest validation):** **Option B (`WinFsp` + local authenticated loopback WebDAV server + `rclone mount --read-only`)** OR a tiny standalone **WinFsp custom shim (Option A)** talking to the same loopback bridge.
   - Using Option B for the **initial read-only spike** validates Explorer browsing, seeking media through `MediaSourceFactory`, Unicode/reserved filenames, and Windows cache behavior in days with zero kernel/C code.
   - **Wait:** If shipping Option B, ensure `rclone` uses `--vfs-cache-mode off` or tightly bounded read-only cache so it never silently duplicates encrypted plaintext on disk.
3. **Phase 4B (Production Read/Write — recommended long-term target):** **Option A (WinFsp + Joma's own thin native adapter talking to the authenticated loopback bridge)**, so that:
   - There is **one** durable staging store (`StagedWriteRepository` in Room), **one** transfer queue (`TransferQueueDrainer`), and **one** cache/encryption policy (no split-brain between `rclone` VFS cache and Joma!).
   - We do not bundle and supervise a ~60 MB external `rclone.exe` binary for write-back semantics we want Joma to control atomically.
   - On Linux (Phase 10), a thin FUSE adapter (libfuse3) speaks the **exact same loopback bridge protocol**.
   - **Alternative to track:** Windows `CfApi` (Option C) remains worth evaluating *only* for a future OneDrive-style synced folder UX (not a separate drive letter like `M:\`) if we later want driverless Windows integration.

```mermaid
flowchart TD
    Exp["Windows Explorer / Desktop Apps (M:\\)"] --> Driver["WinFsp Kernel Driver (signed, GPLv3+FLOSS)"]
    Driver --> Adapter["Thin Joma WinFsp Adapter (user-mode helper)"]
    Adapter -->|"Loopback 127.0.0.1:0 + per-mount token"| Bridge["Joma Local Bridge (in :desktop)"]
    Bridge --> Ops["FilesystemOperations / MountService / StagedWriteRepository"]
    Ops --> Read["MediaSourceFactory (TelegramMediaByteSource / PartedMediaByteSource)"]
    Ops --> Meta["FileRepository / FolderRepository / TrashRepository / Room v30"]
    Ops --> Write["FileImporter + TransferRepository + UploadVerifier"]
    Read --> Tg["DesktopTelegramClient (TDLight)"]
    Write --> Tg
```

---

## 4. Mapping Filesystem Operations to Existing Joma Components

| OS Operation | Bridge / Use-Case Mapping | Key Semantics & Edge Cases |
|---|---|---|
| `getattr` / `stat` | `FileDao` / `FolderDao` (by canonical virtual path -> stable inode/ID) | Expose `sizeBytes`, `modifiedAt`, read-only flag; do **not** advertise fake "infinite" free space (use a clearly labeled virtual estimate or configured cap). |
| `readdir` | `FileDao` / `FolderDao` children query | Exclude trashed items; handle Windows reserved names (`CON`, `NUL`, `PRN`, trailing dot/space), case-insensitive lookup with case preservation, Unicode NFC normalization, and path-traversal rejection. |
| `read(offset, len)` | `MediaSourceFactory.sourceFor(file)` (`MediaByteSource`) | True ranged reads & seeking across single-part, 512 MiB multipart, and `TDE1` encrypted 1 MiB frames. |
| `write(offset, len)` | `StagedWriteRepository` -> controlled local staging file | Supports random writes, seeks, sparse writes (required by Office, archives, Explorer copies). Mark entry as `STAGED_LOCAL` — **never** report as remotely backed up yet. |
| `flush` / `close` | Enqueue upload via `TransferRepository` -> `PartUploader` -> `UploadVerifier` -> manifest/DB commit | Commit atomically to remote index **only after** upload + verification succeed. Keep dirty staging file recoverable on crash/offline. |
| `mkdir` | `FolderRepository.createFolder()` | Pushes folder state via `FolderStateSynchronizer`. |
| `rename` / `move` | `FileRepository` / `FolderRepository` move/rename | Metadata-only update (zero byte re-upload). Reject moving a folder into its descendant (`FolderCycleCheck`). Handle open-handle semantics explicitly. |
| `unlink` / `rmdir` | `TrashRepository.moveFilesToTrash()` / `moveFolderToTrash()` | Default to recoverable **Trash**, never silent permanent Telegram delete. Check non-empty dir rules. |
| Offline / error | Return `ERROR_NO_NETWORK` / `STATUS_DEVICE_OFFLINE` for uncached reads | Preserve local staged writes durably; surface clear notification in Joma UI/tray. |

---

## 5. Security & Crash-Recovery Requirements

1. **Loopback isolation:** Bind exclusively to `127.0.0.1` (and reject non-loopback peer addresses). Rotate CSPRNG token on each mount; revoke & close socket on unmount/exit.
2. **No CLI token leakage:** Unlike the current `ExternalMediaPlayer.kt:21-25` pattern, **never** pass the bridge bearer token on command-line arguments.
3. **Encrypted staging:** For encrypted drives, staged writes and read caches must use protected/encrypted local storage (resolving the existing `CryptoKeys.CACHE` unused-key gap) so plaintext does not linger after crashes or unmount.
4. **Crash recovery:** On startup, `StagedWriteRepository` reconciles unfinished writes: show pending staged files clearly in Joma UI, let users retry upload or export locally, and never silently delete unuploaded staged data.
5. **Licensing compliance (WinFsp):** Preserve the open-source compatible license, include the required WinFsp attribution (*"WinFsp - Windows File System Proxy, Copyright (C) Bill Zissimopoulos"* + repository link) in Joma's UI and docs, and never bundle proprietary closed-source components with it under the FLOSS exception.
6. **Installer UX:** Detect whether WinFsp is already installed; prompt/guide installation cleanly; register unmount in `Main.kt` exit handler and add `mounted` StateFlow to `DesktopBackgroundPolicy.keepRunning`.

---

## 6. Phased Rollout Criteria (Before Coding)

- **ADR-004** (protocol: WebDAV PoC vs custom binary/JSON loopback)
- **ADR-005** (driver: WinFsp installation/detection/licensing)
- **ADR-006** (staged write, cache quota/location, atomic commit & offline semantics)
- **ADR-007** (bridge auth & threat model)
- **Exit gate for Read-Only PoC:** Mount `M:\`, browse folders, copy file out, seek video in VLC/Windows player, verify non-loopback rejection, clean unmount.
- **Exit gate for Read/Write Beta:** Copy large file (> 512 MiB) in, kill Joma mid-upload, restart, confirm staged file survives and finishes verified upload; rename/move without re-upload; delete lands in Trash.
