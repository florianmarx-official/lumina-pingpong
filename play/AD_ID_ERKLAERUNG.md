# Werbe-ID-Erklärung (Pflicht · 1 Minute)

Google blockiert den Rollout von geschlossenen/internen Releases, bis das gesetzt ist.

## In der Play Console

1. App **Lumina PingPong** öffnen  
2. **Richtlinien** → **App-Inhalt** (oder Link aus der Fehlermeldung)  
3. **Werbe-ID** / **Advertising ID** → Starten / Verwalten  
4. *Verwendet deine App eine Werbe-ID?* → **Nein**  
5. Speichern / Einreichen  

**Warum Nein?** Keine Werbung, kein AdMob, kein Werbe-Tracking.

## Im App-Code

- `AD_ID`-Permission per Manifest entfernt (`tools:node="remove"`)
- Analytics-Ad-ID-Collection deaktiviert

## Danach

```bat
cd C:\Users\flori\AndroidStudioProjects\PingPong\play
node promote-closed.js
```
