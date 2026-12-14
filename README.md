# Auto Decline

An Android app that automatically declines incoming calls from numbers that aren't in your contacts. Calls from saved contacts ring through normally; every other call is rejected before the phone rings.

It uses Android's [`CallScreeningService`](https://developer.android.com/reference/android/telecom/CallScreeningService) API, so it works alongside your existing dialer. It doesn't replace it.

## Features

- **Contacts-only calling:** a call rings only if the number matches one of your saved contacts.
- **Silent rejection:** unknown callers are disconnected without ringing.
- **Hide from call log** (optional): blocked calls don't appear in your call history.
- **Hide notification** (optional): no missed-call notification for blocked calls.

## Requirements

|                      |                                                                                                                                            |
| -------------------- | ------------------------------------------------------------------------------------------------------------------------------------------ |
| Android version      | 10 (API 29) or newer to block calls. The app installs on Android 8.0 (API 26) and up, but call screening isn't available below Android 10. |
| Target / compile SDK | 35                                                                                                                                         |
| Language             | Kotlin, JVM target 11                                                                                                                      |
| Build tooling        | Android Studio + Gradle (Kotlin DSL)                                                                                                       |

## Setup on the device

1. Install and open the app.
2. Tap **Grant Contacts Permission** so the app can check incoming numbers against your contacts.
3. Tap **Enable Caller‑ID Role** to give Auto Decline the call-screening role.
4. Once both show as granted, turn on **Hide blocked calls from call log** and **Hide blocked calls notification** if you want them.

The status text on the main screen shows whether the role and the permission are currently granted. The toggles stay disabled until both are.

## How it works

| File                                                                                               | Purpose                                                                                                                                                                                                                                                        |
| -------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| [`MainActivity.kt`](app/src/main/java/com/example/autodecline/MainActivity.kt)                     | Settings screen. Requests `ROLE_CALL_SCREENING` and `READ_CONTACTS`, and saves both toggles to `SharedPreferences` (`pref_hide_log`, `pref_hide_notif`).                                                                                                       |
| [`MyCallScreeningService.kt`](app/src/main/java/com/example/autodecline/MyCallScreeningService.kt) | Called by the system for every incoming call. Looks up the number with `ContactsContract.PhoneLookup`. Contacts are allowed; everything else is disallowed and rejected, and the saved toggles decide whether the call log entry and notification are skipped. |
| [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml)                                          | Declares the permissions and registers the screening service with `BIND_SCREENING_SERVICE`.                                                                                                                                                                    |

Calls with no number (private or withheld) never match a contact, so they are declined too.

## Building

Open the project in Android Studio and run the `app` configuration, or build from the command line:

```sh
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
./gradlew installDebug         # install on a connected device
```

Tests:

```sh
./gradlew test                 # unit tests
./gradlew connectedAndroidTest # instrumented tests (needs a device or emulator)
```

> **Note:** `.gitignore` excludes the `/gradle/` directory, so a fresh clone is missing the Gradle wrapper files (`gradle/wrapper/`) and the version catalog (`gradle/libs.versions.toml`) that `app/build.gradle.kts` reads with `libs.*`. Restore them before building from a clean checkout.

## Permissions

| Permission                                                              | Why it's needed                                                                                     |
| ----------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------- |
| `READ_CONTACTS`                                                         | Checks whether the caller is a saved contact.                                                       |
| `READ_PHONE_STATE`, `READ_CALL_LOG`, `ANSWER_PHONE_CALLS`, `CALL_PHONE` | Declared in the manifest for call handling. Only `READ_CONTACTS` is requested at runtime right now. |

The app makes no network requests and stores nothing besides the two toggle settings.
