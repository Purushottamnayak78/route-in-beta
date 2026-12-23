## Route-in v5.2.0 — Light/Dark Home Toggle, Morning Silent Self-Update, Motion-Graphics Setup & Silent Discovery Sync

### What's New
- **Home Screen Header Refined**: Replaced the silent & preview buttons next to your profile photo with a clean **Light / Dark mode toggle** button right beside your ringed avatar.
- **Morning Silent Auto-Update (Enabled by Default)**:
  - Runs automatically every morning (**~7:30 AM local time** via `AlarmManager` + daily `JobScheduler` backup).
  - Uses Android 12+ **`PackageInstaller` + `UPDATE_PACKAGES_WITHOUT_USER_ACTION`** so updates download **and install automatically** once Route-in is its own installer of record (your first self-update asks once to set ownership; subsequent morning updates install silently with zero taps!).
- **Refreshed 5-Step Motion-Graphics Walkthrough**: Completely redesigned initial setup (`OnboardingScreen`) with flowing page-synced sine ribbons, orbiting ambient geometry, spring-physics choreography, animated hero emblem, Android 13–15 Restricted Settings tip, live reacting Theme & Feel preview card, and glowing celebration ready step.
- **Instant Background Discovery Sync**: Caches published Discovery templates locally and refreshes automatically on app startup so new templates pushed from the Web Console appear seamlessly without updating the app.
