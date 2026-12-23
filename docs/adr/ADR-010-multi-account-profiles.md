# ADR-010: Multi-Account Profile Isolation

- **Status:** Proposed (`FUT-03` isolation model implemented)
- **Date:** 2026-12-23
- **Related:** `FUT-03`, `SEC-05`, `ADR-002`

## Context
Power users may manage separate personal and work Telegram accounts on one device. Sharing TDLib databases, Room indexes, wrapped keys, or caches across accounts risks cross-account leakage or key corruption.

## Decision
- Define `AccountProfile`, `AccountProfileRegistry`, and `AccountStorageLayout` in `:shared` (`core/account/AccountProfile.kt`).
- Validate account IDs strictly (`^[a-z0-9][a-z0-9_-]{2,47}$`) to prevent path traversal or ambiguous casing.
- Isolate every profile under disjoint paths:
  - `filesDir/accounts/<id>/tdlib/`
  - `filesDir/accounts/<id>/db/joma.db`
  - `filesDir/accounts/<id>/keys/`
  - `cacheDir/accounts/<id>/`
- Switching profiles requires tearing down the active TDLib session, clearing in-memory key caches (`FileWrappedKeyRepository`), and reopening the target profile's Room database and key store.
- Deleting a profile wipes all four directories atomically and runs `VACUUM` / file deletion per `SEC-05`.

## Consequences
- Zero shared state between accounts on disk or in memory.
- Existing single-account installs remain untouched until a profile migration is opted into.
