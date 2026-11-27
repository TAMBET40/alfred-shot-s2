# ALFRED SHOT S2

ALFRED SHOT S2 is an offline Android duel game set in a dark server-room
night shift. Play against an increasingly aggressive rival using a six-round
chamber, health, usable items, and a fully local save system.

![Main menu](screenshots/menu.png)

![Game duel](screenshots/game.png)

## Download and install

1. Copy [`AlfredShotS2.apk`](AlfredShotS2.apk) to an Android phone.
2. Open it from Files or your Downloads app.
3. Allow installation from the local file source if Android asks.
4. Launch **ALFRED SHOT S2**.

The APK supports Android 6.0 (API 23) and newer. It requires no account,
internet connection, network permission, or extra Android permissions.

## Play

- The game opens with the local menu.
- Choose **PLAY** or **NEW GAME** to start a duel.
- Choose **RESUME** to continue an automatically saved duel.
- Tap **AIM AT RIVAL** or **AIM AT YOURSELF** to fire.
- A live round deals damage. A blank:
  - keeps the same turn if you shoot yourself;
  - passes the turn if you shoot the rival.
- Use cigarettes, magnifying glasses, handcuffs, a saw, and beer.
- Cigarettes restore health. The magnifying glass reveals the chamber.
- Handcuffs skip the rival's next turn. The saw doubles one live hit.
- Beer ejects the next chamber round.
- The game reloads automatically after six shots.

## Settings

The startup menu includes:

- Estonian or English language;
- sound on or off;
- haptic feedback on or off;
- Easy, Normal, or Hard rival behavior.

## Developer

Created by **TAMBET SARAPU**.

## Build from source

Requirements:

- Android Studio or Android SDK command-line tools;
- JDK 17 or newer;
- Android API 35 platform.

Build from the repository root:

```bash
cd android
./gradlew lintDebug testDebugUnitTest assembleDebug
```

The signed debug APK is written to:

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

The project can be opened as an existing Android project by selecting the
`android` directory.

## Testing

The project includes unit tests and randomized stress tests for:

- every shooter/target outcome;
- health limits and game over states;
- item behavior;
- chamber reload and remaining rounds;
- corrupted and valid save snapshots;
- high-volume randomized duels;
- screen scaling and touch-coordinate mapping.

Run tests directly:

```bash
cd android
./gradlew lintDebug testDebugUnitTest assembleDebug
```

## Privacy

The game uses only local Android app preferences. It does not transmit
game data, install telemetry, or require network access.
