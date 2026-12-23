# ADR-003: Encryption Key Hierarchy and Versioned AAD Evolution

- **Status:** Accepted
- **Date:** 2026-12-23
- **Related:** `SEC-01`, `SEC-02`, `SEC-03`, `SEC-06`

## Context

Joma encrypts drive content, local index snapshots, and key backups client-side. Earlier formats (`TDKB` v1/v2) did not bind header metadata as AES-GCM Additional Authenticated Data (AAD), and macOS/Linux desktop builds fell back to a plaintext `master.key` file by default.

## Decision

1. Use OS-native key protection wherever available: Android Keystore, Windows DPAPI, macOS Keychain (`/usr/bin/security`), and Linux Secret Service (`secret-tool`), with `LocalKeyCredentialCipher` retained strictly as an explicit, logged fallback.
2. Zero sensitive key and passphrase buffers (`passphrase`, `kek`, evicted wrapped keys) in `finally` blocks or on eviction/logout.
3. Introduce versioned headers with authenticated metadata:
   - `TDI1` encrypted index snapshots on encrypted drives (`SEC-03`).
   - `TDKB` v3 key backups binding magic, version, scope, KDF iterations, salt, and hint as AES-GCM AAD (`SEC-02`).
4. Keep read-only backward compatibility for legacy `TDKB` v1 and v2 blobs so existing user backups remain recoverable.

## Consequences

- Tampering with `TDKB` v3 header fields (e.g., flipping scope or modifying hint/iterations) is immediately rejected by GCM authentication.
- Future stream/manifest AAD binding (`TDE2`) can follow the same versioned header pattern.
