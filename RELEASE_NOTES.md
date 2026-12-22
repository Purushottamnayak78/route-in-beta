## What's New in v2.1.0

- **Choose Who Receives Location SMS (Predefined Numbers!)**:
  - When adding or editing **Send live location SMS**, PulseRoutines now asks where to send your location and details with 3 modes:
    - **Predefined** — enter one or more phone numbers (comma-separated, e.g. `+919876543210, +919811122233`). Required before saving so no routine fires without a recipient!
    - **SMS sender** — replies straight back to whoever texted your secret passphrase (falls back to Lost Mode phone on manual run).
    - **Both** — sends to **both** your predefined number(s) **and** the triggering SMS sender, with smart country-code deduplication so nobody gets duplicate texts.
- **Fresh Live GPS Fix + Accuracy**:
  - On Android 11+, PulseRoutines now requests a fresh single GPS/Network fix (6-second timeout) when cached location is stale, and includes accuracy (`±Xm`) inside the Google Maps link SMS.
- **Optional Battery % & Timestamp Toggle**:
  - Choose whether each location SMS includes battery percentage and time, plus automatic owner name header from Lost Mode.
- **Multipart SMS Support**:
  - Long location alerts are split safely with `divideMessage` / `sendMultipartTextMessage` so messages never get cut off or fail.
- **Still 100% Offline & Secure**:
  - Zero `INTERNET` permission, Android Keystore AES-256-GCM owner vault, salted SHA-256 SMS passphrase hashes, and minimal `<force-lock />` Device Admin.
