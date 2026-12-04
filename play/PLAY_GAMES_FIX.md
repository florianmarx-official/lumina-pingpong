# Play Games – richtige Verknüpfung (Fix)

## Problem
- Package + SHA-1 existieren **nur** in Cloud-Projekt **Lumina Sudoku** (`lumina-sudoku-80585` / `938352188782`).
- Anzeigename in Cloud jetzt: **`AAA Lumina Sudoku Firebase`** (steht oben in Listen).
- PGS wurde fälschlich mit leerem Projekt **Lumina PingPong** (`app-f2219`) verknüpft.
- Neuer Android-OAuth-Client in `app-f2219` → Fehler *„bereits verwendet“*.

## Status (erledigt)
- PGS über **Vorhandenes Projekt → Lumina Sudoku** verknüpft
- Android-Anmeldedaten: `com.luminapingpong.app` + Play-Signing-SHA-1
- **Anwendungs-ID / game_services_project_id:** `938352188782`
- Google Play Game Services API auf **`lumina-sudoku-80585` aktiviert**
- Android-OAuth-Clients (Firebase):

| Zweck | SHA-1 (kurz) | OAuth Client-ID (Anfang) |
|--------|----------------|---------------------------|
| **Play App Signing** | `a70b27a7…` | `938352188782-an2ckrqun6bquq6kimo5sdqjgnch65qg` |
| Upload-Key | `0d387ec6…` | `938352188782-qrmb2ru8i33g60r40pulig8tct1r7283` |
| Debug | `189e8976…` | `938352188782-c64i4iogprvcoveg165u3emd493pu829` |
| Web (Firebase Login) | — | `938352188782-me7au26qtu1joi69q28c29g8ieb10khh` |

Package überall: **`com.luminapingpong.app`**

---

## Was du einmal in der Play Console machen musst

Google erlaubt **keine** API, die PGS-Anmeldedaten ohne UI umhängt. Bitte **5 Minuten** so:

### A) Cloud-Projekt der Play-Games-Dienste korrigieren

1. [Play Console öffnen](https://play.google.com/console/) → App **Lumina: Ping Pong Game**
2. **Wachstum → Play Games-Dienste → Einrichtung und Verwaltung → Konfiguration**
3. Prüfen, welches **Google-Cloud-Projekt** verknüpft ist.

**Falls `app-f2219` / „Lumina PingPong“:**

**Empfohlen – sauber neu:**
1. In Konfiguration ggf. **Play Games Services-Projekt löschen / entkoppeln**  
   (nur PGS, **nicht** die Store-App löschen!)
2. Neu starten: **Play Games-Dienste einrichten**
3. Wählen: **„Ja, mein Spiel nutzt bereits Google-APIs“**
4. Projekt: **Lumina Sudoku** (`lumina-sudoku-80585`) → **Verwenden**
5. OAuth-Zustimmung ist schon erledigt (Schritt)

### B) Anmeldedaten (Credentials) – **nicht neu in Cloud erstellen**

1. Konfiguration → Abschnitt **Anmeldedaten** → **Anmeldedaten hinzufügen**
2. Typ: **Android**
3. OAuth-Client-Dropdown: Client mit SHA-1 **`a70b27a7…`** / ID `…an2ckrqun6bquq6kimo5sdqjgnch65qg…` wählen  
   (= Play App Signing)
4. **Speichern**
5. Nochmal **Anmeldedaten hinzufügen** → Android → Client Upload-Key `…qrmb2ru8i33g60r40pulig8tct1r7283…`  
6. Optional dritter: Debug `…c64i4iogprvcoveg165u3emd493pu829…`

Wenn die Dropdown **leer** ist → Schritt A: Cloud-Projekt ist noch `app-f2219`.

### C) Project ID in die App

Auf der Konfigurationsseite unter dem Spielnamen steht **Project ID** (nur Ziffern).

In `app/src/main/res/values/games-ids.xml`:

```xml
<string name="game_services_project_id" translatable="false">HIER_PROJECT_ID</string>
```

Dann neu bauen (oder mir die Project ID schicken).

### D) Erfolge / Bestenlisten / Veröffentlichen

Siehe `PLAY_GAMES_SETUP.md` – Icons unter `play-games/achievements/`.

---

## Nicht tun
- ❌ Android-OAuth in Projekt **Lumina PingPong (`app-f2219`)** anlegen  
- ❌ Package/SHA-1 aus Firebase-Projekt löschen  
- ❌ Neues Cloud-Projekt für PGS anlegen

## Kurz
| Projekt | Rolle |
|---------|--------|
| **Lumina Sudoku** (`lumina-sudoku-80585`) | Firebase + OAuth + **PGS verknüpfen** |
| **Lumina PingPong** (`app-f2219`) | **nicht** für PGS/OAuth nutzen |
