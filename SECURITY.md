# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability in Joma (encryption, key storage, authentication, local streaming, path traversal, or Telegram session handling), **please do not open a public issue with exploit details**.

Instead, report it privately via GitHub Security Advisories on the repository:
- Open the repository's **Security** tab -> **Report a vulnerability**.
- Include steps to reproduce, affected platform/version, and potential impact.

---

## Security & Threat Model Summary

- **Encrypted drives:** When encryption is enabled, file contents, captions/manifests, folder state (`TDFS`), and index snapshots (`TDI1`) are encrypted client-side before upload to Telegram. Plaintext folder states or index snapshots are rejected on encrypted drives.
- **Key storage:**
  - Android uses the Android Keystore and `BiometricGate` (fail-closed when enabled and no host activity is available).
  - Desktop currently relies on local key wrapping; OS keyring integration (macOS Keychain / Linux Secret Service) is tracked as `SEC-01` in [`docs/engineering/PROGRESS.md`](docs/engineering/PROGRESS.md).
- **Local streaming:** `LocalStreamServer` binds to loopback and uses constant-time token comparison.
- **Storage chat verification:** `TdLibTelegramClient.isStorageChat()` checks `isOwnPrivateChannel` before trusting `STORAGE_CHAT_MARKER`.
- **Logout / Wipe:** Logging out wipes local `logs/` (`joma-log.txt`), clears and `VACUUM`s the local database, and zeroes in-memory wrapped keys.
- **Known limits:** Telegram servers always see account metadata (file counts, timestamps, ciphertext sizes, and chat membership) even when client-side encryption is enabled.

---

## Supported Versions

Security fixes are applied on the `master` branch and released via tagged builds in [`.github/workflows/release.yml`](.github/workflows/release.yml).
