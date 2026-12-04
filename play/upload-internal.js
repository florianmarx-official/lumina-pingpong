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

const notesDe = `Erste Version von Lumina PingPong

• Neon-Arcade Table Tennis mit 1P (KI) und 2P (lokal)
• Drei Schwierigkeitsstufen: Leicht, Mittel, Schwer
• Rangliste & Spieler mit Punktevergabe
• Imagine-Assets: Icon, Hero, Schwierigkeits-Kacheln, Sieg-Screen
• Target API Level 36 (Android 16)`;

const notesEn = `First release of Lumina PingPong

• Neon arcade table tennis with 1P (AI) and 2P (local)
• Three difficulty levels: Easy, Medium, Hard
• Ranking & players with score awards
• Imagine assets: icon, hero, difficulty tiles, win screen
• Target API level 36 (Android 16)`;

async function main() {
  if (!fs.existsSync(AAB)) throw new Error("AAB missing: " + AAB);
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });

  let editId;
  try {
    const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
    editId = edit.data.id;
  } catch (e) {
    const msg = e.message || "";
    const data = e.response?.data;
    console.error("EDIT_INSERT_FAILED", msg);
    if (data) console.error(JSON.stringify(data, null, 2));
    if (
      msg.includes("packageNotFound") ||
      msg.includes("404") ||
      JSON.stringify(data || {}).includes("packageNotFound")
    ) {
      console.error(
        "\nDie App com.luminapingpong.app existiert noch nicht in der Play Console.\n" +
          "Bitte einmal anlegen (App erstellen), dann dieses Script erneut ausführen.\n" +
          "Package: com.luminapingpong.app\n" +
          "Name: Lumina PingPong\n" +
          "Service-Account muss als Nutzer freigeschaltet sein (wie bei Lumina Sudoku)."
      );
    }
    process.exit(1);
  }

  const up = await play.edits.bundles.upload({
    packageName: PACKAGE,
    editId,
    media: { mimeType: "application/octet-stream", body: fs.createReadStream(AAB) },
  });
  const vc = String(up.data.versionCode);
  const releaseNotes = [
    { language: "de-DE", text: notesDe },
    { language: "en-US", text: notesEn },
  ];
  await play.edits.tracks.update({
    packageName: PACKAGE,
    editId,
    track: "internal",
    requestBody: {
      track: "internal",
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
  await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS", vc, VERSION_NAME);
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
