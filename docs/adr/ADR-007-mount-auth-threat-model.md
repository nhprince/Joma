# ADR-007: Mount Bridge Authentication and Path Security Threat Model

- **Status:** Proposed (pending owner sign-off)
- **Date:** 2026-12-22
- **Scope:** Loopback bridge (`FS-03`)

## Context

Any local process on the user's machine can connect to a `127.0.0.1` TCP port. Without strict authentication and path validation, an untrusted local process could read/modify the user's Telegram-backed drive or traverse outside the virtual root.

## Decision

1. **CSPRNG bearer token:** Generate a fresh 256-bit CSPRNG token per mount session.
2. **No token on argv:** Never pass the token via command-line arguments (visible in Task Manager / process listings). Deliver it via stdin pipe, inherited handle, or user-only (`0600` / user ACL) ephemeral rendezvous file removed immediately after handshake.
3. **Constant-time comparison:** Compare incoming tokens with `MessageDigest.isEqual` (constant-time).
4. **Loopback enforcement:** Bind only to `127.0.0.1:0` and explicitly reject any non-loopback peer address.
5. **Path validation:** Reject path traversal (`..`), NUL bytes, mixed/invalid separators, and Windows reserved device names (`CON`, `PRN`, `AUX`, `NUL`, `COM1..9`, `LPT1..9`).
6. **Fail closed:** Missing, malformed, or wrong tokens immediately return `401 Unauthorized` without revealing drive metadata.

## Consequences

- Mitigates cross-process local snooping, token leakage via `argv`, and path-confusion attacks.
- Keeps security invariants testable in headless JVM unit tests (`FS-03`).
