# Route-in v5.3.0

**Two apps in one minimal, frosted-glass Android suite** — combining a powerful **Modes & Routines automation engine (`Route-in`)** with a **strict no-bypass Digital Wellbeing app blocker (`Focus-in`)**, tuned for **Galaxy S24 Ultra (120Hz)** with smooth spring animations, warm alabaster Light mode, and pure `#000000` OLED Black mode.

---

## Download APK (Android 8.0+)

> **Direct 1-click download** — upgrades seamlessly in-place from Route-in v5.2.0 / v5.1.0 with zero data loss:
>
> [![Download Route-in v5.3.0 APK](https://img.shields.io/badge/Download-Route--in_v5.3.0.apk-141413?style=for-the-badge&logo=android&logoColor=white)](https://github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest/download/PulseRoutines-debug.apk)

- **Official Releases Page**: [github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest](https://github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest)
- **Route-in Studio (Live Web Console)**: [route-in-studio-740541695553.asia-southeast1.run.app](https://route-in-studio-740541695553.asia-southeast1.run.app)
- **Backup Raw Link**: [PulseRoutines-debug.apk](https://github.com/purushotthamnayak1-ui/PulseRoutines/raw/apk-download/PulseRoutines-debug.apk)
- **In-App Updates**: Morning auto-update is **ON by default** (~7:30 AM daily with Android 12+ silent `PackageInstaller` self-update + animated progress bar & rollback in **Settings → Software update**).
- **Min Android**: 8.0 (API 26) • **Target SDK**: 35 (Android 15) • **Package ID**: `com.pulseroutines.app`

---

## UI Previews

| Home — Dual Dashboards | Focus-in App Blocker | Profile & Settings | Theme & Colors Studio |
| :---: | :---: | :---: | :---: |
| ![Home Dual Dashboards](docs/screenshots/01_home_dual_dashboard.jpg) | ![Focus-in App Blocker](docs/screenshots/02_focus_in_blocker.jpg) | ![Stacked Settings](docs/screenshots/03_settings_stacked.jpg) | ![Theme & Colors Studio](docs/screenshots/04_theme_colors_studio.jpg) |

---

## Unified Capabilities

### 1. Route-in — Automation Engine (Beyond Samsung Modes & Routines)
- **45+ IF Conditions & Mixed Boolean Logic**: Combine triggers with per-condition **`AND` / `OR` pills** (`A AND B OR C`) and live formula preview, paired with reorderable multi-step `THEN` actions.
- **Real Device Discovery Pickers**: Paired **Bluetooth** devices (with live connected badges), current **Wi-Fi SSID**, active Dual-SIM cards (`SIM 1` / `SIM 2`), **Android Auto** projection status, and installed apps/games.
- **Standalone Car / Android Auto Audio**: Plays your chosen audio file using transient audio focus after a configurable delay so it **never replaces your music player** — your music resumes right where it left off.
- **Live Notification Listener**: Dedicated `RouteInNotificationListenerService` triggers routines from real incoming messages and app notifications.
- **Lost Phone Rescue & Security Actions**: Salted SHA-256 secret SMS keyword triggers carrier-verified (`sentIntent`) **fresh GPS location SMS replies** to your predefined number, **force-lock**, **2-minute high-volume siren**, **temporary return-info wallpaper** (with backup & restore), and **direct Camera2 auto-capture** (Front/Rear video with duration, photo snapshot, and audio recording with duration) stored inside your Private Vault.
- **Hardware Sensor Triggers**: Accelerometer / gyroscope shake gestures and full device sensor inspector.
- **Real Explicit Actions**: Separate ON/OFF actions for Wi-Fi, Mobile Data, Location, and Battery Saver, plus Bluetooth, DND, brightness, media volume, app launch, and custom audio playback.

### 2. Focus-in — Strict Digital Wellbeing App Blocker
- **Time-Based & Overnight Schedules**: Block any set of apps (e.g., Instagram `7:00 PM → 7:00 AM` or weekday work hours `9:00 AM → 5:00 PM`) with searchable multi-app picker and custom day-of-week chips.
- **Strict No-Bypass Locking**: When Strict Mode is enabled and a schedule is active, Focus-in **blocks disabling, editing, or deleting** that rule until the window ends.
- **Anti-Uninstall & Settings Tamper Guard**: Unified **Device Admin + Accessibility Shield** blocks uninstall prompts (Package Installer & Play Store) and guards Device Admin, Accessibility, Usage Access, Date & Time, and App Info (`Force stop` / `Clear data` / `Uninstall`) screens during active strict locks.
- **Monotonic Clock-Tamper Defense**: Anchors `elapsedRealtime` and boot count so manually jumping the clock forward or backward cannot bypass a lock.
- **Live Countdown Shield & Screen Time**: Full-screen dynamically themed lock overlay with live countdown progress bar, persistent foreground countdown notification, `UsageStatsManager` fallback blocking, blocked-attempts counter, and daily screen time tracking.

### 3. Minimal Frosted-Glass UI, Customization & Utilities
- **Dual Stacked Home Dashboards**:
  - **Route-in Dashboard**: Hero progress bar & 3-tile Bento summary (`Active`, `Triggers`, `Lost Mode`).
  - **Focus-in Dashboard**: Shield status badge, strict-lock countdown, active locks, blocked today, and screen time today (tap to open Focus-in).
- **3-Tab Liquid-Glass Island**: Smooth `HorizontalPager` swiping across **`Home | Routines | Focus-in`** with a context-aware **`+` FAB** and dynamic light-shimmer pill.
- **Ringed Profile Photo → Stacked Settings**:
  - **EXIF-fixed photo cropper** (pinch zoom, pan, rotate 90° L/R, brightness) fixing sideways portrait photos on Galaxy S24 Ultra.
  - **Performance & Screen Speed**: Performance / Battery Saver mode toggle + real display refresh-rate selector (`Phone decides` | `Fastest` | `60 Hz`).
  - **Theme & Colors Studio**: `System` / `Light` / `Dark` / **`Black` (OLED `#000000`)**, screen transitions (`Fade` / `Slide` / `None`), `Reduce motion`, 6 live light gradient presets (`Ocean`, `Coral`, `Aurora`, `Emerald`, `Amber`, `Mono`), backdrop style (`Smooth` / `Bands` / `Off`), card corners, and glass glow intensity slider.
  - **History & Undo**: Nested minimalist changelog with one-tap Undo (`↺`) and honest `OK` / `ACTION NEEDED` execution run logs.
  - **Local JSON Backup (Export / Import)**, **4-Step Animated Setup Guide**, **Software Update + 3-Day Auto-Check**, and small **`(i)` info tooltips**.

---

## Honest Android OS Limitations
- **Safe Mode Uninstall Protection**: Standard Android Device Admin + Accessibility guards block uninstall and tampering in normal Android mode. Blocking uninstall in **Safe Mode** requires OS-level **Device Owner** provisioning via ADB (`setUninstallBlocked` + `DISALLOW_SAFE_BOOT`), which Android forbids regular sideloaded apps from enabling on their own.
- **Android 10+ Silent Toggles**: Android restricts silent background toggling of Wi-Fi (opens the system Wi-Fi panel on Android 10+), Mobile Data, and Location unless `WRITE_SECURE_SETTINGS` is granted via ADB.
- **Accessibility / Usage Access / Notification Access**: Must be enabled once by the user in Android Settings for full real-time Focus-in blocking and notification triggers.

---

## Security & Privacy
- **Dual Local Databases**: Route-in (`PulseDatabase` v3) and Focus-in (`focus_in.db`) are cleanly isolated — upgrading from v4.2.0 never risks your existing routines.
- **Android Keystore AES-256-GCM** encryption for Profile & Lost Mode details.
- **Salted SHA-256 constant-time hash** for secret SMS passphrases.
- **Minimal Device Admin** (`<force-lock />` only — no wipe or password-reset policies).
- **Zero telemetry or cloud sync**: Network is used strictly to check GitHub Releases for app updates.
- **100% standalone APK**: Deleting this repository never affects installed devices.

---

## Build from Source
```bash
./gradlew testDebugUnitTest assembleDebug
```

**Developed by: Purushottam Nayak**
