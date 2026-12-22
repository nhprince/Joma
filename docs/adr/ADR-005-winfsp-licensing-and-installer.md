# ADR-005: WinFsp Licensing, Detection, and Installer Strategy

- **Status:** Proposed (pending owner sign-off)
- **Date:** 2026-12-22
- **Scope:** Windows desktop distribution (`FS-04`, `FS-06`)

## Context

Mounting Joma as a Windows drive letter (e.g. `M:\`) requires a user-mode filesystem driver. **WinFsp** is the mature, widely deployed Windows solution, licensed under **GPLv3 with a FLOSS Exception**.

## Decision

1. **Separate system dependency:** Do **not** silently bundle the WinFsp kernel driver inside Joma's base installer.
2. **Runtime detection:** Detect an existing WinFsp installation cleanly at startup/settings open. If absent, keep the virtual drive feature disabled and offer a link/instructions to install WinFsp officially.
3. **Attribution:** Record WinFsp in [`THIRD_PARTY_NOTICES.md`](../../THIRD_PARTY_NOTICES.md) and surface license attribution in the Desktop Mount Settings screen (`FS-06`).
4. **Graceful fallback:** All core Joma desktop features (browse, backup, inline VLC preview, sync) continue working identically when WinFsp is not installed.

## Consequences

- Keeps Joma's base Windows `.msi`/`.exe` smaller and free of kernel-driver signing/UAC complexity.
- Clean licensing boundary and clear user consent before installing a system driver.
