# Contributing to Joma

Thank you for contributing to Joma! Joma is a multiplatform personal cloud drive backed by your own Telegram private channel, forked from TeleDrive with a focus on data integrity, security, and cross-platform polish.

---

## CI-First Workflow

Local JDK/Android SDK installation is **optional**. Every code change is verified on GitHub Actions via [`.github/workflows/build.yml`](.github/workflows/build.yml):

1. **Shared & UI Tests** (`ubuntu-latest`) — `:shared:desktopTest :ui:desktopTest` + dependency inventory
2. **Android** (`ubuntu-latest`) — `:android:testDebugUnitTest` + `:android:assembleDebug`
3. **Windows Desktop** (`windows-latest`) — `:desktop:test` (plus installers on `workflow_dispatch`)
4. **Linux Desktop** (`ubuntu-latest`) — `:desktop:test` (plus `.deb` when `package_linux=true`)

On this fork, `push` events with code changes trigger CI; you can also dispatch manually:

```powershell
gh workflow run build.yml -f build_artifacts=false -f build_ffmpeg_decoder=false -f package_linux=false
```

Before opening or merging a PR, verify that all 4 CI jobs pass.

---

## Project Layout

| Module | Purpose |
|---|---|
| `:shared` | Domain models, repositories, Room DB, crypto, sync, transfer engine, TDLib abstraction |
| `:ui` | Shared Compose Multiplatform UI, navigation, theming, localization resources |
| `:android` | Android app shell, WorkManager transfers, biometric gate, Media3 playback |
| `:desktop` | JVM desktop shell (Windows/Linux), TDLight client, vlcj inline preview, tray lifecycle |
| `docs/engineering/` | Backlog ([`AGENT_BACKLOG.md`](docs/engineering/AGENT_BACKLOG.md)) and live tracker ([`PROGRESS.md`](docs/engineering/PROGRESS.md)) |

---

## Guidelines

- **Keep changes minimal and focused.** One logical fix or feature batch per commit/PR.
- **Add regression tests** in `:shared:desktopTest`, `:ui:desktopTest`, `:desktop:test`, or `:android:testDebugUnitTest` whenever fixing a data-integrity, crypto, sync, or transfer bug.
- **No silent failures.** Never swallow encryption-key, caption-limit, or terminal-transfer errors without logging or surfacing state.
- **Preserve Apache-2.0 attribution** and update [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) when introducing or changing third-party dependencies.
- **Update `docs/engineering/PROGRESS.md`** after verified CI runs so contributors and agents can track state accurately.
