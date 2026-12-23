# ADR-012: Data Retention, Trash & Remote Deletion Semantics

- **Status:** Accepted
- **Date:** 2026-12-23
- **Related:** `REL-04`, `REL-07a/b`, `FILE-04`, `BKP-13`

## Context
Accidental remote deletion or premature local-copy cleanup is the highest-impact failure mode in a Telegram-backed personal cloud drive.

## Decision
1. **Default delete is soft trash:** Moving a file or folder to Trash marks `trashedAt` locally and publishes the manifest update without removing remote Telegram messages.
2. **Configurable auto-clear:** Users control `trashAutoClearDays` (`0` = never auto-clear).
3. **Exact `PendingDeleteEntity` tracking (`REL-07a/b`):** Every permanent remote delete records `(chatId, messageId, fileId)` durably before invoking TDLib delete so offline crashes replay safely. Note edits record `PendingDeleteEntity.NO_FILE`.
4. **Reference-counted safety:** A remote message is only deleted when no other logical file reference points to it.
5. **Cancelled upload cleanup (`REL-04`):** Cancelling a multipart upload discards orphaned `file_parts` rows and queues remote part cleanup.
6. **Free Up Space invariant (`REL-01`, `REL-03`):** Local source deletion requires full SHA-256 verification (no `<= 512 MiB` bypass), unchanged `length`/`lastModified`, and durable DB commit.

## Consequences
- No silent data loss on crash, cancel, or unverified cleanup.
- Permanent remote deletion always requires explicit user confirmation.
