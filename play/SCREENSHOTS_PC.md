# Screenshots – Lumina PingPong

## Imagine-basiert (neu)

| Gerät | Ordner | Format | Anzahl |
|--------|--------|--------|--------|
| **Smartphone** | `screenshots/phone-jpg/` | 1920×1080 | 5 |
| **Tablet** | `screenshots/tablet-jpg/` | 2048×1536 | 5 |
| **PC** | `screenshots/pc-jpg/` | 2560×1440 | 5 |
| **Chromebook** | `screenshots/chromebook-jpg/` | 2560×1440 | 5 |
| **Android XR** | `screenshots/xr-jpg/` | 2560×1440 (16:9) | 5 |

### Szenen

1. `01-menu` – Neon Arcade / Menü  
2. `02-play` – Gameplay  
3. `03-twoplayer` – 2 Spieler lokal  
4. `04-difficulty` – 6 Schwierigkeitsstufen  
5. `05-win` – Highscores / Sieg  

## API-Upload

Phone + Tablet (7″ + 10″) + Icon + Feature Graphic:

```bat
cd play
node setup-play-content.js
```

## PC / Chromebook (manuell)

Die Play API unterstützt **kein** PC/Chromebook-Upload.

1. Play Console → Lumina PingPong → **Store-Eintrag**  
2. **Grafiken** → **Chromebook** / **PC** / großer Bildschirm  
3. PC: 5 Dateien aus `screenshots/pc-jpg/`  
4. Chromebook: 5 Dateien aus `screenshots/chromebook-jpg/`  

## Android XR (manuell)

Die Play API unterstützt **kein** Android-XR-Upload. Console: **Android XR-Assets → Assets hinzufügen**.

**Specs (Play Console):**
- 4–8 Screenshots (wir liefern **5**)
- PNG oder JPEG
- Seitenverhältnis **16:9** oder **9:16**
- Jede Seite **720–7680 px**
- Max. **15 MB** pro Datei

**Ordner:** `screenshots/xr-jpg/` (alle 2560×1440, JPEG, ~260–320 KB)

| Datei | Szene |
|--------|--------|
| `xr_01_holographic-court.jpg` | Immersiver holografischer Court |
| `xr_02_fpv-trail.jpg` | FPV / Ball-Trail Gameplay |
| `xr_03_twoplayer-ar.jpg` | 2-Spieler AR-Match |
| `xr_04_difficulty-orbs.jpg` | 6 Schwierigkeitsstufen (Orbs) |
| `xr_05_victory.jpg` | Sieg / Highscore XR |

### Upload-Schritte

1. Play Console → **Lumina: Ping Pong Game** → **Store-Präsenz** → **Haupteintrag** (oder Formfaktor **Android XR**)  
2. Abschnitt **Android XR-Assets**  
3. **Assets hinzufügen**  
4. Alle 5 Dateien aus  
   `C:\Users\flori\AndroidStudioProjects\PingPong\play\screenshots\xr-jpg\`  
   markieren und hochladen  
5. Reihenfolge ggf. anpassen (01 → 05), speichern  


## Logo & Vorstellungsgrafik (PC)

Ordner: `screenshots/pc-assets/`

| Datei | Verwendung | Größe |
|--------|------------|--------|
| `pc_logo_512.png` | Logo / Icon | 512×512 |
| `pc_logo_1024.png` | Logo hochauflösend | 1024×1024 |
| `pc_feature_1024x500.jpg` | Vorstellungsgrafik (Play-Standard) | 1024×500 |
| `pc_feature_1920x1080.jpg` | PC-Hero / große Banner-Grafik | 1920×1080 |

**Auch im Play-Root (für Store-Haupteintrag):**
- `play/play_icon_512.png` — App-Icon  
- `play/feature_graphic_1024x500.jpg` — Vorstellungsgrafik  

### Manuell in der Console

1. **Store-Eintrag → Grafiken**  
   - Icon: `play_icon_512.png` (API kann das auch)  
   - Vorstellungsgrafik: `feature_graphic_1024x500.jpg`  
2. **Chromebook / PC** (falls eigene Felder):  
   - Logo: `pc-assets/pc_logo_512.png` oder `pc_logo_1024.png`  
   - Banner/Hero: `pc-assets/pc_feature_1920x1080.jpg`  
   - Screenshots: `screenshots/pc-jpg/` (5 Stück)
