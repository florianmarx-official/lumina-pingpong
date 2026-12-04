# Store Listing – Lumina PingPong

## Pflicht (Play Console)

| Feld | Wert |
|------|------|
| App-Name | Lumina PingPong |
| Package name | `com.luminapingpong.app` |
| Standard-Sprache | Deutsch |
| App oder Spiel | **Spiel** → Sport / Arcade |
| Kostenlos / Bezahlt | Kostenlos |
| Werbung | Nein |

## Kurzbeschreibung (80 Zeichen)

```
Neon Arcade Table Tennis – 1P gegen KI, 2P lokal, Rangliste!
```

## Vollständige Beschreibung

```
Lumina PingPong bringt klassisches Table-Tennis-Feeling im Neon-Arcade-Look auf dein Android-Gerät.

SPIELMODI
• 1 Spieler gegen eine smarte KI
• 2 Spieler lokal (Split-Screen Touch)

SCHWIERIGKEIT
• Leicht, Mittel, Schwer – KI-Reaktion, Balltempo und Schlägergröße skalieren mit

FEATURES
• Physikalischer Ball mit Spin (Treffpunkt beeinflusst den Winkel)
• Rangliste & benannte Spieler mit Punktevergabe
• Sound & Haptik bei Treffern und Punkten
• Pause, Neustart, Landscape-Steuerung
• Moderne Imagine-Grafiken und App-Icon

Steuerung: Ziehe auf deiner Bildschirmhälfte. Links = Spieler 1, Rechts = Spieler 2 / KI.
Erster mit 11 Punkten und mindestens 2 Punkten Vorsprung gewinnt.

Viel Spaß!
```

## Grafiken (fertig in diesem Ordner)

| Asset | Datei | Größe |
|-------|-------|-------|
| App-Icon | `play_icon_512.png` | 512×512 |
| Feature Graphic | `feature_graphic_1024x500.png` | 1024×500 |

Screenshots: aus dem Emulator/Gerät (Landscape) – Menü, Spiel, Sieg, Rangliste.

## Content Rating / Datenschutz

- Keine Login-Pflicht, keine Werbung, keine Standort- oder Kontaktdaten
- Lokal gespeichert: Spielernamen und Punkte (SharedPreferences)
- Datensicherheit: „Keine Daten erhoben“ oder nur „App-Aktivität optional lokal“ ehrlich angeben

## App erstellen (einmalig)

1. https://play.google.com/console → **App erstellen**
2. Name **Lumina PingPong**, Spiel, kostenlos
3. Package muss beim **ersten AAB-Upload** `com.luminapingpong.app` sein
4. Service-Account freischalten (derselbe wie Lumina Sudoku: Nutzer mit API-Zugriff)
5. Danach: `node upload-internal.js`
