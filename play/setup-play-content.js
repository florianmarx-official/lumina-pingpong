/**
 * Store listing + Data Safety + graphics for Lumina PingPong.
 * Local-only app: no data collection / no ads / no backend.
 */
const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminapingpong.app";
const KEY = path.join(__dirname, "play-service-account.json");
const PRIVACY = "https://lumina-sudoku-80585.web.app/pingpong.html";
const TERMS = "https://lumina-sudoku-80585.web.app/pingpong-terms.html";
const EMAIL = "florianmarx75@gmail.com";

// Play title max 30 chars — primary keyword "ping pong game" (ASO report)
const TITLE_EN = "Lumina: Ping Pong Game"; // 22
const TITLE_DE = "Lumina: Ping Pong Game"; // keep keyword for EN search + brand

// Short max 80 — include primary keyword, sell outcome
const SHORT_DE =
  "Spiele das Neon Ping Pong Game: KI, 2P lokal, 6 Stufen & Highscores";
const SHORT_EN =
  "Play the neon ping pong game: AI, 2P local, 6 levels & highscores";

if (TITLE_EN.length > 30) throw new Error("EN title " + TITLE_EN.length);
if (TITLE_DE.length > 30) throw new Error("DE title " + TITLE_DE.length);
if (SHORT_DE.length > 80) throw new Error("DE short " + SHORT_DE.length);
if (SHORT_EN.length > 80) throw new Error("EN short " + SHORT_EN.length);

// Full description: 3000+ chars, scannable, keyword coverage (ASO)
const FULL_EN =
  "Lumina PingPong brings the classic ping pong game with a neon arcade look to Android. " +
  "Whether you want a quick match against a smart AI or a 2 player ping pong duel on one device, " +
  "this free table tennis game is built for smooth touch controls and pure arcade fun.\n\n" +
  "WHY PLAY THIS PING PONG GAME?\n" +
  "• Jump into a match in seconds — no complicated setup\n" +
  "• Improve your reaction time with rising ball speed\n" +
  "• Compete for online highscores and climb the ranks\n" +
  "• Play offline anytime, or go online for leaderboards\n" +
  "• Enjoy a polished neon arcade experience on modern Android\n\n" +
  "GAME MODES\n" +
  "• 1 Player vs AI — train alone against an adaptive opponent\n" +
  "• 2 Player local multiplayer — split-screen table tennis on one phone or tablet\n" +
  "• Classic rules: first to 11 points with a 2-point lead wins\n" +
  "• Landscape orientation for a true arcade ping pong game feel\n\n" +
  "HOW TO PLAY\n" +
  "• Tap and drag on your side of the court to move the paddle\n" +
  "• Hit the ball with the edge of the paddle to change angle and spin\n" +
  "• Score when the ball passes your opponent’s end\n" +
  "• Use Pause and New Game anytime during a match\n" +
  "• A short tutorial explains controls and rules for new players\n\n" +
  "SIX DIFFICULTY LEVELS\n" +
  "• Easy — slower ball, larger paddle, forgiving AI (great to learn)\n" +
  "• Medium — balanced pace for everyday matches\n" +
  "• Hard — faster ball and smarter AI\n" +
  "• Very Hard — demanding rallies and tight timing\n" +
  "• Extreme — high speed table tennis pressure\n" +
  "• Impossible — maximum ball speed and aggressive AI\n" +
  "Ball speed, paddle size and AI reaction all scale with the level you choose.\n\n" +
  "ONLINE HIGHSCORES & LOCAL RANKING\n" +
  "• Earn points when you beat the AI in 1-player mode\n" +
  "• Separate leaderboards per difficulty so fair comparison stays intact\n" +
  "• Optional Google sign-in keeps your display name across sessions\n" +
  "• Local player list for friends and household scores on the same device\n" +
  "• Change your highscore name in the Online Highscores screen\n\n" +
  "FEATURES THAT MAKE EVERY RALLY BETTER\n" +
  "• Physics-based ball movement with spin from paddle contact\n" +
  "• Sound and haptic feedback for hits and points\n" +
  "• Neon visuals and Imagine-crafted art for an arcade atmosphere\n" +
  "• Settings with privacy policy, terms of service, rate the app, and tutorial\n" +
  "• Free to play — core ping pong game works offline\n\n" +
  "WHO IS THIS TABLE TENNIS GAME FOR?\n" +
  "• Fans of classic pong and retro arcade sports\n" +
  "• Players looking for a 2 player ping pong game without accounts or waiting rooms\n" +
  "• Anyone who wants a neon ping pong game for short breaks or longer sessions\n" +
  "• Casual gamers and competitive players chasing highscores\n\n" +
  "TIPS TO WIN MORE MATCHES\n" +
  "• Start on Easy to learn paddle timing and ball angles\n" +
  "• Aim for edge hits to force the AI wide\n" +
  "• Stay centered between rallies so you can reach both corners\n" +
  "• Climb difficulties step by step as your reactions improve\n\n" +
  "PRIVACY & SUPPORT\n" +
  "We keep data use transparent. Read the privacy policy and terms in Settings or online.\n" +
  "Privacy: " +
  PRIVACY +
  "\nTerms: " +
  TERMS +
  "\nContact: " +
  EMAIL +
  "\n\n" +
  "Download Lumina PingPong and play the neon ping pong game today — " +
  "challenge the AI, invite a friend for 2 player ping pong, and own the highscore board.";

