/**
 * Geschlossener Test (alpha) + Interner Test für Lumina PingPong.
 * Nutzt vorhandenes Bundle (versionCode 1), lädt nur neu hoch falls nötig.
 */
const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminapingpong.app";
const AAB = path.join(
  __dirname,
  "..",
  "app",
  "build",
  "outputs",
  "bundle",
  "release",
  "app-release.aab"
);
const VERSION_NAME = "1.0.0";
const VERSION_CODE = "1";

const notesDe = `Lumina PingPong 1.0.0 – Geschlossener Test

• Neon-Arcade Table Tennis mit 1P (KI) und 2P (lokal)
• Drei Schwierigkeitsstufen: Leicht, Mittel, Schwer
• Rangliste & Spieler mit Punktevergabe
• Imagine-Assets: Icon, Hero, Schwierigkeits-Kacheln, Sieg-Screen
• Target API Level 36 (Android 16)`;

const notesEn = `Lumina PingPong 1.0.0 – Closed testing

• Neon arcade table tennis with 1P (AI) and 2P (local)
• Three difficulty levels: Easy, Medium, Hard
• Ranking & players with score awards
• Imagine assets: icon, hero, difficulty tiles, win screen
• Target API level 36 (Android 16)`;

async function main() {
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  let edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  let editId = edit.data.id;
  console.log("editId", editId);

  // Prefer existing versionCode; re-upload only if missing
  let vc = VERSION_CODE;
  try {
    const bundles = await play.edits.bundles.list({ packageName: PACKAGE, editId });
    const codes = (bundles.data.bundles || []).map((b) => String(b.versionCode));
    console.log("existing bundles", codes.join(", ") || "(none)");
    if (!codes.includes(VERSION_CODE)) {
      if (!fs.existsSync(AAB)) throw new Error("AAB missing: " + AAB);
      const up = await play.edits.bundles.upload({
        packageName: PACKAGE,
        editId,
        media: { mimeType: "application/octet-stream", body: fs.createReadStream(AAB) },
      });
      vc = String(up.data.versionCode);
      console.log("uploaded bundle versionCode", vc);
    } else {
      console.log("reuse bundle versionCode", VERSION_CODE);
    }
  } catch (e) {
    // list may fail on empty edits; try upload
    if (!fs.existsSync(AAB)) throw e;
    console.log("bundle list failed, uploading:", e.message);
    const up = await play.edits.bundles.upload({
      packageName: PACKAGE,
      editId,
      media: { mimeType: "application/octet-stream", body: fs.createReadStream(AAB) },
    });
    vc = String(up.data.versionCode);
    console.log("uploaded bundle versionCode", vc);
  }

  const releaseNotes = [
    { language: "de-DE", text: notesDe },
    { language: "en-US", text: notesEn },
  ];

  // alpha = Geschlossener Test, internal = Interner Test
  // Draft-Apps erlauben oft nur status "draft" (nicht "completed") auf neuen Tracks.
  const tryStatuses = ["completed", "draft"];
  let lastErr = null;
  for (const status of tryStatuses) {
    try {
      for (const track of ["alpha", "internal"]) {
        await play.edits.tracks.update({
          packageName: PACKAGE,
          editId,
          track,
          requestBody: {
            track,
            releases: [
              {
                name: "Lumina PingPong " + VERSION_NAME,
                versionCodes: [vc],
                status,
                releaseNotes,
              },
            ],
          },
        });
        console.log("TRACK OK", track, "status", status, "vc", vc);
      }
      const committed = await play.edits.commit({ packageName: PACKAGE, editId });
      console.log(
        "SUCCESS closed+internal",
        status,
        vc,
        VERSION_NAME,
        JSON.stringify(committed.data)
      );
      if (status === "draft") {
        console.log(
          "HINWEIS: Release ist DRAFT (App noch nicht vollständig eingerichtet).\n" +
            "Play Console → Testen → Geschlossener Test → Version prüfen → Rollout starten."
        );
      }
      lastErr = null;
      break;
    } catch (e) {
      lastErr = e;
      console.error("status", status, "failed:", e.message);
      // new edit for retry
      const edit2 = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
      editId = edit2.data.id;
      console.log("retry editId", editId);
    }
  }
  if (lastErr) throw lastErr;
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
