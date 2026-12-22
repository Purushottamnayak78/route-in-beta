# PulseRoutines v2.1.0

A **minimal, One UI 7–inspired Modes & Routines app** for Android — optimized for **Galaxy S24 Ultra** (120Hz smooth Compose UI + true `#000000` AMOLED Dark + crisp Light theme switcher) and **100% offline**.

Build **your own** automations from scratch with **multiple IF conditions (`ALL / AND` or `ANY / OR`)** and **multiple reorderable THEN actions** — no forced template clutter! *(Optional starting examples live neatly under **Discover**.)*

---

## Download APK (Android 8.0+)

> **Direct 1-click download** — no coding or Git knowledge needed:
>
> [![Download PulseRoutines v2.1.0 APK](https://img.shields.io/badge/Download-PulseRoutines_v2.1.0.apk-1A73E8?style=for-the-badge&logo=android&logoColor=white)](https://github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest/download/PulseRoutines-debug.apk)

- **Official Releases Page**: [github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest](https://github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest)
- **Backup Raw Link**: [PulseRoutines-debug.apk](https://github.com/purushotthamnayak1-ui/PulseRoutines/raw/apk-download/PulseRoutines-debug.apk)
- **Min Android**: 8.0 (API 26) • **Target SDK**: 35 (Android 15)
- **Network Access**: **NONE** (`android.permission.INTERNET` is NOT declared!)

---

## What's New in v2.1.0

- **Predefined Location SMS Recipient Picker**: When you add **Send live location SMS**, choose **Predefined** (one or more saved phone numbers, comma-separated), **SMS sender** (replies to the triggering secret SMS), or **Both** (deduplicated!).
- **Fresh Live GPS Fix**: Requests a fresh single GPS/Network location fix on Android 11+ (6s timeout) and includes accuracy (`±Xm`) inside the Google Maps link.
- **Battery % & Timestamp Toggle + Multipart SMS**: Toggle extra details and send long alerts cleanly without truncation.

*(See [RELEASE_NOTES.md](RELEASE_NOTES.md) for full details.)*

---

## Minimal Light & AMOLED Dark Previews

*(Design mockups matching the One UI 7 minimal theme)*

| Routines (Light) | Modes (AMOLED Dark) | Multi-IF & THEN Builder | Settings & Theme |
| :---: | :---: | :---: | :---: |
| ![Routines Light](docs/screenshots/01_routines_light.jpg) | ![Modes AMOLED](docs/screenshots/02_modes_amoled.jpg) | ![Multi-IF Builder](docs/screenshots/03_multi_if_builder.jpg) | ![Settings Light](docs/screenshots/04_settings_theme_light.jpg) |

---

## Highlights (v2.0.0+)

- **Minimal One UI 7–Inspired Design**: Zero neon glow, zero heavy gradients — spacious headers, rounded grouped cards, calm Cobalt/Soft Blue accent, subtle 120Hz transitions.
- **Light / AMOLED Dark / System Theme Switcher**: Switch instantly in **Settings → Appearance**. **AMOLED Dark** uses true `#000000` black for **Galaxy S24 Ultra** battery savings.
- **Separate `Modes` & `Routines` Tabs**: Clean empty start — no forced pre-made routines! Optional examples live in the **Discover** sheet.
- **True Multi-IF (`ALL / AND` or `ANY / OR`) Builder**: Combine multiple triggers in one task (e.g., *Android Auto Connected* **AND** *Time 6:00 PM – 11:00 PM* **AND** *Battery above 30%*).
- **Multi-THEN Reorderable Action Chains**: Add, edit, remove, and reorder (`↑ / ↓`) any number of actions step-by-step.
- **Expanded System Library (13 IF conditions • 21 THEN actions)**.

---

## Available IF Conditions & THEN Actions

### IF Conditions (Combine as ALL / AND or ANY / OR)
- **Connections**: Android Auto connected, Bluetooth device (name filter), Wi-Fi connected (SSID filter), Wired headphones
- **Time**: Time period (start–end with **overnight support** & day-of-week chips)
- **Battery**: Charging, Battery below %, Battery above %, Battery low alert
- **Device**: Sound mode (Silent / Vibrate / Normal), Screen state (Locked / Unlocked)
- **Security**: Secret SMS received (**salted SHA-256 hash** + trusted sender allowlist)
- **Everyday**: Start manually

### THEN Actions (Ordered & Reorderable)
- **Flow**: Wait / Delay (seconds)
- **Sound & Standalone Media**: Play audio file standalone (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` — **never opens Spotify or replaces your music player**), Play emergency siren (default 2 min / 120s on `STREAM_ALARM`), Set volume %, Sound mode (Normal / Vibrate / Silent*), Speak text (TTS)
- **Security & Lost Phone**: Send live location SMS (GPS map link + battery %), Lock screen (minimal `<force-lock />` Device Admin), Set temp lost wallpaper (auto-backup & 1-tap restore), Show return-phone card over lock screen, Record private audio clip (`.m4a`), Record private video clip (`.mp4`)
- **Apps & Device**: Open any installed app, Flashlight on/off, Screen brightness %*, Power saving*, Do Not Disturb*, Vibrate, Show notification
- **Connections**: Wi-Fi & Mobile data (direct on Android 8–9; Internet panel on 10+*), Open Bluetooth settings

> *(\*Honest Android OS note: Silent mode / DND require Notification Policy access; Brightness requires Modify System Settings; Power saving silent toggle requires optional `WRITE_SECURE_SETTINGS` via ADB; Android 10+ blocks silent background Wi-Fi/Data toggles so PulseRoutines opens the Internet quick panel.)*

---

## Security & Privacy Architecture

```mermaid
flowchart LR
    SMS["Incoming SMS"] --> Allowlist{"Trusted Sender\nAllowlist"}
    Allowlist -->|Pass| Hash["Constant-Time\nSalted SHA-256"]
    Hash -->|Match| Multi{"Multi-IF Evaluator\nALL (AND) / ANY (OR)"}
    Multi -->|Pass| Cooldown{"Cooldown\nRate-Limit"}
    Cooldown -->|OK| Exec["RoutineExecutorService\n(Foreground • 100% Offline)"]
    Exec --> Vault["Private filesDir/\n(No Backup • No Gallery)"]
    Vault --- KS["Android Keystore\nAES-256-GCM Owner Data"]
```

- **Zero `INTERNET` permission** — impossible for data to leave the device over the network.
- **Hardware-backed AES-256-GCM** encryption for Lost Mode owner details.
- **Salted SHA-256 constant-time SMS verification** + trusted sender allowlist + cooldown.
- **Minimal Device Admin** — declares `<force-lock />` ONLY (no wipe, no password reset).
- **100% standalone** — deleting this repo never affects any installed copy.

---

## Build from Source
```bash
./gradlew testDebugUnitTest assembleDebug
```