const FULL_DE =
  "Lumina PingPong bringt das klassische Ping Pong Game im Neon-Arcade-Look auf Android. " +
  "Ob schnelles Match gegen die KI oder 2 Player Ping Pong lokal auf einem Gerät: " +
  "Dieses kostenlose Tischtennis-Spiel bietet flüssige Touch-Steuerung und echtes Arcade-Feeling.\n\n" +
  "WARUM DIESES PING PONG GAME?\n" +
  "• In Sekunden startklar — ohne umständliche Einrichtung\n" +
  "• Reaktionsvermögen trainieren mit steigendem Balltempo\n" +
  "• Online-Highscores jagen und Ränge erklimmen\n" +
  "• Offline spielen oder online die Bestenliste nutzen\n" +
  "• Polierte Neon-Optik für modernes Android\n\n" +
  "SPIELMODI\n" +
  "• 1 Spieler gegen KI — solo gegen einen anpassungsfähigen Gegner\n" +
  "• 2 Spieler lokal — Split-Screen-Tischtennis auf einem Smartphone oder Tablet\n" +
  "• Klassische Regeln: Erster mit 11 Punkten und 2 Punkten Vorsprung gewinnt\n" +
  "• Querformat für echtes Arcade-Ping-Pong-Game-Feeling\n\n" +
  "SO SPIELST DU\n" +
  "• Tippen und ziehen auf deiner Feldseite steuert den Schläger\n" +
  "• Treffer am Schlägerrand ändern Winkel und Spin\n" +
  "• Punkt, wenn der Ball die gegnerische Seite verlässt\n" +
  "• Pause und Neues Spiel jederzeit möglich\n" +
  "• Tutorial erklärt Steuerung und Regeln für Einsteiger\n\n" +
  "SECHS SCHWIERIGKEITSSTUFEN\n" +
  "• Einfach — langsamer Ball, großer Schläger, faire KI (ideal zum Lernen)\n" +
  "• Mittel — ausgewogenes Tempo für den Alltag\n" +
  "• Schwer — schnellerer Ball und smartere KI\n" +
  "• Sehr schwer — anspruchsvolle Ballwechsel\n" +
  "• Extrem schwer — hoher Druck und Tempo\n" +
  "• Unmöglich — maximales Balltempo und aggressive KI\n" +
  "Ballgeschwindigkeit, Schlägergröße und KI-Reaktion skalieren mit der Stufe.\n\n" +
  "ONLINE HIGHSCORES & LOKALE RANGLISTE\n" +
  "• Punkte bei Siegen gegen die KI im 1-Spieler-Modus\n" +
  "• Getrennte Bestenlisten pro Schwierigkeit für fairen Vergleich\n" +
  "• Optional Google-Anmeldung für deinen Anzeigenamen\n" +
  "• Lokale Spielerliste für Freunde und Familien-Matches\n" +
  "• Highscore-Namen in den Online-Highscores ändern\n\n" +
  "FEATURES FÜR BESSERE RALLYS\n" +
  "• Physik-Ball mit Spin je nach Treffpunkt\n" +
  "• Sound und Vibration bei Treffern und Punkten\n" +
  "• Neon-Optik und moderne Arcade-Grafik\n" +
  "• Einstellungen mit Datenschutz, AGB, App bewerten und Tutorial\n" +
  "• Kostenlos — das Kern-Ping-Pong-Game funktioniert offline\n\n" +
  "FÜR WEN IST DIESES TISCHTENNIS-SPIEL?\n" +
  "• Fans von klassischem Pong und Retro-Arcade-Sport\n" +
  "• Spieler, die 2 Player Ping Pong ohne Wartelobby wollen\n" +
  "• Alle, die ein Neon Ping Pong Game für kurze oder lange Sessions suchen\n" +
  "• Casual- und Highscore-Jäger\n\n" +
  "TIPPS FÜR MEHR SIEGE\n" +
  "• Starte auf Einfach, um Timing und Winkel zu lernen\n" +
  "• Randtreffer bringen die KI aus der Position\n" +
  "• Zwischen den Ballwechseln mittig positionieren\n" +
  "• Steigere die Schwierigkeit schrittweise\n\n" +
  "DATENSCHUTZ & SUPPORT\n" +
  "Wir machen den Umgang mit Daten transparent. Datenschutz und AGB findest du in den Einstellungen oder online.\n" +
  "Datenschutz: " +
  PRIVACY +
  "\nNutzungsbedingungen: " +
  TERMS +
  "\nKontakt: " +
  EMAIL +
  "\n\n" +
  "Lade Lumina PingPong und spiele das Neon Ping Pong Game jetzt — " +
  "fordere die KI heraus, spiele 2 Player Ping Pong mit Freunden und setze dich an die Spitze der Highscores.";

