# Joma Baseline Audit

> **Audit date:** 22 December 2026  
> **Repository:** `https://github.com/nhprince/Joma.git` (`origin`)  
> **Upstream source:** `https://github.com/Mahmud0808/TeleDrive.git` (`upstream`)  
> **Upstream fork commit:** `10a6ab7be766eebcda49230117765b8d6e18efde` (`Leave files in missing folders out of the backup count #243`, 30 commits ahead of tag `v1.8.1` at `a1717e1d6cdcdb01f2201c44bd64397fbffc10c4`)  
> **Current HEAD prior to this commit:** `81efee4ff305322adb593ee00ed086dbd535f655` (`added the plan`)  
> **App version in catalog:** `1.8.1` (`appVersionCode = 15`)  
> **Scope:** Read-only architecture, storage, security, dependency, licensing, test, and CI audit. No application source code was modified.

---

## 1. Repository & Toolchain Baseline

### 1.1 Git Remotes & Branch State

| Item | Verified value |
|---|---|
| `origin` | `https://github.com/nhprince/Joma.git` (fetch & push) |
| `upstream` | `https://github.com/Mahmud0808/TeleDrive.git` (fetch & push) |
| Default branch | `master` (tracking `origin/master`) |
| Latest upstream tag | `v1.8.1` (`a1717e1d6cdcdb01f2201c44bd64397fbffc10c4`) |
| Fork base commit | `10a6ab7be766eebcda49230117765b8d6e18efde` (30 commits past `v1.8.1`) |
| Pre-audit local commit | `81efee4ff305322adb593ee00ed086dbd535f655` (`added the plan`, adding `docs/plan.md`) |

### 1.2 Verified Build & Runtime Versions

| Tool / Library | Version | Source of truth |
|---|---|---|
| **JDK** | **21** (Temurin in CI) | `jvmToolchain(21)` in `shared/build.gradle.kts`, `ui/build.gradle.kts`, `desktop/build.gradle.kts`; `JavaVersion.VERSION_21` in `android/build.gradle.kts`; upstream commit `6e03fb8f` |
| **Gradle Wrapper** | **9.7.0** (`gradle-9.7.0-bin.zip`) | `gradle/wrapper/gradle-wrapper.properties` |
| **Android Gradle Plugin (AGP)** | `9.4.1` | `gradle/libs.versions.toml` |
| **Kotlin** | `2.4.21` | `gradle/libs.versions.toml` |
| **KSP** | `2.3.11` | `gradle/libs.versions.toml` |
| **Compose Multiplatform** | `1.13.0` | `gradle/libs.versions.toml` |
| **Android Compose BOM** | `2026.09.00` | `gradle/libs.versions.toml` |
| **Android SDK** | `compileSdk = 37` (minor `2`), `minSdk = 26`, `targetSdk = 37` | `shared/build.gradle.kts`, `ui/build.gradle.kts`, `android/build.gradle.kts` |
| **Room KMP** | `2.8.5` (DB schema **v30**, 15 entities, 14 DAOs) | `gradle/libs.versions.toml`, `TeleDriveDatabase.kt`, `shared/schemas/.../1.json..30.json` |
| **SQLite Bundled** | `2.7.1` | `gradle/libs.versions.toml` |
| **Koin BOM** | `4.2.2` | `gradle/libs.versions.toml` |
| **Coroutines / Serialization** | `1.11.0` / `1.11.0` | `gradle/libs.versions.toml` |
| **WorkManager / DataStore / Paging** | `2.11.2` / `1.2.1` / `3.5.1` | `gradle/libs.versions.toml` |
| **Media3 / Coil / Telephoto** | `1.11.1` / `3.6.3` / `0.19.0` | `gradle/libs.versions.toml` |
| **TDLib (Android)** | `com.github.tdlibx:td:1.8.56` (JitPack) | `gradle/libs.versions.toml`, `settings.gradle.kts` |
| **TDLight (Desktop)** | `it.tdlight:tdlight-java:3.5.5+td.1.8.66`, natives `4.0.591` | `gradle/libs.versions.toml`, `shared/build.gradle.kts` |
| **vlcj / libVLC** | `4.12.1` / `3.0.21` (downloaded on Win/Mac builds) | `gradle/libs.versions.toml`, `desktop/build.gradle.kts` |
| **JNA Platform** | `5.19.1` | `gradle/libs.versions.toml` |
| **KitePDF / ArchiveKodec / DataTable / Markdown** | `0.14.0` / `0.2.0` / `0.14.0` / `0.46.0` | `gradle/libs.versions.toml` |
| **PDFBox / Metadata Extractor** | `3.0.5` / `2.19.0` | `gradle/libs.versions.toml` |
| **Foojay Toolchain Resolver** | `1.0.0` | `settings.gradle.kts` |

