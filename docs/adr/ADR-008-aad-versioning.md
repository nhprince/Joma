# ADR-008: Versioned AAD Binding (`TDKB` v3, `TDE2`, `ManifestCodec` v2)

- **Status:** Accepted (implemented in `38d92465`, `3d206d7e`)
- **Date:** 2026-12-23
- **Related:** `SEC-02`, `ADR-003`

## Context
Unversioned or loosely scoped AES-GCM Associated Authenticated Data (AAD) allows ciphertext swapping across messages, channels, file IDs, or multipart indices without triggering decryption failure.

## Decision
1. **`TDKB` v3 (`KeyBackupCodec`):** Bind the versioned backup header into the AES-GCM AAD while preserving read compatibility with legacy v1/v2 backups.
2. **`TDE2` (`StreamCrypto` / `StreamAadContext`):** Bind `chatId`, `messageId`, `prefix`, `fileId`, and `partIndex` into frame AADs so swapped or replayed frames fail authentication.
3. **`ManifestCodec` v2 (`tde2:` / `tdk2:`):** Include prefix/scope in encrypted caption manifests and reject unsealed payloads on encrypted drives (`SEC-04`).
4. **Encrypted local staging (`SEC-07`):** Reuse `TDE2` per-item AAD in `EncryptedStagingStore` and securely delete plaintext remnants.

## Consequences
- Backward-compatible decryption for existing drives remains intact.
- Cross-message, cross-channel, and frame-swap tampering are cryptographically rejected.