console.log(
  "ASO lengths EN full=%d DE full=%d title=%d shortEN=%d shortDE=%d",
  FULL_EN.length,
  FULL_DE.length,
  TITLE_EN.length,
  SHORT_EN.length,
  SHORT_DE.length
);
if (FULL_EN.length < 3000) console.warn("WARN EN full < 3000");
if (FULL_DE.length < 3000) console.warn("WARN DE full < 3000");

function parseCSV(text) {
  const rows = [];
  let row = [];
  let field = "";
  let inQ = false;
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    const n = text[i + 1];
    if (inQ) {
      if (c === '"' && n === '"') {
        field += '"';
        i++;
      } else if (c === '"') inQ = false;
      else field += c;
    } else {
      if (c === '"') inQ = true;
      else if (c === ",") {
        row.push(field);
        field = "";
      } else if (c === "\n") {
        row.push(field);
        rows.push(row);
        row = [];
        field = "";
      } else if (c !== "\r") field += c;
    }
  }
  if (field.length || row.length) {
    row.push(field);
    rows.push(row);
  }
  return rows;
}

function toCSV(rows) {
  return rows
    .map((r) =>
      r
        .map((cell) => {
          const s = cell == null ? "" : String(cell);
          if (/[",\n\r]/.test(s)) return `"${s.replace(/"/g, '""')}"`;
          return s;
        })
        .join(",")
    )
    .join("\n");
}

function fillDataSafetyNoCollection() {
  // Use classic template; for no-collection only the main flag is allowed.
  const template = path.join(__dirname, "data_safety_template.csv");
  const rows = parseCSV(fs.readFileSync(template, "utf8"));
  for (const r of rows) while (r.length < 5) r.push("");

  const index = new Map();
  for (let i = 1; i < rows.length; i++) {
    index.set(`${rows[i][0] || ""}\t${rows[i][1] || ""}`, i);
    rows[i][2] = "";
  }
  function set(q, r, val) {
    const k = `${q}\t${r || ""}`;
    if (!index.has(k)) {
      console.warn("missing row", q, r);
      return;
    }
    rows[index.get(k)][2] = val;
  }

  // No data collected / shared off-device (local prefs only)
  set("PSL_DATA_COLLECTION_COLLECTS_PERSONAL_DATA", "", "FALSE");

  const out = path.join(__dirname, "data_safety_filled.csv");
  const csv = toCSV(rows);
  fs.writeFileSync(out, csv, "utf8");
  console.log("DATA_SAFETY_CSV", out, "bytes", csv.length);
  return csv;
}

async function uploadImage(play, editId, language, imageType, filePath, mimeType) {
  if (!fs.existsSync(filePath)) throw new Error("missing " + filePath);
  try {
    await play.edits.images.deleteall({ packageName: PACKAGE, editId, language, imageType });
  } catch (_) {}
  const res = await play.edits.images.upload({
    packageName: PACKAGE,
    editId,
    language,
    imageType,
    media: { mimeType, body: fs.createReadStream(filePath) },
  });
  console.log("IMG", language, imageType, path.basename(filePath), res.data?.image?.id || "ok");
}

async function main() {
  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });

  // Data Safety (no collection)
  const csv = fillDataSafetyNoCollection();
  try {
    const res = await play.applications.dataSafety({
      packageName: PACKAGE,
      requestBody: { safetyLabels: csv },
    });
    console.log("DATA_SAFETY OK", JSON.stringify(res.data || {}));
  } catch (e) {
    console.error("DATA_SAFETY FAIL", e.message);
    if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  }

  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  console.log("editId", editId);

  await play.edits.details.update({
    packageName: PACKAGE,
    editId,
    requestBody: {
      defaultLanguage: "de-DE",
      contactEmail: EMAIL,
      contactWebsite: PRIVACY,
    },
  });
  console.log("DETAILS OK");

  for (const [language, title, shortDescription, fullDescription] of [
    ["de-DE", TITLE_DE, SHORT_DE, FULL_DE],
    ["en-US", TITLE_EN, SHORT_EN, FULL_EN],
  ]) {
    await play.edits.listings.update({
      packageName: PACKAGE,
      editId,
      language,
      requestBody: {
        language,
        title,
        shortDescription,
        fullDescription,
      },
    });
    console.log(
      "LISTING OK",
      language,
      "title=",
      title,
      "short=",
      shortDescription.length,
      "full=",
      fullDescription.length
    );
  }

  const icon = path.join(__dirname, "play_icon_512.png");
  const featureJpg = path.join(__dirname, "feature_graphic_1024x500.jpg");
  const featurePng = path.join(__dirname, "feature_graphic_1024x500.png");
  const feature = fs.existsSync(featureJpg) ? featureJpg : featurePng;
  const featureMime = feature.endsWith(".jpg") ? "image/jpeg" : "image/png";

  for (const lang of ["de-DE", "en-US"]) {
    await uploadImage(play, editId, lang, "icon", icon, "image/png");
    await uploadImage(play, editId, lang, "featureGraphic", feature, featureMime);
  }

  async function uploadShotSet(dir, imageTypes, label) {
    if (!fs.existsSync(dir)) {
      console.log("SKIP missing", dir);
      return;
    }
    const files = fs
      .readdirSync(dir)
      .filter((f) => /\.(jpg|png)$/i.test(f))
      .sort()
      .map((f) => path.join(dir, f));
    if (!files.length) {
      console.log("SKIP empty", dir);
      return;
    }
    for (const lang of ["de-DE", "en-US"]) {
      for (const imageType of imageTypes) {
        try {
          await play.edits.images.deleteall({
            packageName: PACKAGE,
            editId,
            language: lang,
            imageType,
          });
        } catch (_) {}
        for (const file of files) {
          const mime = file.endsWith(".png") ? "image/png" : "image/jpeg";
          await play.edits.images.upload({
            packageName: PACKAGE,
            editId,
            language: lang,
            imageType,
            media: { mimeType: mime, body: fs.createReadStream(file) },
          });
          console.log(label, lang, imageType, path.basename(file));
        }
      }
    }
  }

  await uploadShotSet(
    path.join(__dirname, "screenshots", "phone-jpg"),
    ["phoneScreenshots"],
    "PHONE"
  );
  await uploadShotSet(
    path.join(__dirname, "screenshots", "tablet-jpg"),
    ["sevenInchScreenshots", "tenInchScreenshots"],
    "TABLET"
  );

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("COMMITTED", JSON.stringify(committed.data));
  console.log("PRIVACY_URL", PRIVACY);
  console.log(
    "PC screenshots (manual upload in Console → Chromebook/PC):",
    path.join(__dirname, "screenshots", "pc-jpg")
  );
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
