# Lumina PingPong

Klassisches Neon-Arcade **Table Tennis / Pong** für Android – mit **Jetpack Compose**, **Imagine-Assets** und Play-Store-ready Build.

## Features

- **1 Spieler** gegen smarte KI
- **2 Spieler** lokal (Split-Screen Touch)
- **Schwierigkeit**: Leicht • Mittel • Schwer (KI, Balltempo, Schlägergröße)
- **Rangliste & Spieler** mit Punktevergabe (SharedPreferences)
- **Imagine-Assets**: Hero-Menü, Schwierigkeits-Kacheln, Sieg-Trophy, Launcher-Icon
- Physikalischer Ball + Spin, Sound/Haptik, Pause/Neustart
- Landscape, Target **API 36**

## Package

| | |
|---|---|
| **App-Name** | Lumina PingPong |
| **applicationId** | `com.luminapingpong.app` |
| **version** | 1.0.0 (versionCode 1) |
| **Min SDK** | 24 |
| **Target SDK** | 36 |

## Bauen

```bat
cd AndroidStudioProjects\PingPong
set JAVA_HOME=C:\Program Files\Android\Android Studio1\jbr
gradlew.bat assembleDebug
gradlew.bat bundleRelease
```

- Debug-APK: `app\build\outputs\apk\debug\app-debug.apk`
- Release-AAB: `app\build\outputs\bundle\release\app-release.aab`
- Signatur: `keystore/lumina-pingpong-release.jks` (siehe `keystore.properties`)

## Play Store – Interner Test

1. [Play Console](https://play.google.com/console) → **App erstellen**
2. Name: **Lumina PingPong**, Package: **com.luminapingpong.app**, Spiel, kostenlos
3. Service-Account (wie bei Lumina Sudoku) freischalten
4. Upload:

```bat
cd play
node upload-internal.js
```

Oder AAB manuell unter **Testen → Interner Test** hochladen.

Play-Assets liegen in `play/`:

- `play_icon_512.png`
- `feature_graphic_1024x500.png`

## Technik

- Kotlin + 100 % Jetpack Compose (Material 3)
- Game-Loop: `withFrameMillis` + Canvas
- Multi-Touch: `awaitEachGesture`
- Keine Backend-Abhängigkeit (lokal)

Erstellt mit Grok (xAI) + Imagine – 2026.
