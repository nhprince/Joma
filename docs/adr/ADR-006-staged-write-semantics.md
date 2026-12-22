# ADR-006: Durable Staged-Write Semantics

- **Status:** Proposed (pending owner sign-off)
- **Date:** 2026-12-22
- **Scope:** Read/write virtual drive (`FS-05`, `SEC-07`)

## Context

Windows Explorer and desktop apps expect synchronous file writes, random-offset updates, and fast renames, while Telegram uploads are asynchronous, chunked (`PartUploader`), rate-limited, and verified post-upload (`UploadVerifier`).

## Decision

1. **Stage locally first:** Writes to the mounted drive are persisted to a durable local staging directory managed by `StagedWriteRepository` before acknowledging close/flush.
2. **Encrypted staging on encrypted drives:** Once `FS-05` + `SEC-07` are active, staged plaintext is encrypted using `CryptoKeys.CACHE` so crashes or cancellations leave no plaintext behind.
3. **Truthful backup state:** An incomplete or pending staged write is **never** presented as backed up until `PartUploader` -> `UploadVerifier` -> atomic manifest publish succeed.
4. **Crash recovery:** On startup, pending staged writes resume automatically; deletes move remote items to **Trash** rather than issuing irreversible permanent deletes.
5. **Cleanup:** Staged payloads are deleted only after full verification (`REL-01`..`REL-05` guarantees).

## Consequences

- Preserves Explorer responsiveness and survives network drops or process crashes.
- Requires bounded staging quota checks and explicit UI visibility for pending staged writes.
