const { google } = require("googleapis");
const path = require("path");

const PACKAGE = "com.luminapingpong.app";
const VERSION_NAME = "1.0.0";
const vc = "1";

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
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  console.log("editId", editId);

  const releaseNotes = [
    { language: "de-DE", text: notesDe },
    { language: "en-US", text: notesEn },
  ];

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
            status: "completed",
            releaseNotes,
          },
        ],
      },
    });
    console.log("TRACK OK", track, "completed", vc);
  }

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS", JSON.stringify(committed.data));

  const e2 = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  for (const t of ["alpha", "internal"]) {
    const r = await play.edits.tracks.get({
      packageName: PACKAGE,
      editId: e2.data.id,
      track: t,
    });
    const rel = (r.data.releases || []).map((x) => ({
      status: x.status,
      vc: x.versionCodes,
      name: x.name,
    }));
    console.log(t, JSON.stringify(rel));
  }
  await play.edits.delete({ packageName: PACKAGE, editId: e2.data.id }).catch(() => {});
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
