# Stackfall for Android

A falling-block puzzle game for Android with the feel of the late-80s/early-90s handheld
classics: a green four-shade LCD, one next piece, and no modern helpers. Players sign in with
Google or email, and every finished game is saved to their account so their records follow them
across devices.

Accounts and records work the same way as in
[MinesWeeper-Android](https://github.com/mikeescom/MinesWeeper-Android).

## Features

- **Classic rules**
  - 10 x 18 well and one next-piece preview. No hold, hard drop or ghost piece.
  - Pieces turn around a fixed point with no wall kicks. A piece locks as soon as it can't
    fall any further.
  - Holding left or right moves once, waits 23 frames, then repeats every 9 frames (at 59.73
    frames per second). Down is a soft drop that scores a point per row. You have to press it
    again for each new piece.
  - Clearing 1, 2, 3 or 4 lines scores 40, 100, 300 or 1200 points × (level + 1).
  - Gravity speeds up from 53 frames per row at level 0 to 3 frames per row at level 20.
- **Modes**
  - **Marathon:** start at level 0-9. The level goes up every 10 lines, and the game runs until
    the stack reaches the top.
  - **25 Lines:** clear 25 lines at a fixed level, starting over 0-5 heights of random garbage.
- **Controls:** an on-screen cross pad (left, right, down, and up to rotate) and two rotate
  buttons. Directions act while held, so moves auto-repeat. Keyboards and game controllers
  also work: arrows or WASD, X / A button to rotate clockwise, Z / B button to rotate
  counter-clockwise, Enter / Start / P to pause.
- **Sound:** chiptune-style effects made of square waves generated in code. Sound can be
  switched off in the menu or during a game.
- **Accounts:** Sign in with Google (Credential Manager) or with email and password, including
  account creation and password reset. You can also play as a guest; then only your best score
  on this device is kept. Players can delete their account and all their records from the
  Account screen, as Google Play requires.
- **Records:** every finished game is saved to Firebase Realtime Database. Offline persistence
  is on, so records save while offline and sync later. The Records screen shows the top 20 per
  mode, and the best score shows as TOP during play.

## Tech stack

| Area | Library |
| --- | --- |
| Language | Kotlin 2.4, Java 17 bytecode |
| Build | Android Gradle Plugin 9.5 (built-in Kotlin), Gradle 9.6 |
| UI | Jetpack Compose, Material 3 (dialogs and text fields only) |
| Backend | Firebase Auth, Realtime Database |
| Sign-in | Credential Manager with Sign in with Google |

Min SDK 26 (Android 8.0), target SDK 37.

## Project structure

```
app/src/main/java/com/msmikeescom/stackfall/
├── game/          Game, Board, pieces and record ranking: all the rules, no Android code
├── data/          AuthRepository, RecordsRepository (Realtime Database), SettingsStore
├── auth/          Sign in with Google through Credential Manager
├── audio/         Square-wave sound effects
├── viewmodel/     GameViewModel (game loop state, sound, saving records) and AccountViewModel
└── ui/            Compose screens: game (LCD renderer and pad), menu, records, account, sign-in
```

`Game` holds every rule and advances one frame per `step()`. It has no Android dependencies,
so it's unit tested directly. The game screen calls it at a fixed 59.73 frames per second from
the display's frame clock. It draws the LCD on a single Canvas, with a 5x7 pixel font made for
the game.

## Getting started

1. Open the project in Android Studio. Gradle runs on JDK 25 and downloads it if needed.
2. Add Firebase (below). Without `app/google-services.json` the app still builds and runs, but
   only in guest mode.
3. Run the `app` configuration.

### Firebase setup

1. In the [Firebase console](https://console.firebase.google.com/), create a project, or use an
   existing one, and add an Android app with package name `com.msmikeescom.stackfall`.
2. Add your debug and release SHA-1 fingerprints to that app. Without them, Google sign-in
   fails. `./gradlew signingReport` prints them.
3. **Authentication:** enable the **Google** and **Email/Password** sign-in providers.
4. **Realtime Database:** create a database.
5. Download `google-services.json` into `app/`. Download it again after enabling Google
   sign-in, because the file has to include the web client id.
6. Deploy the database rules:

   ```sh
   firebase deploy --only database
   ```

Records are stored at `stackfallRecords/<uid>/<record id>`. The rules in `database.rules.json`
let a signed-in player read and write only their own records, and they validate every field.
If you share a Firebase project with another app (for example MinesWeeper), merge these rules
with that app's rules before you deploy: deploying replaces all the database's rules.

## Building and testing

```sh
./gradlew test             # unit tests
./gradlew assembleDebug    # debug APK
./gradlew assembleRelease  # release APK, optimized with R8
./gradlew build            # everything CI runs: build, unit tests and lint
```

The unit tests cover the game rules (`GameTest`), record ranking (`RecordRankingTest`) and
record conversion (`RemoteRecordTest`).

`app/src/main/keepRules/rules.keep` keeps what R8 would otherwise strip: the Firebase record
model and Credential Manager's Google provider, which are both reached by reflection. Try a
release build on a device before you publish.

## Continuous integration

GitHub Actions (`.github/workflows/android.yml`) runs `./gradlew build` on JDK 25 for every
push to `main` and every pull request into it.
