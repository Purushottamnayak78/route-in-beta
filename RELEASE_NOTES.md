## Route-in v5.1.0 — Focus-in Lock & 5-Min Bypass, System Feature Blocks, Discovery Web Console, Daily Auto-Update + Rollback & Smart Permissions

### What's New
- **Running Focus-in Schedules Strictly Locked**: While any Focus-in schedule is running, **Edit, Delete, and Turn-Off controls are completely hidden and blocked** (enforced both in the UI and `FocusRepository`).
- **One-Time 5-Minute Bypass Pass**: Per-schedule toggle (**Allow 5-min bypass (once)**). When enabled on a running schedule, you can tap **`Use 5-min bypass (once)`** from the rule card or block screen to unlock apps for 5 minutes **only once** per schedule window — apps automatically re-lock after 5 minutes while system/anti-uninstall guards stay active.
- **Block System Features & Specific Settings**: Per-schedule checkboxes to block:
  - App Installer & Uninstalls (`Package Installer`)
  - Device Admin Settings
  - Accessibility Settings
  - Usage Access Settings
  - App Info / Force Stop / Clear Data
  - Date & Time Settings
  - Developer Options
  - Play Store
  - All System Settings
- **Discovery Hub + Web Console (1-Click Publish)**:
  - New **Discovery** screen (reachable from Home & Focus-in) serving pre-configured routines and predefined Focus-in schedules with 1-tap **Enable** (live GitHub sync + offline bundled fallback).
  - Standalone **Web Console** (`docs/console/index.html`) to create, edit, test in an interactive phone preview, validate, and publish updates directly to `discovery/catalog.json` in one click!
- **Dedicated Updates Hub, Daily Auto-Update & Rollback**:
  - **Auto-update check is ON by default** and now checks every **1 day** (upgraded from 3 days).
  - New **Software update** screen with an **animated glowing download progress bar** (real byte progress, MB downloaded/total, Cancel button).
  - **All Releases & Rollback**: Browse previous GitHub releases and download any older version to roll back (with backup reminder).
- **Smart Auto-Hiding Permissions Section + Restricted Settings Guide**:
  - **Permissions & access** automatically **disappears completely** once all required permissions are granted (refreshes live when returning from Android Settings).
  - When pending, shows only missing permissions plus a step-by-step **Android 13–15 "Allow restricted settings"** guide and direct **`Open App Info`** button.
- **Safe Non-Destructive Upgrade**: `FocusDatabase` migrated cleanly `v1 → v2` (`MIGRATION_1_2`) — zero data loss for existing routines or Focus-in schedules.
