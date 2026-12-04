# Play Console – restliche Angaben (Klick-Anleitung) · Lumina PingPong

Diese Punkte hat Google **nicht** vollständig per API – hier die **exakten Antworten**.

**Datenschutzerklärung (URL):** https://lumina-sudoku-80585.web.app/pingpong.html  
**Kontakt:** florianmarx75@gmail.com  
**Package:** `com.luminapingpong.app`

---

## 1. Datenschutzerklärung festlegen
- URL: `https://lumina-sudoku-80585.web.app/pingpong.html`
- Speichern

## 2. Anmeldedaten (App-Zugriff)
- **Alle Funktionen der App sind ohne Einschränkungen verfügbar**
- Kein Login, keine Testkonten nötig

## 3. Anzeigen
- **Nein**, die App enthält **keine Anzeigen**

## 4. Einstufung des Inhalts (IARC / Content Rating)
Fragebogen starten – typische Antworten für Arcade/Sport-PingPong:

| Thema | Antwort |
|--------|---------|
| Gewalt | Nein |
| Sexualität | Nein |
| Sprache | Nein |
| Kontrollierte Substanzen | Nein |
| Glücksspiel | Nein |
| User-generated content | **Nein** (nur lokale Spielernamen, kein Chat/Social) |
| Online-Interaktion | Nein (kein Online-Multiplayer) |
| Standort-Sharing | Nein |
| Käufe | Nein |
| Unrestricted internet | Nein |

Ergebnis: in der Regel **PEGI 3 / Everyone**.

## 5. Zielgruppe
- Zielaltersgruppen: **13–15, 16–17, 18+** (ab 13)
- **App richtet sich nicht an Kinder unter 13**
- **Kein** „Made for Kids“ / Families-Programm
- Appeals to children: **Nein**

## 6. Datensicherheit
- Per API: **Keine Daten werden erhoben** (alles nur lokal auf dem Gerät)
- Falls noch Draft: Formular öffnen → prüfen & **einreichen**
  - Erhebt / teilt Daten? → **Nein**
  - Speichern / Senden

## 7. Behörden-Apps
- **Nein**

## 8. Finanzfunktionen
- **Nein** (keine In-App-Käufe, kein Wallet)

## 9. Gesundheit
- **Nein**

## 10. App-Kategorie und Kontaktdaten
- Kategorie: **Spiel → Sport** (oder **Arcade**)
- E-Mail: `florianmarx75@gmail.com`
- Website / Privacy: `https://lumina-sudoku-80585.web.app/pingpong.html`
- Telefon: optional leer

## 11. Store-Eintrag
Sollte per API bereits stehen:
- Titel: **Lumina PingPong**
- Kurz-/Langbeschreibung DE + EN
- Icon 512 + Feature Graphic
- 4 Telefon-Screenshots

Falls etwas fehlt: `node setup-play-content.js` erneut ausführen.

---

## Nach dem Ausfüllen
1. Dashboard „Dein Spiel fertig einrichten“: alle Punkte grün
2. Interner Test-Release prüfen (Version 1.0.0)
3. Tester hinzufügen / Opt-in-Link teilen

---

## Play Games-Dienste (Erfolge / Bestenlisten)

Ausführlich: **`PLAY_GAMES_SETUP.md`**

Kurz:
1. **Wachstum → Play Games-Dienste → Einrichtung und Verwaltung → Konfiguration**
2. Android-Credential: Package `com.luminapingpong.app` + Play-App-Signing-SHA-1
3. **Erfolge** (10) + **Bestenlisten** (7) anlegen — Icons: `play-games/achievements/`
4. IDs in `app/src/main/res/values/games-ids.xml` eintragen
5. **Tester** hinzufügen → **Veröffentlichung** (nur PGS, nicht Store)
6. App ab **1.3.0** installieren
