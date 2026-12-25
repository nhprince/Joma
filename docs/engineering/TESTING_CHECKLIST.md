# Joma Real-Machine Testing Checklist

Use this checklist to validate Joma builds downloaded from GitHub Actions (`joma-windows-installers` and `joma-android-debug`).

## Recommended Environment: Windows Sandbox vs Real Machine

- **Use Windows Sandbox for:** clean first-time install, UI/branding audit, onboarding, Telegram sign-in, basic upload/download/streaming, tray behavior, Storage Health audit, Backup Profiles, Tags, uninstall check, and zero-trace cleanup.
- **Also test on a real machine (or persistent VM) for:** session/settings persistence across **reboot**, upgrade-over-existing-install, real GPU video playback smoothness, real DPAPI key persistence, and side-by-side isolation with upstream TeleDrive.

> **Note:** Everything inside Windows Sandbox is wiped when you close the Sandbox window. Do **not** test "survive reboot" inside Sandbox.

---

## 1. Install, Identity & Isolation (`CORE-01`, Rebrand)
- [ ] Run `Joma-<version>.msi` (or `.exe`) as a normal user (per-user install, no admin prompt on real Windows).
- [ ] Verify app name, window title, Start menu shortcut, and tray tooltip show **Joma** (no "TeleDrive").
- [ ] Verify data directory is `%APPDATA%\Joma` and DB file is `joma.db`.
- [ ] Open **Settings → About**:
  - [ ] Source code link points to `https://github.com/nhprince/Joma`.
  - [ ] **No** upstream Buy Me a Coffee button and **no** upstream Telegram channel link (`DrDsProjects`).
- [ ] Open **Settings → Appearance → Language**: confirm **Bangla (`bn`)** (`বাংলা`) is listed and switches UI labels cleanly (`CORE-02`).

## 2. Onboarding & Encryption (`SEC-01..04`, `SEC-06`)
- [ ] Enter your own `api_id` and `api_hash` from [my.telegram.org](https://my.telegram.org).
- [ ] Sign in via phone code or QR code.
- [ ] Create a new private drive and enable **Encrypt uploads** with a recovery passphrase.
- [ ] Confirm encrypted key backup succeeds without errors.

## 3. Core Drive, Transfers & Reliability (`FIX-01..05`, `REL-01..09`)
- [ ] Upload a small file, a medium file, and a larger file; confirm completion.
- [ ] Rename a file and create/rename a folder.
- [ ] Open a text note in Desktop preview and click **Edit** (`FIX-04`); save and verify changes persist.
- [ ] Stream a video inline and seek forward/backward.
- [ ] Close the main window **while a video is actively streaming**: confirm the app stays resident in the system tray (`FIX-03`).
- [ ] Start a larger upload, cancel it mid-way (`REL-04`), and verify it leaves no stuck/broken entry.
- [ ] Move a file to Trash, restore it, then delete a test file permanently.

## 4. Available Settings UI (`REL-10`)
- [ ] **Settings → Storage → Storage Health:** click **Run Audit**; confirm the healthy/issue summary displays without modifying any files.

**Not currently testable:** Backup Profiles and Tags/Metadata settings cards are intentionally hidden on `audit-fixes`. Their data-layer scaffolding exists, but profiles are not yet consumed by the backup engine and tags/styles are not yet wired into file/folder workflows. Do not treat these as beta features until the cards are restored after end-to-end implementation.

## 5. Diagnostics & Wipe (`CORE-03`, `SEC-05`)
- [ ] Enable Debug logging in **Settings → Advanced**, trigger a couple of actions, export the diagnostic log (`cacheDir/exports/joma-log.txt`), and inspect it to confirm tokens/API hash/secrets are redacted.
- [ ] Log out via **Settings → Account → Log out** and verify local logs/DB/keys are wiped.

## 6. Android Smoke Test (`joma-android-debug`)
- [ ] Install the universal debug APK.
- [ ] Verify app icon, **Joma** label, warm yellow theme, and Bangla language option.
- [ ] Sign in with your own `api_id` / `api_hash`, open the same drive created on Windows, and confirm files sync cleanly.
- [ ] Test biometric app lock (if enabled on device) and encrypted video seeking.

## 7. Uninstall
- [ ] Uninstall Joma from Windows Settings / Apps and confirm clean removal.
