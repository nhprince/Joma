# ADR-004: Authenticated Loopback Mount Bridge Protocol

- **Status:** Proposed (pending owner sign-off)
- **Date:** 2026-12-22
- **Scope:** Windows virtual-drive integration (`FS-02`..`FS-05`), reusable for Linux FUSE (`FUT-04`)

## Context

Joma's `:shared` and `:desktop` modules are written in Kotlin/JVM, while Windows virtual-drive integration uses WinFsp (typically hosted via a lightweight native/separate adapter process). Embedding native filesystem driver callbacks directly inside the Compose/JVM process increases crash blast radius and couples core business logic to Windows-specific APIs.

## Decision

1. **Process boundary:** Keep `:shared` pure Kotlin with zero native/driver imports (`MountService`, `FilesystemOperations`, `StagedWriteRepository`).
2. **Transport:** Expose a local **loopback-only** HTTP/RPC bridge bound strictly to `127.0.0.1:0` (OS-assigned ephemeral port). Non-loopback peer addresses are rejected immediately.
3. **Operations:** The bridge delegates directory listing, metadata lookup, ranged reads (reusing `MediaSourceFactory` for encrypted multipart seeking), and staged write lifecycle calls to `FilesystemOperations`.
4. **No external code reuse:** Clean-room design with zero copied Tele2Drive code.

## Consequences

- Decouples Windows WinFsp (and future Linux FUSE) from Joma's UI and sync engine.
- A crash in the mount adapter does not corrupt the JVM process or Room DB.
- Requires per-session mutual authentication and strict path normalization (see `ADR-007`).
