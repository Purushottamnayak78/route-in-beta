## Route-in v4.1.0 — Real Engine Fixes, Split Controls & Direct Camera2 Capture

### Major Functional Fixes
- **Real Notification Trigger Listener**: Added `RouteInNotificationListenerService` so **Notification received** triggers actually fire from WhatsApp, Messages, and any installed app. Includes an **Enable Notification Access** status button right inside Settings and the condition card.
- **Honest Execution Logs & Carrier SMS Verification**: `RoutineExecutorService` no longer marks failed or permission-blocked actions as "OK". **Send live location SMS** now waits for Android's real carrier `sentIntent` callback (reporting `OK`, `No cellular service`, `Radio/Airplane mode ON`, or `Carrier rejected`), explicitly warns when GPS/Location is OFF or permissions are missing, and shows crisp green **`OK`** vs red **`ACTION NEEDED`** badges in **History → Runs**.
- **SMS Trigger Hardening**: Populates full live device state (`Wi-Fi`, `Mobile Data`, `Airplane`, `Power Saving`, `Dark Mode`, `Active Modes`) when evaluating SMS/Notification rules; strips punctuation around secret keywords (`URGENT! RESCUE42.`); requires a passphrase before saving; and logs diagnostic reasons if a keyword SMS is blocked by sender allowlist or cooldown.
- **Separate Explicit ON / OFF Actions**:
  - **Wi-Fi (On / Off)** — Android 8–9 direct toggle; Android 10+ opens Wi-Fi panel (honest OS note).
  - **Mobile data (On / Off)** — Direct via `WRITE_SECURE_SETTINGS` (ADB) or opens Data panel.
  - **Location / GPS (On / Off)** — Direct via `WRITE_SECURE_SETTINGS` (ADB) or opens Location settings.
  - Legacy `TOGGLE_WIFI_DATA` actions migrate seamlessly to `TOGGLE_WIFI`.
- **Direct Camera2 Video & Photo Capture + Audio Duration**:
  - **Record video clip**: Choose **Rear / Front Camera** and **duration (`5s`, `10s`, `15s`, `30s`, `60s`, `120s` or custom 3–180s)** — auto-starts recording immediately with a live countdown and saves `.mp4` directly to the Private Vault.
  - **Take photo**: New action with **Rear / Front Camera** picker — captures an upright JPEG directly to the Private Vault.
  - **Record audio clip**: Quick duration chips (`5s`, `15s`, `30s`, `60s`, `120s`, `300s` or custom) verifying non-empty `.m4a` output.
  - Tap saved **Photos, Videos, or Audio** inside **Settings → Private Vault** to open or play them!
