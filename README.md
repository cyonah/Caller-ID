# Caller Identity

A lightweight Android caller-ID and spam-blocking app (a fork of [Benojir/Caller-ID](https://github.com/Benojir/Caller-ID)).
It shows a small popup with the caller's name and location when an unknown number calls, flags known spammers, and can block them automatically.

## Features

- Caller popup for incoming calls (and optionally outgoing calls to unsaved numbers), shown at the top of the screen so it never covers the answer/decline buttons
- Spam warning with the spam category, in a red popup
- Optional blocking: all spam, only top spammers, all unknown numbers, or all calls
- Notification for every blocked call
- Manual number lookup
- Setup checklist on the home screen that shows exactly what is still missing

## Get the APK (built in the cloud by GitHub)

1. Open your repository on github.com.
2. Click the **Actions** tab (top menu, between "Pull requests" and "Projects").
3. Click the newest run in the list (top row, named **Build APK**). A green tick means it finished.
4. Scroll to the very bottom of the run page, to the section called **Artifacts**.
5. Click **caller-id-debug-apk**. A ZIP file downloads.
6. Open the ZIP and copy the `.apk` file inside to your phone.
7. On the phone, tap the `.apk` file, then tap **Install**. If Android blocks it, tap **Settings** in the warning and switch on **Allow from this source**, then go back and tap **Install** again.

You can also start a build by hand: **Actions** tab → **Build APK** (left list) → **Run workflow** button (right side) → green **Run workflow**.

## First launch

1. Tap **Log in with phone number** and enter the OTP you receive.
2. Tap **Finish setup** and accept each prompt: contacts and phone access, notifications, "call screening app", display over other apps, and ignore battery optimisation.
3. The card at the top of the home screen shows ✓ for every step that is done.

## Build locally

Requires JDK 17 and the Android SDK (or just open the folder in Android Studio).

```
./gradlew assembleDebug        # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # unit tests
```

## Important notes

- **Unofficial API.** The app talks to Truecaller's private endpoints and logs in by presenting itself as the Truecaller Android app. Truecaller does not offer this as a public API, it may break without warning, and using it can violate Truecaller's terms of service (your Truecaller account could be restricted). Use at your own risk and do not distribute builds publicly.
- The login token is stored only on the device and is excluded from Android backups.
- No ads and no analytics are included.
