# Game Center – Setup (Lumina PingPong iOS)

Die iOS-App speichert Erfolge und Highscores **sofort lokal**. Game Center ist optional: ohne Anmeldung, ohne App-Store-Connect-Einträge und ohne Netz bleibt das Spiel spielbar, ohne Fehlerdialoge.

**Bundle ID:** `com.luminapingpong.app`  
**Version / Build:** `1.4.4` / `19`  
**Capability:** Game Center (`com.apple.developer.game-center`)

Sobald dein Apple-Developer-Account freigeschaltet ist, lege in App Store Connect dieselben IDs an. Die App meldet Fortschritt über `GKAchievement` (`showsCompletionBanner = true`) und Scores über `GKLeaderboard.submitScore`.

---

## 1. App Store Connect

1. App mit Bundle ID `com.luminapingpong.app` anlegen (falls noch nicht vorhanden).
2. **Game Center** aktivieren.
3. Unter **Features → Game Center** die Erfolge und Bestenlisten unten **exakt** mit diesen IDs anlegen.
4. Game Center für die Version aktivieren und die Einträge veröffentlichen.

Die IDs müssen zeichengenau stimmen. Anzeigenamen sind Deutsch.

---

## 2. Erfolge (10)

| Achievement ID | Titel (DE) | Beschreibung (DE) | Punkte | Typ |
|---|---|---|---|---|
| `lumina.pingpong.first_win` | Erster Sieg | Gewinne dein erstes Spiel gegen die KI | 5 | Standard |
| `lumina.pingpong.win_easy` | Einfach gemeistert | Siege auf Einfach | 5 | Standard |
| `lumina.pingpong.win_medium` | Mittel gemeistert | Siege auf Mittel | 10 | Standard |
| `lumina.pingpong.win_hard` | Schwer gemeistert | Siege auf Schwer | 15 | Standard |
| `lumina.pingpong.win_very_hard` | Sehr schwer gemeistert | Siege auf Sehr schwer | 20 | Standard |
| `lumina.pingpong.win_extreme` | Extrem gemeistert | Siege auf Extrem | 25 | Standard |
| `lumina.pingpong.win_impossible` | Unmöglich! | Siege auf Unmöglich | 50 | Standard |
| `lumina.pingpong.two_player` | Doppelspieler | Gewinne ein lokales 2-Spieler-Match | 10 | Standard |
| `lumina.pingpong.wins_10` | 10 Siege | Gewinne 10 KI-Matches | 20 | Inkrementell, 10 Schritte (0–100 %) |
| `lumina.pingpong.wins_50` | 50 Siege | Gewinne 50 KI-Matches | 50 | Inkrementell, 50 Schritte (0–100 %) |

Icons: `play/play-games/achievements/` (512×512 PNG), gleiche Motive wie Google Play Games.

Punkte-Summe: **210**.

Auslöser in der App (wie Android Play Games):

- 1P-Sieg gegen die KI: `first_win`, Stufen-Erfolg, `wins_10` +1, `wins_50` +1
- 2P-Match beendet (ein Gewinner steht fest): `two_player`

---

## 3. Bestenlisten (7)

Alle: **Integer**, **Höher ist besser**, Score = kumulierte Punkte der Stufe (wie die lokalen Highscores).

| Leaderboard ID | Name (DE) |
|---|---|
| `lumina.pingpong.overall` | PingPong – Gesamtpunkte |
| `lumina.pingpong.easy` | PingPong – Einfach |
| `lumina.pingpong.medium` | PingPong – Mittel |
| `lumina.pingpong.hard` | PingPong – Schwer |
| `lumina.pingpong.very_hard` | PingPong – Sehr schwer |
| `lumina.pingpong.extreme` | PingPong – Extrem |
| `lumina.pingpong.impossible` | PingPong – Unmöglich |

Nach einem 1P-Sieg sendet die App den Stufen-Score an die Stufen-Liste **und** an `lumina.pingpong.overall` (gleiches Verhalten wie die Android-Play-Games-Anbindung).

---

## 4. Signing / TestFlight

1. App ID `com.luminapingpong.app` mit Capability **Game Center**.
2. Provisioning Profile inkl. Game Center.
3. In Xcode: Signing Team setzen, Archive, TestFlight.
4. Oder GitHub Actions: Workflow **iOS TestFlight** (`.github/workflows/ios-testflight.yml`) manuell starten. `ITSAppUsesNonExemptEncryption` ist `false`.

Ohne Game-Center-Einträge startet die App trotzdem; lokale Erfolge unter **Menü → Erfolge** bleiben sichtbar.

---

## 5. Verhalten in der App

| Situation | Verhalten |
|---|---|
| Offline / nicht angemeldet | Lokale Erfolge, Rangliste, Highscores |
| Game Center Login-Sheet | Systemdialog von `GKLocalPlayer.local.authenticateHandler` |
| IDs fehlen in App Store Connect | Report/Submit schlägt still fehl, lokal bleibt alles erhalten |
| Nach Login | Lokale Unlocks werden zu Game Center synchronisiert |
| Menü **Erfolge** | In-App-Liste, immer verfügbar |
| Menü **Bestenlisten** | Game-Center-Dashboard wenn angemeldet, sonst lokale Highscores |
