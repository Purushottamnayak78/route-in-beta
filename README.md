# PulseRoutines

A modern, **100% offline Android automation app** inspired by Samsung Modes & Routines — built with **Kotlin, Jetpack Compose, and Material 3**.

Features **standalone Android Auto welcome audio** (without hijacking your music player!), **secret-SMS Lost Phone Rescue** (live GPS reply, lock screen, max volume, 2-minute synthesized siren, temporary owner-details wallpaper, private audio/video recording), and **hardware-backed Android Keystore security**.

---

## Download APK (Android 8.0+)

> **Direct 1-click download** — no coding or Git knowledge needed:
>
> [![Download PulseRoutines APK](https://img.shields.io/badge/Download-PulseRoutines--debug.apk-2DD4BF?style=for-the-badge&logo=android&logoColor=070A12)](https://github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest/download/PulseRoutines-debug.apk)

- **Official Releases Page**: [github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest](https://github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest)
- **Backup Direct Link**: [PulseRoutines-debug.apk (raw)](https://github.com/purushotthamnayak1-ui/PulseRoutines/raw/apk-download/PulseRoutines-debug.apk)
- **Min Android**: 8.0 (API 26) • **Target SDK**: 35 (Android 15)
- **Network Access**: **NONE** (`android.permission.INTERNET` is NOT declared!)

---

## App Previews

*(Design preview mockups matching the in-app Material 3 dark theme)*

| Routines Home | IF → WAIT → THEN Builder | Lost Mode Return Screen | Vault & Security |
| :---: | :---: | :---: | :---: |
| ![Routines Home](docs/screenshots/01_routines_home.jpg) | ![Routine Builder](docs/screenshots/02_routine_builder.jpg) | ![Lost Mode Screen](docs/screenshots/03_lost_mode.jpg) | ![Vault & Security](docs/screenshots/04_vault_security.jpg) |

---

## Key Features & How It Works

### 1. Standalone Car / Android Auto Audio *(No Music Player Hijack!)*
Normally when you trigger audio on Android Auto or Bluetooth, Android launches Spotify/YouTube Music and overwrites your active song. **PulseRoutines fixes that:**
- **IF**: `Android Auto Connected` (or specific Bluetooth car stereo name, e.g., *Hyundai*, *Suzuki*, etc.)
- **WAIT**: `2 seconds` (configurable delay)
- **THEN**: `Play Audio File (Standalone)`
  - Plays your picked local audio clip with **`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`** via `MediaPlayer`.
  - Never opens any music app and never registers a `MediaSession`.
  - Abandons audio focus automatically when finished so your music resumes right where it left off!

### 2. Lost Phone Rescue (Secret SMS Suite)
Configure a **secret passphrase** (stored only as a **salted SHA-256 hash**) and optional **trusted sender phone numbers** (e.g., family members). When an allowed sender texts your passphrase, PulseRoutines can automatically chain:
- **Send Live Location SMS**: Replies with GPS coordinates (`https://maps.google.com/?q=lat,lng`), battery %, and timestamp.
- **Lock Screen Immediately**: Uses minimal Device Admin (`<force-lock />` only).
- **Set Volume to Maximum**: Maxes Alarm, Ring, and Media streams.
- **Play Emergency Siren (default 2 min / 120s)**: Synthesized dual-tone `AudioTrack` siren on `STREAM_ALARM` — sounds loudly **even on Silent/Vibrate**! Includes an instant **Stop** button on the notification and Lost Mode screen.
- **Temporary Lost-Mode Wallpaper**: Generates a crisp dark wallpaper displaying your **Name, Callback Number, Return Message, and optional Reward Note**. Automatically **backs up your original wallpaper** so you can restore it in one tap!
- **Full-Screen Return-Phone Card**: Displays owner details over the lock screen with a direct **Call Owner** button.
- **Private Audio / Video Clips**: Saves `.m4a` / `.mp4` clips privately inside `filesDir/recordings/` (hidden from Gallery, excluded from cloud backups). Always respects Android's visible mic/camera privacy indicators.

### 3. Everyday Samsung-Routines-Style Extras
- Triggers: Android Auto, Bluetooth Device (with name filter), Secret SMS, Wired Headphones, Charging Started, Battery Low, Manual Quick-Run.
- Actions: Wait/Delay, Standalone Audio, Live Location SMS, Lock Screen, Max Volume, Siren, Temp Wallpaper, Lost Screen, Battery Saver, Wi-Fi & Data panel, Flashlight, Record Audio, Record Video, Speak Text (TTS), Vibrate, Alert Notification.

---

## Android OS Compatibility (Honest Notes)

| Action | Behavior on Android 8–15 |
| :--- | :--- |
| Standalone audio (transient ducking) | **100% Automatic** |
| Wait / Delay step | **100% Automatic** |
| Live GPS SMS reply | **100% Automatic** (with SMS + Location permissions) |
| Lock Screen | **100% Automatic** (with minimal Device Admin enabled) |
| Max Volume & 2-min Alarm Siren | **100% Automatic** (even on Silent!) |
| Temporary Lost Wallpaper + Backup/Restore | **100% Automatic** |
| Flashlight & Vibrate | **100% Automatic** |
| Private Audio Clip Recording | **Automatic with visible notification & mic indicator** |
| Battery Saver Toggle | Automatic if `WRITE_SECURE_SETTINGS` granted via ADB; otherwise opens Battery Saver settings |
| Wi-Fi & Mobile Data Toggle | Automatic Wi-Fi on Android 8–9; **Android 10+** restricts silent background toggles, so opens the Internet Quick Panel |

---

## Security & Privacy Architecture

```mermaid
flowchart LR
    SMS["Incoming SMS"] --> Allowlist{"Trusted Sender\nAllowlist"}
    Allowlist -->|Pass| Hash["Constant-Time\nSalted SHA-256"]
    Hash -->|Match| Cooldown{"Cooldown\nRate-Limit"}
    Cooldown -->|OK| Exec["RoutineExecutorService\n(Foreground • Local Only)"]
    Exec --> Vault["Private filesDir/\n(No Backup • No Gallery)"]
    Vault --- KS["Android Keystore\nAES-256-GCM Owner Data"]
```

- **Zero `INTERNET` permission** — mathematically impossible for the app to upload data, track analytics, or contact any remote server.
- **No plaintext SMS trigger passwords** — stored as salted SHA-256 hashes verified with `MessageDigest.isEqual`.
- **Trusted sender allowlist + cooldown** — prevents random SMS spam from triggering actions or draining battery.
- **Android Keystore AES-256-GCM** — encrypts owner name, callback phone, return message, and reward note on disk.
- **Minimal Device Admin** — declares `<force-lock />` ONLY (zero `wipe-data` or `reset-password` permissions).
- **100% Standalone** — deleting this repository never affects any installed copy on your phone.

---

## How to Install & Set Up
1. Download **`PulseRoutines-debug.apk`** from the button at the top.
2. Tap it in **Files → Downloads**, allow **Install unknown apps** if asked, and confirm Play Protect's prompt for a self-signed debug APK.
3. Open **Vault** tab → tap **Grant Permissions** and **Lock Admin** (optional, needed only for Lock Screen action).
4. Open **Lost Mode** tab → enter your owner name, callback number, and message → tap **Save Encrypted Details**.
5. Open **Routines** tab → tap **Car Welcome Audio** to pick your welcome sound file, or tap **Lost Phone Rescue** to set your secret SMS passphrase & trusted phone numbers!

---

## For Developers
```bash
./gradlew testDebugUnitTest assembleDebug
```
The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
