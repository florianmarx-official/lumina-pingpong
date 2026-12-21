# Lumina PingPong für iPhone

Native SwiftUI-Portierung des Android-Spiels. Physik, sechs Stufen, 1P/2P, Pause, lokale Rangliste und Highscores entsprechen der Android-Version 1.4.4 (19).

Game Center (Erfolge + Bestenlisten) ist optional und fällt ohne Konfiguration auf lokale Speicherung zurück. Setup: [GAME_CENTER_SETUP.md](GAME_CENTER_SETUP.md).

```bash
xcodegen generate
xcodebuild -project LuminaPingPong.xcodeproj -scheme LuminaPingPong -destination 'platform=iOS Simulator,name=iPhone 18 Pro' test
```
