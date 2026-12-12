# Pixel Filter (Android 16 port)

A fork of [pelya/screen-dimmer-pixel-filter](https://github.com/pelya/screen-dimmer-pixel-filter)
by Sergii Pylypenko. It dims AMOLED screens below the minimum brightness by turning off
individual pixels. This fork makes the app build and run on Android 16 (API 36).

Tested on: Honor 200 Pro, Android 16. Other devices are untested.

## What changed from upstream 2.4
- Overlay type updated to `TYPE_APPLICATION_OVERLAY`; window alpha kept at 0.79 so Android 12+ does not block touches.
- Foreground service with a declared type, notification channels and notification permission.
- Edge-to-edge layout, direct "Display over other apps" settings page, working quick-settings tile.
- Optional Accessibility mode: draws above the status and navigation bars, with no opacity cap.
- Fixed crashes when the phone rotates while the light sensor is on.
- Builds with Gradle 8.13 / AGP 8.13 / JDK 17 on GitHub Actions. Removed the old Samsung backlight hack.
See `CHANGES.md` for details.

## Limitations
In the default mode Android does not let apps draw over the status bar, navigation bar or
notification shade, and the darkest pattern is about 20% lighter than in the original.
The optional Accessibility mode removes both limits.

## Building
Fork the repo, add the repository secrets `KEYSTORE_B64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
`KEY_PASSWORD` (your own signing key), then run the **Build APK** workflow and download the artifact.
Without the secrets the APK is signed with a throwaway debug key.

## Upstream status (2015 note)
The original author marked the project abandoned because Android 8+ blocks overlays on system
bars. That limit still applies to the default mode.

## License
BSD 3-clause. Copyright (c) 2015 Sergii Pylypenko. See `LICENSE`, which is unchanged.
