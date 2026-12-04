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
const VERSION_NAME = "1.1.2";

const notesDe = `Lumina PingPong 1.1.2

• Spielstart / Neues Spiel behoben (robuster Game-Loop)
• Google-Login Fehlercode 10 behoben (Play App Signing SHA-1)
• Ball und Schläger starten zuverlässig
• 6 Schwierigkeiten + Online-Highscores`;

const notesEn = `Lumina PingPong 1.1.2

• Fixed game start / new game (robust game loop)
• Fixed Google sign-in error 10 (Play App Signing SHA-1)
• Reliable ball and paddle start
• 6 difficulties + online highscores`;

async function main() {
  if (!fs.existsSync(AAB)) throw new Error("AAB missing: " + AAB);
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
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
    console.log("TRACK OK", track, vc);
  }
  await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS", vc, VERSION_NAME);
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
