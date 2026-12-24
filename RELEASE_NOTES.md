## Route-in v5.10.0 — CRED / GPay UPI-Safe Mode & Lean Accessibility

### What's New
- **Fast UPI / Banking-Safe Mode (No Accessibility needed):** Sped up [`FocusMonitorService`](app/src/main/java/com/pulseroutines/app/focusin/protection/FocusMonitorService.kt) Usage-Access polling to **`800 ms`** whenever Accessibility is OFF. You can now keep **Accessibility OFF** so **CRED, Google Pay (GPay), PhonePe, Paytm, and banking apps** work with zero payment warnings — while **all Route-in routines**, **Focus-in scheduled app blocking**, **5-min bypass**, and **Device Admin uninstall lock** stay active!
- **One-tap "Pause Accessibility for CRED / GPay":** Added a **UPI / Banking Safe Mode** card inside **Focus-in → Shield Checklist** using Android's official `disableSelf()` API (only available when no strict Focus-in lock is actively running).
- **Leaner Accessibility config:** Removed unused flags (`flagIncludeNotImportantViews`, `flagReportViewIds`, `flagRetrieveInteractiveWindows`) from `accessibility_service_config.xml` so the service keeps a minimal footprint.

Developed by: **Purushottam Nayak**
