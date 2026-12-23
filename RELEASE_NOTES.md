## Route-in v5.8.0 — Pro Mode ADB Guide, Lost-Phone Readiness Tip & Zero-Tap Auto-Update

### What's New
- **Pro Mode (One-Time ADB Guide)**: Added an expandable **Pro Mode (Silent toggles)** card under **Settings → System & security** showing live `WRITE_SECURE_SETTINGS` status, a **1-tap Copy ADB Command** button, step-by-step **PC (USB)** and **No-PC (Wireless Debugging / Shizuku / LADB)** instructions, and an **Unrestricted Battery** shortcut so Samsung Sleeping Apps never delay your 9:00 AM auto-update.
- **Keep Mobile Data & Location ON Tip**: Added clear guidance in **Settings**, **Lost Mode**, and **Send live location SMS** explaining why keeping Data & Location ON ensures instant GPS replies without needing any ADB changes.
- **Improved 9:00 AM Zero-Tap Auto-Update**:
  - Declared `SCHEDULE_EXACT_ALARM` so the daily **9:00 AM** check fires right on time on Android 12–15.
  - Enabled Android 14+ `setRequestUpdateOwnership(true)` in `PackageInstaller.SessionParams` so `Route-in` cleanly holds update ownership after the first in-app update.
  - Updated `checkForUpdates()` to automatically download and start installing when **Auto-update** is ON (instead of waiting on a popup button).
- **Wi-Fi Pro toggle support**: `DeviceControlHelper.setWifi` now also attempts direct toggle when `WRITE_SECURE_SETTINGS` is granted via ADB before falling back to the Wi-Fi panel.

Developed by: **Purushottam Nayak**
