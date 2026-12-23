# ADR-001: Fork Maintenance and Apache-2.0 License Strategy

- **Status:** Accepted
- **Date:** 2026-12-23
- **Related:** `DX-05`, `CORE-07`, `THIRD_PARTY_NOTICES.md`

## Context

Joma is forked from upstream TeleDrive under the Apache License 2.0. The fork adds Joma branding, reliability/security hardening, Windows filesystem integration, and localization while keeping long-term maintainability and clear legal attribution.

## Decision

1. Preserve the upstream Apache-2.0 `LICENSE`, `NOTICE`, and copyright headers on unchanged files.
2. Track third-party dependencies in `THIRD_PARTY_NOTICES.md` and emit a dependency inventory artifact on every CI run (`joma-dependency-inventory`).
3. Maintain a CI-first workflow on `master` via GitHub Actions (`build.yml`), keeping changes modular and small so upstream fixes can be selectively cherry-picked if needed.

## Consequences

- Full compliance with Apache-2.0 attribution requirements.
- Dependency drift is auditable across releases.
