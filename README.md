# Route-in v4.1.0

A **stunning, liquid-frosted-glass Bento automation app** for Android (formerly PulseRoutines) — optimized for **Galaxy S24 Ultra** (120Hz bouncy spring animations, gliding liquid-light island pill, warm alabaster Light & pure `#000000` AMOLED Dark modes) and built to go **beyond Samsung Modes & Routines**.

---

## Download APK (Android 8.0+)

> **Direct 1-click download** — upgrades seamlessly in-place from PulseRoutines v3.0.0 with zero data loss:
>
> [![Download Route-in v4.1.0 APK](https://img.shields.io/badge/Download-Route--in_v4.1.0.apk-F26649?style=for-the-badge&logo=android&logoColor=white)](https://github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest/download/PulseRoutines-debug.apk)

- **Official Releases Page**: [github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest](https://github.com/purushotthamnayak1-ui/PulseRoutines/releases/latest)
- **Backup Raw Link**: [PulseRoutines-debug.apk](https://github.com/purushotthamnayak1-ui/PulseRoutines/raw/apk-download/PulseRoutines-debug.apk)
- **Auto & Manual Updates**: Open **Top-Right Settings → Software Update** to check manually anytime, or enable the **3-day automatic background update notification**!
- **Min Android**: 8.0 (API 26) • **Target SDK**: 35 (Android 15)

---

## Frosted-Glass Bento Previews

| Home (Frosted Light) | Home (AMOLED Dark) | History Logs & Undo | Profile, Updater & Backup |
| :---: | :---: | :---: | :---: |
| ![Home Light](docs/screenshots/01_home_frosted_light.jpg) | ![Home Dark](docs/screenshots/02_home_amoled_dark.jpg) | ![History Undo](docs/screenshots/03_history_undo.jpg) | ![Profile Settings](docs/screenshots/04_profile_settings.jpg) |

---

## Major Highlights in Route-in v4.1.0

- **Rebrand to `Route-in` & Minimal Icon**: New geometric 6-petal rosette launcher icon inspired by Claude / ChatGPT. Keeps the same package ID so existing users update cleanly in-place!
- **Ultra-Smooth 120Hz Motion & Liquid-Glass Island**: Smooth horizontal page swiping (`Home | Routines | History`) with an elastic gliding active pill and a **liquid-light shimmer band** passing through the frosted-glass pill as you scroll.
- **Real Device Discovery Pickers**:
  - `Bluetooth device` fetches your actual paired devices (with live connected badges).
  - `Wi-Fi network` reads your currently connected Wi-Fi SSID.
  - `Mobile data` detects active Dual-SIM cards (`SIM 1`, `SIM 2`).
  - `Android Auto` checks live car projection status.
  - `App opened` / `Game is being played` picks from real installed apps.
- **45+ Samsung-Style IF Conditions & Mixed Boolean Logic**: Combine triggers freely with per-condition **`AND` / `OR` pills** (`A AND B OR C`) plus a live formula preview, alongside reorderable multi-step `THEN` actions.
- **Futuristic 4-Step Animated Setup Guide**: Welcome animation, Profile creation with built-in photo cropper, interactive Permissions checklist, and Theme / Motion Feel setup (replayable from Settings).
- **Top-Right Settings Hub**: Theme (`System` / `Light` / `Dark`), **Font Size**, **Haptics**, **Click Sounds**, **Performance vs Battery Saver mode**, **History of Changes** shortcut, **JSON Backup (Export/Import)**, **Software Update + 3-Day Auto-Check**, **small `(i)` info tooltip buttons** next to toggles, Hardware Sensors Inspector, Private Recordings Vault, and **Developer Card (`Developed by: Purushottam Nayak`)**.
- **EXIF-Fixed Profile Photo Cropper**: Fixes sideways portrait photos on Galaxy S24 Ultra with pinch-to-zoom, drag-to-pan, Rotate 90° L/R, and brightness adjustment before applying.
- **Standalone Car / Android Auto Audio & Lost Phone Rescue**: Transient audio focus never replaces your music player; secret salted SHA-256 SMS triggers fresh GPS link replies, force-lock, 2-min siren, temp return wallpaper (with backup/restore), and private audio/video capture.

*(See [RELEASE_NOTES.md](RELEASE_NOTES.md) for the full v4.1.0 changelog.)*

---

## Security & Privacy
- **Network used strictly for GitHub Releases update checks** (manual or optional 3-day periodic JobScheduler check — zero telemetry, zero analytics, zero cloud sync of user data).
- **Android Keystore AES-256-GCM** encryption for Profile & Lost Mode details.
- **Salted SHA-256 constant-time hash** for secret SMS trigger passphrases.
- **Minimal Device Admin** (`<force-lock />` only — no wipe or password-reset policies).
- **100% standalone** — deleting this repo never affects any installed copy.

---

## Build from Source
```bash
./gradlew testDebugUnitTest assembleDebug
```

**Developed by: Purushottam Nayak**
