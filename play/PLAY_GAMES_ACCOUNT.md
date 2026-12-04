# Play Games – Sudoku erscheint nicht (Stand jetzt)

## Ist erledigt (automatisch)
- Google Login / OAuth auf **Lumina Sudoku** wiederhergestellt (SHA-1s)
- APIs auf Sudoku: Games, Android Publisher, Play Integrity, …
- Anzeigename Cloud: **Lumina Firebase 938352188782**
- App `games-ids.xml`: Project-ID `249082079951` (aktuelles PGS-Projekt)

## Problem
Play Console zeigt **Lumina Sudoku / 938352188782** in der Projekt-Dropdown **nicht**.
Das steuert nur Google (nicht per API erzwingbar). Häufige Ursache:
**Play Console ist mit einer anderen Google-Adresse eingeloggt** als Firebase (`florianmarx75@gmail.com`).

## Was du prüfen musst (1 Minute)

### 1) Gleiche E-Mail?
Play Console oben rechts → Profil:
- Muss **florianmarx75@gmail.com** sein (oder der Account, der Owner von Sudoku ist).

### 2) Nochmal suchen
Im Cloud-Projekt-Picker:
```
938352188782
```
oder
```
Lumina Firebase
```
oder
```
lumina-sudoku
```

### 3) Falls Play-Konto ≠ florianmarx75
Sag mir die **Play-Console-E-Mail** – ich trage sie als **Owner** am Projekt `lumina-sudoku-80585` ein.
Dann erscheint das Projekt in der Liste.

Oder selbst:
https://console.cloud.google.com/iam-admin/iam?project=lumina-sudoku-80585
→ Zugriff gewähren → Play-E-Mail → Rolle **Eigentümer**

### 4) Danach Setup
1. **Neues Play-Spieldienste-Projekt** → Cloud: **Lumina Firebase 938352188782**
2. Anmeldedaten → Android → OAuth-Client wählen
3. Speichern

## Ohne Play Games
Die App läuft weiter mit Firestore-Highscores + Google Login.
Play Games (Erfolge/Bestenlisten-UI) erst nach Credential-Verknüpfung.
