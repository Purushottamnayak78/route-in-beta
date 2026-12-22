## Major Update — PulseRoutines v3.0.0

A massive design and feature overhaul inspired by modern editorial **frosted-glass Bento** interfaces — built to surpass Samsung Modes & Routines!

### Design & Animations
- **All-New Frosted-Glass Bento UI**: Warm alabaster Light mode (`#EEEEEC`) with translucent frosted cards, crisp Ink Black (`#121214`) & Coral Terracotta (`#F26649`) accent tiles, oversized tabular hero metrics, and dotted progress ruler.
- **AMOLED True Black Dark Mode**: Pure `#000000` smoked-glass theme engineered for **Galaxy S24 Ultra** battery savings and contrast.
- **Floating Pill Navigation + Coral `+` FAB**: Sleek dark pill bottom bar paired with a standalone circular coral `+` create button.
- **Bouncy Spring Animations Everywhere**: Tactile press-compression + `Spring.DampingRatioMediumBouncy` recoil, haptic ticks, animated hero counters, and smooth fade+scale tab transitions at 120Hz.

### Major New Features
- **All Hardware Phone Sensors as IF Conditions (`SensorMonitorService`)**:
  - **Phone Shaken** (accelerometer/gyroscope with **Gentle / Normal / Hard** sensitivity!) — e.g. *Shake → Toggle Flashlight ON/OFF* or *Shake → Open App*.
  - **Double Wrist Twist** (gyroscope), **Flipped Face Down**, **Proximity Covered**, **Dark Room / Bright Light (lux)**, **Magnetic Dock / Field (µT)**, **Walking / Step Motion**, and **Barometer Pressure Change**.
  - Battery-smart: listens ONLY to sensors used by currently enabled routines and stops automatically when none are enabled.
  - **Available Hardware Sensors Inspector** inside **Profile & Settings** listing every real sensor detected on your phone.
- **3-Way Flashlight Action (`Off | On | Toggle Flip`)**: Shake once to turn flashlight ON, shake again to turn it OFF!
- **In-App `Check for Update` (GitHub Releases)**: Pulls the latest release straight from GitHub inside the app, displays What's New notes, downloads with a live progress bar, and launches Android's installer via scoped `FileProvider`. *(Network is used ONLY when you tap Check — zero background telemetry.)*
- **History Logs + One-Tap `Undo`**: Every create, edit, toggle, and delete is recorded with a full snapshot. Tap **`Undo`** right next to any entry to restore deleted routines, revert edits, or flip toggles back instantly.
- **Local Backup (Export / Import JSON)**: Save and restore all your routines, modes, and theme preference via Android's Storage Access Framework (no extra storage permissions needed).
- **Editable Profile (Photo, Name, Bio & Contact)**: Tap your avatar in **Home** or **Profile & Settings** to customize your profile photo and details locally (encrypted with Android Keystore AES-256-GCM).
- **Theme Switcher**: Switch instantly between **`System` | `Light` | `Dark`** inside **Profile & Settings**.

### Security & Privacy
- Profile, Lost Mode contact details & SMS passphrases stay **encrypted locally** (Android Keystore AES-256-GCM + salted SHA-256 constant-time hash).
- Zero analytics, zero cloud sync, zero background network calls.
- Minimal Device Admin requests **`<force-lock />`** only (no wipe/password-reset policies).
