# Auto Decline

> An Android app that silently declines every incoming call from a number that isn't in your contacts.

![Platform](https://img.shields.io/badge/platform-Android%2010%2B-3DDC84) ![Kotlin](https://img.shields.io/badge/language-Kotlin-7F52FF)

<!-- TODO: add a screen recording at docs/demo.gif and uncomment:
![Demo](docs/demo.gif)
-->

## Overview

Spam and robocalls from unknown numbers interrupt the day, and most of the calls people actually want come from numbers they've already saved. Auto Decline lets saved contacts ring through normally and rejects everything else before the phone rings. It uses Android's [`CallScreeningService`](https://developer.android.com/reference/android/telecom/CallScreeningService) API, so it works alongside your existing dialer instead of replacing it.

## Features

- **Contacts-only calling:** a call rings only if the number matches one of your saved contacts.
- **Silent rejection:** unknown callers are disconnected without ringing. Private or withheld numbers never match a contact, so they are declined too.
- **Hide from call log** (optional): blocked calls don't appear in your call history.
- **Hide notification** (optional): no missed-call notification for blocked calls.
- **Offline and private:** no network requests; the only stored data is the two toggle settings.

## Tech Stack

| Layer       | Tools                                                        |
|-------------|--------------------------------------------------------------|
| Language    | Kotlin (JVM target 11)                                       |
| Platform    | Android SDK: min 26, target/compile 35; call blocking needs Android 10 (API 29)+ |
| Android APIs | `CallScreeningService`, `RoleManager`, `ContactsContract.PhoneLookup` |
| UI          | AppCompat, Material Components                               |
| Storage     | `SharedPreferences` (AndroidX Preference)                    |
| Build       | Gradle (Kotlin DSL), Android Studio                          |

## Architecture

### System Overview

```mermaid
flowchart LR
    Caller([Incoming call]) --> Telecom[Android Telecom]
    Telecom -->|onScreenCall| Service[MyCallScreeningService]
    Service -->|PhoneLookup| Contacts[(Contacts provider)]
    Service -->|read toggles| Prefs[(SharedPreferences)]
    Service -->|allow / reject| Telecom
    User([User]) --> Activity[MainActivity]
    Activity -->|request role + permission| System[RoleManager / permissions]
    Activity -->|save toggles| Prefs
```

### Key Classes

```mermaid
classDiagram
    class MainActivity {
        -SharedPreferences prefs
        +onCreate(savedInstanceState)
        -requestCallScreeningRoleIfPossible()
        -updateStatus()
    }
    class MyCallScreeningService {
        +onScreenCall(callDetails)
        -isInContacts(phoneNumber) Boolean
    }
    class CallScreeningService {
        <<Android framework>>
        +respondToCall(details, response)
    }
    CallScreeningService <|-- MyCallScreeningService
    MainActivity ..> MyCallScreeningService : shares pref_hide_log / pref_hide_notif
```

| File | Purpose |
|------|---------|
| [`MainActivity.kt`](app/src/main/java/com/example/autodecline/MainActivity.kt) | Settings screen. Requests `ROLE_CALL_SCREENING` and `READ_CONTACTS`, shows their status, and saves both toggles to `SharedPreferences` (`pref_hide_log`, `pref_hide_notif`). The toggles stay disabled until the role and permission are both granted. |
| [`MyCallScreeningService.kt`](app/src/main/java/com/example/autodecline/MyCallScreeningService.kt) | Called by the system for every incoming call. Looks up the number with `ContactsContract.PhoneLookup`. Contacts are allowed; everything else is disallowed and rejected, and the saved toggles decide whether the call log entry and notification are skipped. |
| [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) | Declares the permissions and registers the screening service with `BIND_SCREENING_SERVICE`. |

## Getting Started

### Prerequisites

- Android Studio (with the Android SDK 35 platform installed)
- A device or emulator running Android 10 (API 29) or newer to test call blocking

### Install and Run

```bash
git clone https://github.com/jlcasti9/Auto-Decline.git
cd Auto-Decline
./gradlew assembleDebug        # build (Windows: gradlew.bat assembleDebug)
./gradlew installDebug         # install on a connected device
```

Or open the project in Android Studio and run the `app` configuration.

> **Note:** `.gitignore` excludes the `/gradle/` directory, so a fresh clone is missing the Gradle wrapper files (`gradle/wrapper/`) and the version catalog (`gradle/libs.versions.toml`) that `app/build.gradle.kts` reads with `libs.*`. Restore them before building from a clean checkout.

### Device Setup

1. Install and open the app.
2. Tap **Grant Contacts Permission** so the app can check incoming numbers against your contacts.
3. Tap **Enable Caller‑ID Role** to give Auto Decline the call-screening role.
4. Once both show as granted, turn on **Hide blocked calls from call log** and **Hide blocked calls notification** if you want them.

### Permissions

| Permission | Why it's needed |
|------------|-----------------|
| `READ_CONTACTS` | Checks whether the caller is a saved contact. |
| `READ_PHONE_STATE`, `READ_CALL_LOG`, `ANSWER_PHONE_CALLS`, `CALL_PHONE` | Declared in the manifest for call handling. Only `READ_CONTACTS` is requested at runtime right now. |

## Testing

```bash
./gradlew test                 # unit tests
./gradlew connectedAndroidTest # instrumented tests (needs a device or emulator)
```

What's covered: only the default example tests from the project template so far. Real tests for the screening logic are on the roadmap.

## Challenges & Lessons

### Scoping out spam detection

**Problem:** The app started out as a caller ID and spam-detection app. Spam detection added a lot of complexity on top of the core feature of blocking unknown callers.\
**Options considered:** Keep building spam detection into the first version, or remove it and ship only contacts-only blocking.\
**Decision:** I removed the spam logic and moved it to the roadmap. A simple contacts-only rule handles the main problem on its own, and spam detection can come back later on top of a working base.

### Learning Android development from scratch

**Problem:** This was my first time using the Android SDK, so I had to research what it is and how its pieces fit together before I could build anything.\
**Options considered:** <!-- TODO: (There really wasn't any other option I considered) -->\
**Decision:** I learned the parts this app needed: the Telecom `CallScreeningService` API, the `RoleManager` call-screening role, runtime permissions, and the Gradle and Android Studio build setup.

## Project Structure

```
.
├── app/
│   ├── build.gradle.kts            # app module build config
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/autodecline/
│       │   │   ├── MainActivity.kt
│       │   │   └── MyCallScreeningService.kt
│       │   └── res/                # layouts, themes, strings, icons
│       ├── test/                   # local unit tests
│       └── androidTest/            # instrumented tests
├── build.gradle.kts                # root build config
├── settings.gradle.kts
└── README.md
```

## Roadmap

- [x] Allow saved contacts, reject all other calls
- [x] Optional hiding of blocked calls from the call log and notifications
- [ ] Spam detection for unknown callers (removed from the first version to keep it simple)
- [ ] Commit the Gradle wrapper and version catalog so a fresh clone builds
- [ ] Unit and instrumented tests for the screening logic
- [ ] Remove unused manifest permissions, or request them at runtime
- [ ] Add a demo GIF

## License

All rights reserved. This is a personal project and is not licensed for reuse.
