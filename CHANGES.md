# What changed in this version (1.4)

## Bugs fixed
- Calls are now always answered to the system exactly once (before, allowed calls were never answered, and outgoing/private-number calls could crash with a null number).
- Blocking waits at most 4.5 s for the lookup, then lets the call ring instead of hanging.
- International numbers (`+254…`) were sent to the lookup server with the `+` stripped; the query is now encoded properly.
- Non-English caller names were corrupted when decoding the server response.
- Contact check now uses Android's phone index instead of scanning the whole address book on every call (faster, fewer missed matches).
- A second call no longer leaves the first popup stuck on screen; swipe-to-dismiss no longer misfires on a tap.
- The Search screen no longer spins forever on invalid input and no longer hides its input box after an error.
- Country was not saved when Truecaller reported "already logged in", so lookups used the wrong region.
- A rejected login token now logs you out properly.
- Blocked-call notifications no longer overwrite each other.
- Notification permission (Android 13+) is now requested.
- The app no longer closes itself when a permission is denied.

## Security / privacy
- Removed unused permissions: read call log, write contacts, make phone calls.
- Disabled cleartext HTTP and Android backup of the login token.
- Stopped logging the phone number and device ID during login.
- Removed an unused key committed in `strings.xml`.

## UI
- New home screen with a live setup checklist and clear buttons.
- Redesigned caller popup (rounded card, spam badge, top of screen).
- Rounder search screen, strings moved to resources.

## Build
- One workflow (`main.yml`) with Gradle caching, unit tests and an APK upload that fails loudly if no APK is produced; the broken `build.yml.` is gone.
- Removed duplicate libphonenumber dependency, OkHttp 4.12.0, resource shrinking for release builds.
- Added unit tests.
