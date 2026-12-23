# ADR-011: Platform Expansion Matrix, Signing & Collaboration Notes

- **Status:** Accepted (evaluation & roadmap baseline)
- **Date:** 2026-12-23
- **Related:** `FUT-04`, `FUT-05`, `ADR-004..007`

## Platform Capability Matrix

| Capability | Windows | Linux (x86_64) | macOS (Apple Silicon) | Android | iOS (Spike) |
| --- | --- | --- | --- | --- | --- |
| **Core sync, crypto, transfers** | Shipped | Shipped | Shipped | Shipped | Not started |
| **Inline media preview** | libVLC (bundled) | libVLC (system/AppImage) | libVLC (bundled) | Media3 ExoPlayer | AVPlayer (planned) |
| **Credential protection** | Windows DPAPI | Secret Service / libsecret (`SEC-01`) + fallback | macOS Keychain (`SEC-01`) + fallback | Android Keystore | iOS Keychain (planned) |
| **Virtual filesystem mount** | WinFsp hook (`DesktopMountService`, `FS-04..06`) | FUSE hook (`LinuxFuseMountService`, `FUT-04`) | Evaluation: FUSE-T (preferred, no kext) vs File Provider | SAF DocumentProvider (future) | File Provider Extension (future) |
| **Installer / distribution** | `.msi`, `.exe` (jpackage) | `.deb`, `.rpm`, `.AppImage` | `.dmg` (Apple Silicon only) | Split/universal APKs | App Store / TestFlight |
| **Code signing & notarization** | Optional Authenticode (future) | Optional GPG/repo signing | Requires Apple Developer ID + `notarytool` | GitHub `release` env `KEYSTORE` | Requires Apple Developer account |

## macOS Mount Evaluation (`FUT-05`)
- **macFUSE** requires kernel extensions and reduced security on Apple Silicon — poor UX for non-technical users.
- **FUSE-T** (NFS/SMB loopback userspace approach) avoids kernel extensions and fits Joma's existing `MountBridgeServer` (`127.0.0.1:0`, bearer auth).
- **File Provider Extension** gives the best native Finder integration (on-demand hydration, status badges) but requires a signed/entitled macOS app bundle and Swift bridge process.
- **Recommendation:** Ship signed/notarized `.dmg` builds first; prototype a **FUSE-T** read-only adapter reusing `MountBridgeServer` before investing in File Provider.

## Signed & Notarized Release Readiness
- **Android:** Configure `KEYSTORE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` in the GitHub `release` environment (`release.yml`).
- **macOS:** Enroll in Apple Developer Program; add `codesign --options runtime --timestamp`, `notarytool submit --wait`, and `xcrun stapler staple` steps to `release.yml`.
- **Windows:** Optional EV/OV Authenticode certificate to clear SmartScreen warnings.

## iOS Feasibility Spike
- **Blocker:** `tdlight-java` and JVM Desktop targets do not run on iOS; Android's `tdlibx/td` AAR is JVM/Android-only.
- **Viable path:** Compile `:shared` `commonMain` to a Kotlin/Native XCFramework, link official TDLib C++ / `TDLibFramework` on iOS, and keep UI in SwiftUI (or Compose Multiplatform for iOS once TDLib bindings mature).
- **Recommendation:** Defer iOS implementation until Windows/Android/Linux v1.x releases are stable in real-world use.

## Shared-Drive Collaboration Notes
- Telegram private channels are single-owner by default; multi-writer manifests would cause concurrent caption-overwrite races.
- Safe future design: **read-only shared drives** (owner publishes, invited readers sync with a shared read key) or a **single-writer append log** before attempting multi-writer edits.
