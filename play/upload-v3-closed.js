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
const VERSION_NAME = "1.1.1";

const notesDe = `Lumina PingPong 1.1.1

• Spielstart 1P behoben (startet sofort, kein hängender Dialog)
• Alle 6 Schwierigkeiten horizontal wählbar (wischen)
• Mit Google anmelden für Online-Highscores
• Stabilerer Game-Loop / Initialisierung`;

const notesEn = `Lumina PingPong 1.1.1

• Fixed 1P start (starts immediately, no stuck dialog)
• All 6 difficulties via horizontal scroll
• Sign in with Google for online highscores
• More reliable game loop / init`;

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
