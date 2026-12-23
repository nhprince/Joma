# ADR-002: Joma Branding and Side-by-Side Data Isolation

- **Status:** Accepted
- **Date:** 2026-12-23
- **Related:** `CORE-01`

## Context

Users may install Joma alongside upstream TeleDrive on the same Android or Desktop machine. Shared database filenames, data directories, installer UUIDs, or credential keys would cause state corruption or cross-app overwrites.

## Decision

1. Rebrand visible product names, strings, and theme tokens to **Joma** (warm yellow notebook aesthetic).
2. Isolate local storage paths (e.g., `%APPDATA%\Joma`), Room database filename (`joma.db`), diagnostic export path (`cacheDir/exports/joma-log.txt`), and OS keyring service identifiers (`com.nhprince.joma.masterkey`).
3. Retain backward-compatible wire formats for remote Telegram storage manifests and key backups where necessary so existing encrypted data remains readable.

## Consequences

- Side-by-side installation with upstream TeleDrive has zero local directory, DB, or keyring collisions.
