# Tenda F3 Manager

Android companion app for the Tenda F3 router (firmware V12.01.01.48(156)_multi).

## Features
- Opens the router at `http://192.168.0.1/` in a desktop-style WebView.
- Attempts local automatic login using the password configured in app Settings (default: `Srabon`).
- Optional macro recorder for page clicks and form changes, configured after installation.
- Router page shortcuts for Status, Bandwidth Control, and Administration.
- GitHub Actions builds a universal APK (no ABI splits) on pushes to `main`.

## Build
Open the repository in Android Studio or run `gradle assembleDebug` with JDK 17 and Gradle 8.9.

The APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

## Important limitations
Router firmware pages vary. Automatic login and macro selectors may need adjustment for this exact firmware. The app embeds the original router interface for device management; bandwidth controls and password changes are performed by the router firmware UI. The app's Settings password only changes the locally stored login credential, not the router's admin password.

The app does not yet have a verified direct parser for connected devices or a native bandwidth-control API. The router's desktop interface remains available in the embedded browser for those operations.
