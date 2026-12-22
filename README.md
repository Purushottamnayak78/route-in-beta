# PulseRoutines v3.0.0

A **stunning, frosted-glass Bento automation app** for Android — optimized for **Galaxy S24 Ultra** (120Hz bouncy spring animations + warm alabaster Light & pure `#000000` AMOLED Dark modes) and built to go **beyond Samsung Modes & Routines**.

---

## Download APK (Android 8.0+)

> **Direct 1-click download** — no coding or Git knowledge needed:
>
> [![Download PulseRoutines v3.0.0 APK](https://img.shields.io/badge/Download-PulseRoutines_v3.0.0.apk-F26649?style=for-the-badge&logo=android&logoColor=white)](https://github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest/download/PulseRoutines-debug.apk)

- **Official Releases Page**: [github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest](https://github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest)
- **Backup Raw Link**: [PulseRoutines-debug.apk](https://github.com/purushotthamnayak1-ui/PulseRoutines/raw/apk-download/PulseRoutines-debug.apk)
- **Future Updates**: Built-in **Profile & Settings → Software Update → Check** pulls new APKs directly from GitHub inside the app!
- **Min Android**: 8.0 (API 26) • **Target SDK**: 35 (Android 15)

---

## Frosted-Glass Bento Previews (v3.0.0)

| Home (Frosted Light) | Home (AMOLED Dark) | History Logs & Undo | Profile, Updater & Backup |
| :---: | :---: | :---: | :---: |
| ![Home Light](docs/screenshots/01_home_frosted_light.jpg) | ![Home Dark](docs/screenshots/02_home_amoled_dark.jpg) | ![History Undo](docs/screenshots/03_history_undo.jpg) | ![Profile Settings](docs/screenshots/04_profile_settings.jpg) |

---

## Major Highlights in v3.0.0

- **Editorial Frosted-Glass Bento UI** with **Ink Black**, **Coral Terracotta**, and **Warm Cream** accent tiles, floating dark pill navigation bar, standalone circular coral `+` FAB, and **bouncy spring animations** on every button/card.
- **Light / AMOLED Dark / System Theme Switcher** right inside **Profile & Settings**.
- **All Hardware Phone Sensors as IF Conditions**: Gyroscope wrist twist, **Shake phone** (Gentle / Normal / Hard sensitivity — e.g. *Shake → Toggle Flashlight ON/OFF*!), Flip face down, Proximity covered, Ambient light lux (dark/bright), Magnetometer field, Step detector, and Barometer pressure change!
- **Live Hardware Sensor Inspector** showing every real sensor detected on your phone.
- **In-App `Check for Update`** pulling directly from GitHub Releases with progress bar & changelog dialog.
- **History Logs + One-Tap `Undo`**: Revert edits, flips, creations, and deletions right from the **History** tab.
- **Local Backup (Export / Import JSON)**: Save and restore all your routines, modes, and theme safely on-device.
- **Editable Local Profile**: Custom profile photo, display name, bio, and contact details (encrypted locally with Android Keystore AES-256-GCM).
- **Standalone Car / Android Auto Audio**: Plays picked audio clips via `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` — never replaces Spotify/music player!
- **Lost Phone Rescue**: Secret SMS (salted SHA-256 + trusted sender allowlist) sends **fresh GPS link (±accuracy)** to **predefined number(s)**, SMS sender, or both; locks screen; sounds a 2-min synthesized siren; sets temp return wallpaper (with backup/restore); and saves private audio/video clips.

*(See [RELEASE_NOTES.md](RELEASE_NOTES.md) for the complete v3.0.0 changelog.)*

---

## Security & Privacy
- **Network used strictly for user-triggered `Check for update`** (GitHub Releases only — zero background telemetry, zero analytics, zero cloud sync of user data).
- **Android Keystore AES-256-GCM** encryption for Profile & Lost Mode details.
- **Salted SHA-256 constant-time hash** for secret SMS trigger passphrases.
- **Minimal Device Admin** (`<force-lock />` only — no wipe or password-reset policies).
- **100% standalone** — deleting this repo never affects any installed copy.

---

## Build from Source
```bash
./gradlew testDebugUnitTest assembleDebug
```
