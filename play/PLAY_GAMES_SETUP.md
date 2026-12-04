# Play Games Services – Setup (Lumina PingPong)

App-Code (v1.3.0) ist vorbereitet. In der **Play Console** musst du die Dienste anlegen und die IDs in  
`app/src/main/res/values/games-ids.xml` eintragen.

**Package:** `com.luminapingpong.app`  
**Play App Signing SHA-1:** (bereits für Google Login hinterlegt – dieselben Zertifikate nutzen)

---

## 1. Konfiguration (Einrichtung und Verwaltung → Konfiguration)

1. Play Console → **Lumina: Ping Pong Game**
2. **Wachstum** → **Play Games-Dienste** → **Einrichtung und Verwaltung** → **Konfiguration**
3. Falls noch kein Projekt: **Play Games Services-Projekt erstellen** / mit dieser App verknüpfen
4. **Anmeldedaten / Credentials hinzufügen**
   - Typ: **Android**
   - Package: `com.luminapingpong.app`
   - SHA-1: **Play App Signing** (Console → Einrichtung → App-Signatur) **und** optional Upload-Key
5. OAuth-Zustimmung / Cloud-Projekt: Firebase-Projekt `lumina-sudoku-80585` ist ok (bereits Google Sign-In)
6. **Project ID** notieren (nur Ziffern, steht unter dem Spielnamen)  
   → in `games-ids.xml`: `game_services_project_id`

---

## 2. Erfolge anlegen (Erfolge)

**Erfolge** → **Erfolg erstellen** — Icons liegen unter  
`play/play-games/achievements/` (512×512 PNG).

| # | Name (DE) | Beschreibung | Typ | Schritte | Icon |
|---|-----------|--------------|-----|----------|------|
| 1 | Erster Sieg | Gewinne dein erstes Spiel gegen die KI | Standard | — | `ach_first_win.png` |
| 2 | Einfach gemeistert | Siege auf Einfach | Standard | — | `ach_easy.png` |
| 3 | Mittel gemeistert | Siege auf Mittel | Standard | — | `ach_medium.png` |
| 4 | Schwer gemeistert | Siege auf Schwer | Standard | — | `ach_hard.png` |
| 5 | Sehr schwer gemeistert | Siege auf Sehr schwer | Standard | — | `ach_very_hard.png` |
| 6 | Extrem gemeistert | Siege auf Extrem | Standard | — | `ach_extreme.png` |
| 7 | Unmöglich! | Siege auf Unmöglich | Standard | — | `ach_impossible.png` |
| 8 | Doppelspieler | Gewinne ein lokales 2-Spieler-Match | Standard | — | `ach_two_player.png` |
| 9 | 10 Siege | Gewinne 10 KI-Matches | Inkrementell | **10** | `ach_wins_10.png` |
| 10 | 50 Siege | Gewinne 50 KI-Matches | Inkrementell | **50** | `ach_wins_50.png` |

 pro Erfolg die **ID** kopieren → passendes Feld in `games-ids.xml`  
(`achievement_first_win`, `achievement_win_easy`, … `achievement_wins_50`).

Punkte-Vorschlag: 5–50 XP je nach Schwierigkeit (Unmöglich am höchsten).

---

## 3. Bestenlisten (Bestenlisten)

**Bestenlisten** → **Bestenliste erstellen**

| Name | Format | Ordnung | ID-Feld in games-ids.xml |
|------|--------|---------|---------------------------|
| Gesamtpunkte | Numerisch | Höher besser | `leaderboard_overall` |
| Einfach | Numerisch | Höher besser | `leaderboard_easy` |
| Mittel | Numerisch | Höher besser | `leaderboard_medium` |
| Schwer | Numerisch | Höher besser | `leaderboard_hard` |
| Sehr schwer | Numerisch | Höher besser | `leaderboard_very_hard` |
| Extrem | Numerisch | Höher besser | `leaderboard_extreme` |
| Unmöglich | Numerisch | Höher besser | `leaderboard_impossible` |

Score = **kumulierte Punkte** pro Schwierigkeit (wie Online-Highscores in Firestore).

---

## 4. Tester

**Tester** → deine Google-Konten (Gmail) hinzufügen, mit denen du testest.  
Ohne Tester-Eintrag schlagen Sign-In / Erfolge im Draft fehl.

---

## 5. Veröffentlichung (Play Games, nicht der Store!)

**Veröffentlichung** → **Veröffentlichen**  
Das veröffentlicht nur Erfolge/Bestenlisten für Play Games — **nicht** die App im Store.

---

## 6. IDs in die App

Datei: `app/src/main/res/values/games-ids.xml`

```xml
<string name="game_services_project_id" translatable="false">DEINE_PROJECT_ID</string>
<string name="achievement_first_win" translatable="false">CgkI…</string>
<!-- … alle REPLACE_ME ersetzen … -->
```

Dann neu bauen / hochladen (aktuell **1.3.0** / versionCode **12**).

---

## 7. Was die App danach macht

| Feature | Verhalten |
|---------|-----------|
| Start | Stilles PGS-Sign-In, optional interaktiv |
| Menü | Buttons **Erfolge** / **Bestenlisten** (native Play UI) |
| 1P-Sieg | Firestore-Highscore + PGS Score + Achievements |
| 2P-Sieg | Achievement „Doppelspieler“ |
| Firebase Google Login | bleibt parallel (Highscore-Name) |

---

## 8. Optional / später

- **Events** – z. B. Balltreffer (nicht nötig für Start)
- **Spielstatistik** – Player Stats API (SDK schon da, kein Extra-Code nötig)
- **Spielstatistiken** (Dashboard) – nach Live-Traffic in der Console

---

## Checkliste

- [ ] Konfiguration + Android Credential (Package + SHA-1)
- [ ] Project ID in `games-ids.xml`
- [ ] 10 Erfolge angelegt + IDs
- [ ] 7 Bestenlisten angelegt + IDs
- [ ] Tester-Accounts
- [ ] Play Games **Veröffentlichen**
- [ ] App 1.3.0+ installieren (Internal/Production)
- [ ] Gerät: Erfolge + Bestenlisten im Menü öffnen
