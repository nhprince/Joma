# Privacy Policy

Joma is a **local-first, user-owned** client that stores files inside your own private Telegram channel. Joma does **not** operate any central cloud storage, analytics, advertising, or telemetry servers.

---

## What Stays on Your Device

- Local SQLite/Room index (`joma.db`) for fast browsing, search, and offline metadata
- TDLib / TDLight session files and temporary download/upload caches
- Optional diagnostic logs (`logs/`, `joma-log.txt`) stored locally in the app data directory

## What Is Sent to Telegram

When you sign in and use Joma, the app communicates directly with **Telegram's servers** using TDLib / TDLight:

- Your Telegram authentication session (phone number, verification code, optional 2FA password — never sent to Joma maintainers)
- Files, thumbnails, folder state, and index snapshots uploaded to your own private storage channel
- When **client-side encryption** is enabled, file payloads, folder state, and index snapshots are encrypted on-device before upload. Telegram still receives standard messaging metadata (sizes, timestamps, message count).

## Data Deletion & Logout

Using **Log out / Wipe local data** in Joma:

- Removes local logs (`logs/`, `joma-log.txt`)
- Clears database tables and runs `VACUUM` on desktop
- Clears cached in-memory file keys and temporary files

Files already uploaded to your Telegram private channel remain under your control inside Telegram until you delete them.

## Third-Party API Disclaimer

Joma is an independent open-source client built on Telegram's TDLib / TDLight API and is **not** affiliated with, endorsed by, or sponsored by Telegram Messenger Inc. Your use of Telegram's infrastructure is governed by [Telegram's Privacy Policy](https://telegram.org/privacy) and [Terms of Service](https://telegram.org/tos).