### 1.3 Gradle Configuration Flags (`gradle.properties`)

- `org.gradle.jvmargs=-Xmx6144m -XX:+UseParallelGC -Dfile.encoding=UTF-8`
- `org.gradle.parallel=true`
- `org.gradle.configuration-cache=true`
- `org.gradle.caching=false` (explicitly disabled because packing task outputs fails on Windows with `"Could not get file mode"`, risking stale intermediates or APKs missing dex)
- `kotlin.code.style=official`
- `kotlin.mpp.applyDefaultHierarchyTemplate=false`

### 1.4 Module Inventory & KMP Targets

| Module | Plugin(s) | Targets | Responsibility |
|---|---|---|---|
| `:shared` | `kotlin.multiplatform`, `android.kotlin.multiplatform.library`, `ksp`, `room`, `kotlin.serialization` | `android`, `jvm("desktop")` | Domain models/use cases, Room DB v30, repos, storage/transfer/sync/publish/crypto engines, `DesktopTelegramClient`, `LocalStreamServer` |
| `:ui` | `kotlin.multiplatform`, `android.kotlin.multiplatform.library`, `kotlin.compose`, `compose.multiplatform`, `kotlin.serialization` | `android`, `jvm("desktop")` | Shared Compose UI, navigation, ViewModels (`sharedUiModule`), Material 3 Expressive theme, Liquid Glass components, localized resources |
| `:android` | `android.application`, `kotlin.compose`, `kotlin.serialization` | Android 8.0+ (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`, universal) | `TdLibTelegramClient`, WorkManager workers, MediaStore, `KeystoreManager`, `BiometricGate`, PiP, `StreamingService`, Android PreviewScreen (Media3) |
| `:desktop` | `kotlin.jvm`, `kotlin.compose`, `compose.multiplatform`, `org.jetbrains.compose.hot-reload` | JVM desktop (Win x64, Linux x64, macOS arm64) | Entry point `Main.kt`, tray, autostart, `WatchService` folder watcher, `DpapiCredentialCipher`/`LocalKeyCredentialCipher`, `vlcj` player, `MediaStreamServer`, installers |

> **Platform limitation (verified):** `shared/build.gradle.kts` explicitly notes TDLight publishes `macos_arm64` only (no Intel macOS build). Windows uses `windows_amd64`, Linux uses `linux_amd64_gnu_ssl3`.

---

## 2. Capability & Completeness Matrix

Status legend: **Complete** (implemented & tested in source), **Partial** (working with concrete gaps), **Missing** (not present).

| Capability | Status | Key source locations | Notes / Gaps |
|---|---|---|---|
| Phone, code, email, 2FA, QR sign-in | **Complete** | `TelegramAuthRepositoryImpl.kt`, `TdLibTelegramClient.kt`, `DesktopTelegramClient.kt` | Registration unsupported by design (`RegistrationRequired`). |
| User-supplied `api_id`/`api_hash` | **Complete** | `TelegramCredentials.kt`, `SettingsRepositoryImpl.kt`, `PreferenceKeys.kt` | Never bundled; encrypted in DataStore via `CredentialCipher`. |
| Proxy support (MTProto/SOCKS5/HTTP) & failover | **Complete** | `ProxyLink.kt`, `ProxyRepositoryImpl.kt`, `ProxyProbe.kt`, `ProxyFailover.kt` | Legacy plaintext fallback remains in `ProxyRepositoryImpl.unseal()`. |
| Multi-drive/channel management | **Complete** | `ChannelRepositoryImpl.kt`, `StorageChannelEntity.kt` | Single-account only; `isStorageChat()` skips ownership re-check on stored IDs. |
| Multiple Telegram accounts | **Missing** | — | Single `tdlib/`, `teledrive.db`, `settings` DataStore, `app.lock`. |
| File manager, search, CTE queries, natural sort | **Complete** | `FileRepositoryImpl.kt`, `FileQueryBuilder.kt`, `FilesScreen.kt`, `SearchScreen.kt` | Rich recursive CTEs; no tags, folder colors, or smart collections beyond Favorites/Offline/Hidden/Archived. |
| Trash, restore, icon ref-counting | **Complete** | `TrashRepositoryImpl.kt`, `PendingDeleteEntity.kt` | Minor: `moveFolderToTrash` doesn't mark child files dirty; `deleteFilesPermanently` stores only `ids.first()` per `PendingDeleteEntity`. |
| Multipart upload/download (> Telegram limit) | **Partial** | `PartUploader.kt`, `PartDownloader.kt`, `FileParts.kt` (512 MiB parts) | Gaps: `uploadInParts` missing `.failWhenIdle(180s)`; resumed split uploads drop `contentHash`; `cancelBackup()` skips `discardParts()`. |
| Transfer queue, pause/resume/cancel, reboot recovery | **Complete** | `TransferQueueDrainer.kt`, `TransferExecutor.kt`, `TransferRepositoryImpl.kt` | Up to 6 concurrent tasks, max 1 upload; Desktop `onTerminalFailure` is a no-op. |
| Upload verification & Free Up Space | **Partial** | `UploadVerifier.kt`, `TransferExecutor.kt:751`, `MediaStoreLocalCopyDeleter.kt` | Checks size + first 1 MiB frame only; unencrypted single-part skips verify; post-upload hash check skipped for `> 512 MiB` before `deleteAfterUpload`. |
| Manifest codec & 3-way sync + caption overrides | **Partial** | `ManifestCodec.kt`, `SyncRepositoryImpl.kt`, `FolderStateSynchronizer.kt`, `PublishOutboxDrainer.kt` | Unknown fields preserved; v30 caption overrides (`72159264`). Gap: no caption-length check (1024/2048); wall-clock LWW; 200k message scan cap. |
| Automatic backup (Android & Desktop) | **Complete** | `BackupRepositoryImpl.kt`, Android workers, `DesktopMaintenanceScheduler.kt`, `DesktopFolderWatcher.kt` | Single backup config per drive (no named backup profiles yet). |
| Client-side AES-256-GCM encryption & key backup | **Partial** | `StreamCrypto.kt`, `DriveKeys.kt`, `PassphraseKdf.kt`, `KeyBackupCodec.kt` | Off by default (`encryptFiles = false`). Strong framed stream crypto; gaps: `KeyBackupCodec` & `encryptBytes` lack AAD; `IndexSnapshot` unencrypted; `upload-thumbs/` plaintext JPEGs left in cache. |
| OS credential protection | **Partial** | `KeystoreManager.kt`, `DpapiCredentialCipher.kt`, `LocalKeyCredentialCipher.kt` | Android Keystore & Windows DPAPI are solid. **Gap**: macOS/Linux store plaintext `master.key` next to encrypted data. |
| App lock / biometric / screenshot blocking | **Partial** | `AppLockManager.kt`, `BiometricGate.kt`, `MainActivity.kt` | Android-only; UI-only and fail-open if no device credential enrolled. Not supported on Desktop. |
| Logout / local wipe | **Partial** | `AndroidLocalDataWiper.kt`, `DesktopLocalDataWiper.kt` | Both retain `filesDir/logs/`; Android retains `filesDir/keys/` and some DataStore keys; neither vacuums SQLite. |
| Gallery, albums, media streaming & previews | **Complete** | `MediaSourceFactory.kt`, `LocalStreamServer.kt`, `MediaStreamServer.kt`, `DesktopPreviewScreen.kt`, `PreviewScreen.kt` | README understates desktop previews (PDF, CSV, Markdown, GIF, archive, inline VLC all exist). Subtle bug: `DesktopBackgroundPolicy` watches `LocalStreamServer` instead of `MediaStreamServer`; `DesktopPlatformScreens` ignores `onEditNote`. |
| Android share-sheet & TV leanback | **Complete** | `AndroidPendingShare.kt`, `AndroidFileImporter.kt`, `AndroidManifest.xml` | Handles `SEND` / `SEND_MULTIPLE`. |
| Localization | **Partial** | `ui/src/commonMain/composeResources/`, `AppLanguage.kt` | English + 18 locales (19 incl. SYSTEM). **Bangla (`bn`) is missing.** |
| Diagnostics / debug logging | **Complete** | `SafeLog.kt`, `DebugLogRecorder.kt`, `AdvancedSection.kt` | Rotating plaintext 2×1 MiB logs; no redacted diagnostic-bundle export UI yet. |
| Windows Explorer mount / WinFsp / FUSE | **Missing** | — | No mount interfaces or drivers exist yet. |
| Public share links / relay / collaboration | **Missing** | — | Deferred per `docs/plan.md`. |
| TODOs / FIXMEs / HACKs / XXXs in `.kt` | None | — | 0 matches across `shared/`, `ui/`, `android/`, `desktop/`. |

### 2.1 Notable Discrepancies Found vs `README.md` / KDocs

1. `README.md` states *"PDFs too on Android"*, understating desktop: `ui/build.gradle.kts` places `kitepdf-compose-viewer`, `archivekodec-io`, `datatable`, and `markdown-renderer-m3` in `jvmCommonMain`, and `DesktopPreviewScreen`/`PreviewPane` render PDFs, CSV/TSV, Markdown, GIFs, archives, and inline VLC video/audio on desktop.
2. `DesktopPreviewScreen.kt` KDoc still says *"Media never plays in the window"* — stale after VLC inline playback was added.
3. `desktop/build.gradle.kts:54-55` duplicates `implementation(libs.telephoto.zoomable)`.
4. Desktop data directories remain hardcoded to upstream `TeleDrive` (`%APPDATA%\TeleDrive`, `~/.local/share/TeleDrive`, `~/Library/Application Support/TeleDrive`, `Downloads/TeleDrive`, `teledrive.db`, `com.drdisagree.teledrive`).

---

## 3. Existing Test Suite Inventory (139 `.kt` files)

| Module / Source set | Files | Gradle task | Scope |
|---|---:|---|---|
| `shared/src/jvmCommonTest` | 22 (18 tests + 4 fakes) | `:shared:desktopTest` | Crypto framing, key backup, exclusions, backup decisions, folder cycles, CRDT merge, filename utils |
| `shared/src/desktopTest` | 80 (66 tests + 14 helpers) | `:shared:desktopTest` | Room migrations (v1–v30), sync harness, caption overrides, split uploads/downloads, `UploadVerifier`, `LocalStreamServer`, `TdlightNativeTest`, cache clear |
| `ui/src/desktopTest` | 22 (19 tests + 3 helpers) | `:ui:desktopTest` | Compose UI tests (PDF, EPUB, CSV, Markdown, archive, search paging, onboarding, focus ring, glass shader, safe nav) |
| `android/src/test` | 6 | `:android:testDebugUnitTest` | Reconnector, `NetworkSettler`, `FileQueryBuilder`, Koin `appModules.verify()`, `GridZoom`, `RemoteKeys` |
| `android/src/androidTest` | 1 | `:android:connectedDebugAndroidTest` | Instrumented `FileDaoTest` (requires Android device/emulator) |
| `desktop/src/test` | 8 | `:desktop:test` | `LocalKeyCredentialCipher`, Koin `desktopModule.verify()`, `MediaStreamServer`, `FragmentedMp4`, `WindowsMeteredProbe`, `IconFileEncoder`, `AnimatedGif` |

> **Important KMP test finding:** `shared/build.gradle.kts` does not configure `androidHostTest`/`androidUnitTest` and `shared/src/commonTest` is empty. All 102 `shared` test files run exclusively via `:shared:desktopTest`. Similarly, all 22 `ui` test files run via `:ui:desktopTest`.

---

## 4. Existing Workflows & CI Audit

### 4.1 Upstream Workflows Present

- `.github/workflows/build.yml` (updated in this task to become **Joma CI**).
  - **Previous gaps fixed:**
    1. **Did not run `:shared:desktopTest` or `:ui:desktopTest`** — 124 of 139 test files were never executed by CI!
    2. Ignored `"**.yml"` in `paths-ignore`, preventing workflow edits from running on push/PR.
    3. Had no explicit `permissions: contents: read`.
    4. Decoded `secrets.KEYSTORE` during ordinary build pushes.
    5. Ran mandatory macOS builds, Fedora Docker `.rpm` verification, AppImage downloads, and FFmpeg cross-compilation on every push.
    6. Uploaded artifacts on every push with default (90-day) retention and `TeleDrive-*` names.
- `.github/workflows/release.yml` (left untouched — manual dispatch, draft releases, `TeleDrive` naming, `secrets.KEYSTORE`, `continue-on-error: true` on Linux/AppImage/macOS). Must be updated during Phase 1/11 branding and signing work.
- `.github/workflows/pages.yml` (left untouched — deploys `website/` to GitHub Pages).
- `.github/actions/build-ffmpeg-decoder/action.yml` (reused as opt-in manual dispatch step in `build.yml`).

### 4.2 New Joma CI Workflow (`.github/workflows/build.yml`)

- **Triggers:** `push` (`master`), `pull_request`, and `workflow_dispatch` (`build_artifacts`, `build_ffmpeg_decoder`, `package_linux`). Doc/asset paths ignored; `.yml` workflow edits **are** validated.
- **Security:** `permissions: contents: read`; no `pull_request_target`; no secrets or keystores; no auto-release or auto-commit.
- **Jobs:**
  1. `shared` (`ubuntu-latest`, JDK 21): `./gradlew :shared:desktopTest :ui:desktopTest --stacktrace`
  2. `android` (`ubuntu-latest`, JDK 21): `./gradlew :android:testDebugUnitTest --stacktrace` + `./gradlew :android:assembleDebug -PsplitAbis=false --stacktrace` (optional FFmpeg decoder & 7-day artifact on `workflow_dispatch`)
  3. `windows` (`windows-latest`, JDK 21): `./gradlew :desktop:test --stacktrace` (optional VLC cache + `:desktop:packageMsi :desktop:packageExe -PciBuild` & 7-day artifact on `workflow_dispatch`)
  4. `linux` (`ubuntu-latest`, JDK 21): `./gradlew :desktop:test --stacktrace` (optional `:desktop:packageDebUser` & 7-day artifact on `workflow_dispatch`)
- **macOS:** Intentionally excluded from mandatory CI per project policy.
- **Caching:** Handled by `gradle/actions/setup-gradle@v5` (no duplicate `~/.gradle` cache). VLC natives cached only during Windows packaging dispatch.
- **Failure reports:** Uploaded on failure with 7-day retention (`if: failure()`).

### 4.3 Local Environment & Verification Status

- Per the project's **CI-first policy**, no JDK, standalone Gradle, Android Studio, Android SDK, emulator, or native toolchain was installed locally, and no local Gradle build was attempted.
- **Optional local Kotlin intelligence:** Developers who later want local Gradle sync or full Kotlin/Compose IDE diagnostics in VS Code/IntelliJ would need a standalone JDK 21 matching `jvmToolchain(21)`. This is strictly optional and not required to contribute.
- **CI live validation status:** Configured and ready to be pushed to `origin`; actual GitHub Actions run results must be inspected via `gh run list` / `gh run view` after push (do not mark passing until confirmed green).

---

## 5. Dependency & Licensing Audit

> *Note: This inventory summarizes verified license metadata checked during audit and flags items requiring legal/source review before public binary distribution. It is not legal advice.*

### 5.1 Repository & Core Native Dependencies

| Component | Source / Coordinate | License | Verification & Notes |
|---|---|---|---|
| **TeleDrive (upstream fork base)** | `Mahmud0808/TeleDrive` | **Apache-2.0** | Verified in `LICENSE` (`Copyright 2026 Mahmudul Hasan Khan`). Must retain license & attribution notices. |
| **TDLib (upstream C++ core)** | `tdlib/td` | **BSL-1.0** | Verified via upstream project docs (Boost Software License 1.0). |
| **tdlibx/td (Android AAR)** | `com.github.tdlibx:td:1.8.56` | **Apache-2.0** (wrapper) + **BSL-1.0** (TDLib core) | Verified GitHub/klibs metadata. Verify transitive OpenSSL/zlib notices inside AAR before release. |
| **tdlight-java (Desktop)** | `it.tdlight:tdlight-java:3.5.5+td.1.8.66` | **LGPL-3.0** | **Copyleft!** Verified from `tdlight-team/tdlight-java` GitHub. Dynamic/replaceable library obligations apply for redistribution. |
| **tdlight-natives (Desktop)** | `it.tdlight:tdlight-natives:4.0.591` | **BSL-1.0** (TDLib) — **verify bundled OpenSSL/zlib** | Unverified transitive C library notices in prebuilt binary JARs. |
| **vlcj (Desktop)** | `uk.co.caprica:vlcj:4.12.1` | **GPL-3.0-or-later** | **Strong copyleft!** Verified from `caprica/vlcj` / Caprica Software. Commercial license exists if ever closed-source. Combined distribution triggers GPLv3 terms unless replaced. |
| **libVLC 3.0.21 (Desktop)** | VideoLAN (`win64.zip`, `arm64.dmg`, Linux pkg) | **LGPL-2.1-or-later** (core) + **mixed plugins (potentially GPL)** | **Needs plugin audit!** `desktop/build.gradle.kts` excludes only `gui/` and `lua/`, keeping all other codec/filter plugins from VLC 3.0.21. |
| **FFmpeg `n6.0` (Android optional)** | `.github/actions/build-ffmpeg-decoder/action.yml` (`ac3 eac3 dca`) | **LGPL-2.1-or-later** (without `--enable-gpl`) | Verify exact flags invoked by `media3`'s `build_ffmpeg.sh` in CI before shipping binaries with `-PwithFfmpegDecoder`. |
| **JNA Platform** | `net.java.dev.jna:jna-platform:5.19.1` | **Apache-2.0 OR LGPL-2.1+** (dual) | Verified from `java-native-access/jna`. Elect Apache-2.0. |

### 5.2 Notable Kotlin / UI / Media Libraries

| Component | Coordinate | License | Status |
|---|---|---|---|
| ArchiveKodec | `io.github.yuroyami:archivekodec-io:0.2.0` | Apache-2.0 | Verified |
| KitePDF | `io.github.yuroyami:kitepdf-compose-viewer:0.14.0` | Apache-2.0 | Verified |
| Compose DataTable | `com.seanproctor:datatable:0.14.0` | Apache-2.0 | Verified |
| Multiplatform Markdown Renderer | `com.mikepenz:multiplatform-markdown-renderer-m3:0.46.0` | Apache-2.0 | Verified |
| MaterialKolor | `com.materialkolor:material-kolor:5.0.1` | MIT (portions Apache-2.0) | Verified |
| Telephoto / Coil / Koin / Kotlin / Compose / AndroidX / Room / PDFBox / metadata-extractor / ZXing / Turbine / JUnit | Various | Apache-2.0 / EPL-1.0 (JUnit 4) | Standard; generate automated SBOM/license report before Phase 11 release (unverified transitive deps). |

### 5.3 Filesystem Integration Candidates (Evaluated, Not Added)

| Candidate | License | Notes |
|---|---|---|
| **WinFsp** | **GPLv3 with FLOSS Exception** (or commercial) | Verified from `winfsp/winfsp`. Compatible with open-source Apache-2.0 apps; forbids mixing with proprietary components; requires explicit copyright notice & link in UI/docs. |
| **Dokany** | **LGPL** (core/driver/DLLs) + **MIT** (tools/wrappers) | Verified from `dokan-dev/dokany`. |
| **rclone** | **MIT** | Verified from `rclone/rclone`. |
| **Tele2Drive** | Restrictive / unclear | **Do NOT copy source code.** Architectural reference only, per `docs/plan.md`. |

---

## 6. Verified Facts vs Assumptions

- **Verified directly in source/git:** Module boundaries, versions, all 30 Room schemas, upload/download/verification/sync/crypto/security/UI/test code paths, recent integrity commits (`6028bd5e`, `81e8c79f`, `3d667e1b`, `72159264`, `7d2ef3cf`, `3b218da9`, `a3308cf2`), upstream base SHA, and absence of local build tools / committed native binaries.
- **Verified externally via documentation/web lookup:** Licenses for `tdlight-java`, `tdlibx/td`, `vlcj`, `WinFsp`, `Dokany`, `rclone`, `jna`, `archivekodec`, `kitepdf`, `datatable`, `material-kolor`, and `multiplatform-markdown-renderer`.
- **Unverified / pending further check:** Transitive binary licenses inside `tdlight-natives`, `tdlibx/td`, and bundled VLC 3.0.21 plugins; exact `media3` `build_ffmpeg.sh` configure flags; live GitHub Actions execution results on `origin`.
