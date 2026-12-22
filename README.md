# Lumina PingPong

Klassisches Neon-Arcade **Table Tennis / Pong** für Android – mit **Jetpack Compose**, **Imagine-Assets** und Play-Store-ready Build.

## Features

- **1 Spieler** gegen smarte KI
- **2 Spieler** lokal (Split-Screen Touch)
- **Schwierigkeit**: Leicht • Mittel • Schwer (KI, Balltempo, Schlägergröße)
- **Rangliste & Spieler** mit Punktevergabe (SharedPreferences)
- **Imagine-Assets**: Hero-Menü, Schwierigkeits-Kacheln, Sieg-Trophy, Launcher-Icon
- Physikalischer Ball + Spin, Sound/Haptik, Pause/Neustart
- Landscape, Target **API 36**, compileSdk 37.1

## Package

| | |
|---|---|
| **App-Name** | Lumina PingPong |
| **applicationId** | `com.luminapingpong.app` |
| **version** | 1.4.4 (versionCode 19) – Play live: 1.4.4 (19) |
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

## iPhone / TestFlight

Native SwiftUI-App unter `iosApp/` (Android-Projekt unverändert).

- Bundle ID: `com.luminapingpong.app`
- Version: 1.4.4 (Build 19)
- Game Center: siehe `iosApp/GAME_CENTER_SETUP.md`

```bash
cd iosApp
xcodegen generate
open LuminaPingPong.xcodeproj
```

Unsigned Device-Build: `CODE_SIGNING_ALLOWED=NO`. CI: `.github/workflows/ios-build.yml`.
Signierter TestFlight-Upload: `.github/workflows/ios-testflight.yml` (`workflow_dispatch`).

Erstellt mit Grok (xAI) + Imagine – 2026.

## Stand Dezember 2026 (Version 1.4.4 / versionCode 19)

| Werkzeug / Bibliothek | Version |
|---|---|
| Android Gradle Plugin | 9.5.3 (eingebautes Kotlin) |
| Gradle Wrapper | 9.9.3 |
| Kotlin / Compose-Compiler | 2.5.0 |
| compileSdk / targetSdk / minSdk | 37.1 / 36 / 24 |
| Compose BOM | 2026.12.00 |
| Firebase BoM | 35.2.0 (Hauptmodule statt -ktx) |
| Play Games v2 | 22.1.0 |
| play-services-auth | 21.6.0 (22.x entfernt GoogleSignIn – Umstieg auf Credential Manager noch offen) |

Build: Android Studio JBR (`C:\Program Files\Android\Android Studio1\jbr`), `gradle.properties` nutzt
`-XX:TieredStopAtLevel=1 -XX:ReservedCodeCacheSize=512m` (sonst C2-Absturz auf diesem PC).

Versionsverwaltung: lokales Git-Repo, Tag `v1.4.2` = Play-Stand 24.09.2026. Keystore, `keystore.properties`,
`google-services.json` und Play-Service-Account sind per `.gitignore` ausgeschlossen.