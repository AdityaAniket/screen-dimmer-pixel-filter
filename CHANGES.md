# Changes for Android 16 (API 36)

Build: AGP 8.13.2, Gradle 8.13, JDK 17, compileSdk/targetSdk 36, minSdk 26, namespace, no support library.
Overlay: TYPE_SYSTEM_OVERLAY -> TYPE_APPLICATION_OVERLAY, alpha 0.79 (Android 12+ touch pass-through rule),
         cut-out aware, oversized window, pixel-exact bitmap, drawable rebuilt on every pattern shift.
Optional: AccessibilityService mode (TYPE_ACCESSIBILITY_OVERLAY) = covers status/nav bar, full opacity.
Service: foreground service type specialUse, notification channels, POST_NOTIFICATIONS, getForegroundService
         PendingIntents with FLAG_IMMUTABLE, null-intent and rotation crash fixes.
UI: edge-to-edge insets, direct "Display over other apps" settings page, QS tile via startActivityAndCollapse,
    long-press launcher icon -> Configure.
Removed: WRITE_SETTINGS / Samsung backlight hack, jcenter, obsolete permission screenshots, old APK, IDE files.
