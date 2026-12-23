## Route-in v5.0.0 — Unified Route-in + Focus-in App Blocker, Dual Dashboards & New Icon

### Major Highlights
- **FocusVault Integrated as `Focus-in` Tab**: All Digital Wellbeing time-based app blocking features are now built directly into Route-in under the sleek new 3rd pill tab: **`Home | Routines | Focus-in`** — matched 1:1 to Route-in's minimal stacked frosted-glass theme, dynamic accents, corners, and glow.
- **2 Stacked Home Dashboards**:
  - **Dashboard 1 — Route-in**: Automations hero, dotted progress bar, and 3-tile Bento grid (`Active`, `Triggers`, `Lost Mode`).
  - **Dashboard 2 — Focus-in**: Live shield status badge, active strict-lock countdown, active locks, blocked attempts today, and screen time today (tap to jump straight to `Focus-in`).
- **Context-Aware `+` FAB**: Tap `+` on `Home` or `Routines` to build an automation routine; tap `+` on `Focus-in` to create a time-based app block schedule.
- **New Minimal Clock-Loop App Icon**: Updated launcher icon & in-app logo mark featuring the crisp black dotted circular ring, bold clockwise open arrow, and clock hands on a soft `#ECECEB` alabaster background.
- **Full Focus-in Engine (100% Functional)**:
  - **Time-based & overnight schedules** (e.g., `7:00 PM → 7:00 AM`, custom days of week, multi-app search picker).
  - **Strict No-Bypass Mode**: Refuses disabling, editing, or deleting rules during an active strict window.
  - **Anti-Uninstall & Settings Tamper Guard**: Unified Device Admin + Accessibility guard blocks uninstall prompts (Package Installer & Play Store) and protects Device Admin, Accessibility, Usage Access, Date & Time, and App Info (`Force stop` / `Clear data` / `Uninstall`) screens while a strict lock is active.
  - **Monotonic Clock-Tamper Defense**: Anchors `elapsedRealtime` + boot count so rolling the system clock forward or backward cannot unlock a strict schedule.
  - **UsageStats Fallback & Screen Time**: Live foreground countdown notification + UsageStats fallback blocker + total screen time today.
  - **Safe Dual-Database Upgrade**: Focus-in runs in its own Room DB (`focus_in.db`) and DataStore (`focus_in_shield_prefs`), leaving your existing Route-in routines (`PulseDatabase` v3) completely untouched!
- **Settings Permission Shortcuts**: Quick status & one-tap links for **Focus-in Accessibility Shield**, **Usage Access**, and **Overlay Shield** added under **Settings → Permissions & access**.
- **Updated Repo Visuals & Docs**: Replaced all old v3 screenshots with fresh v5.0.0 UI previews and refreshed full documentation.

### Honest Android OS Notes
- **Anti-uninstall in Safe Mode**: Standard Android Device Admin + Accessibility guards block uninstall and tampering in normal mode. Preventing uninstall inside **Safe Mode** requires provisioning **Device Owner** via ADB (`setUninstallBlocked` + `DISALLOW_SAFE_BOOT`).
- **Android 10+ silent toggles**: Android restricts silent background toggles for Wi-Fi (opens Wi-Fi panel on A10+), Mobile Data, and Location unless `WRITE_SECURE_SETTINGS` is granted via ADB.
