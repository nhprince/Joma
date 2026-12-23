# ADR-013: Supported Platform Matrix & Release Packaging

- **Status:** Accepted
- **Date:** 2026-12-23
- **Related:** `DX-04`, `DX-05`, `ADR-011`

## Context
Joma ships from one Kotlin/Compose Multiplatform codebase to multiple desktop and mobile operating systems with distinct packaging, native library, and signing requirements.

## Decision
1. **Primary release targets:**
   - **Android 8+ (API 26+):** Split-ABI + universal APKs via Gradle; signed releases require `KEYSTORE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` in GitHub's `release` environment.
   - **Windows 10/11 x64:** Per-user `.msi` and `.exe` via `jpackage` (bundled libVLC); isolated `%APPDATA%\Joma` and `joma.db`.
2. **Maintained secondary desktop targets:**
   - **Linux x86_64:** `.deb`, `.rpm`, and `.AppImage`; system libVLC dependency for `.deb`/`.rpm`, bundled in AppImage.
   - **macOS Apple Silicon:** `.dmg` only (no Intel Mac TDLight natives); signing/notarization documented in `ADR-011`.
3. **CI-first policy:** GitHub Actions (`build.yml`) runs `:shared:desktopTest`, `:ui:desktopTest`, `:android:testDebugUnitTest`, `:android:assembleDebug`, and `:desktop:test` on Linux & Windows runners on every change.
4. **SBOM & notices:** Every CI run uploads `joma-dependency-inventory`; `THIRD_PARTY_NOTICES.md` records Apache-2.0, GPL-3.0 (`vlcj`, WinFsp notice), LGPL-3.0 (`tdlight-java`), LGPL-2.1 (`libVLC`, optional FFmpeg), and BSL-1.0 (`TDLib`).

## Consequences
- Reproducible CI-built artifacts with explicit license and signing boundaries.
- Release tags (`v<appVersion>`) are driven exclusively via manual `workflow_dispatch` on `release.yml`.
