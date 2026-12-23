# ADR-009: Optional Self-Hosted Share-Link Relay

- **Status:** Proposed (`FUT-01` domain contract implemented)
- **Date:** 2026-12-23
- **Related:** `FUT-01`, `PRIVACY.md`

## Context
Users sometimes want to share a single encrypted file with a recipient who does not use Joma or Telegram. Introducing a mandatory hosted backend would violate Joma's zero-server privacy model.

## Decision
- Define a pure `ShareProvider` contract in `:shared` (`core/share/ShareProvider.kt`).
- Keep any share relay strictly **optional and self-hosted**.
- Place the per-share decryption key **exclusively in the URL `#fragment`** (`https://relay.example.com/s/<shareId>#<key>`), never in the path, query string, or HTTP headers.
- Require `https://` for remote relays (allowing `http://127.0.0.1` only for local testing).
- Relays **never** receive or store Telegram sessions, API credentials, or decryption keys.
- Every share supports client-tracked expiration (`expiresAtMs`) and revocation (`revoked`).

## Consequences
- Zero-knowledge relay hosting: a compromised relay cannot decrypt shared payloads or access Telegram accounts.
- Default Joma installations operate with zero external relay servers.
