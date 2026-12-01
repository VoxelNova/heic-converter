# HEIC to JPG (com.voxelnova.heicconverter)

Android app that converts HEIC/HEIF photos to JPG.

- Batch conversion (pick many photos at once)
- JPG quality slider (50–100, saved between launches)
- Keeps EXIF: date, camera settings, GPS location (asks for "media location" permission)
- "Share" / "Open with" from any gallery or file manager — conversion starts automatically
- Result is saved to `Pictures/HEIC to JPG`, can be shared right away
- 17 languages, follows the phone language
- No ads, no internet permission, no analytics

## Stack (checked 2026-12-01)

| | Version |
|---|---|
| Android Gradle Plugin | 9.5.3 (built-in Kotlin) |
| Kotlin | 2.4.21 |
| Gradle | 9.8.0 |
| Compose BOM | 2026.11.01 (Material 3 1.5) |
| compileSdk / targetSdk / minSdk | 37.1 / 37 / 29 (Android 10+) |
| Robolectric | 4.18.1 |

## Build

GitHub Actions (`.github/workflows/build.yml`) on every push to `main` or via *Run workflow*.
Needs 4 repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

Artifacts: `google-play-aab`, `release-apk`, `test-apk` (debug, signed with the permanent `app/debug.keystore`).
