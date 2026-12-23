## Route-in v5.4.0 — Smarter Triggers, Safer Editor & Security Hardening

### What's New
- **Multi-keyword + Case-sensitive matching** for both **Message received (SMS)** and **Notification received** conditions (comma-separated keywords, toggle exact case ON/OFF).
- **SMS sender picker & Contacts integration**: Choose **Any sender** or **Specific contact / number**, plus a one-tap **Pick from contacts** button.
- **Standalone audio playback duration**: Choose how long standalone audio plays before stopping automatically (`10s`, `30s`, `1m`, `2m`, `5m`, custom seconds, or `Full song`).
- **Emergency siren duration**: Quick presets up to `5m` (`15s`, `30s`, `60s`, `2m`, `3m`, `5m`) + custom duration.
- **After routine ends**: Choose **Keep changes**, **Revert earlier state** (restores ringer, volumes, brightness & wallpaper backup), or **Run follow-up action**.
- **No more accidental swipe-down loss**: Routine, Mode, and Focus-in editors now open as full-screen editors with an unsaved-changes discard confirmation dialog.
- **Live Discovery sync on click**:
  - Fixed the **Routines → Discover** button so it opens the live **Discovery Hub** synced from Route-in Studio (instead of old hardcoded examples).
  - Discovery now syncs automatically whenever you tap **Discover** (no unnecessary startup sync).
- **Silent auto-update test (9:45 PM)**:
  - Scheduled the automatic check for **9:45 PM** local time using exact alarm delivery when permitted.
  - Removed the post-install *"Route-in updated"* notification so silent self-updates stay completely quiet.

### Bug Fixes & Security Patches
- **Updater URL & APK integrity validation** (`GitHubUpdater`): Restricted APK downloads and redirects strictly to HTTPS on `github.com` / `githubusercontent.com`, added a 150 MB safety cap, and verified ZIP/APK magic bytes (`PK\x03\x04`) before installing.
- **Lossless upgrade & rollback format**: Stored `caseSensitive`, `endBehavior`, and follow-up actions backward-compatibly inside the existing Room v3 schema so neither upgrading nor rolling back ever wipes saved routines.
- **Fixed Routines Discovery screen mismatch** (`RoutinesScreen`) and cleaned up dead template modal code.
- **Fixed SMS badge warning** incorrectly prompting *"Set SMS key"* when multi-keyword mode was configured.
- **Route-in Studio v2** (cloud web console) synced with all new fields, search boxes, security headers, strict schema validation, hardened Firestore rules, and **History & Rollback** version control.

Developed by: **Purushottam Nayak**
