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
const VERSION_NAME = "1.3.1";

const notesDe =
  "Lumina PingPong 1.3.1 – Play Games live\n\n" +
  "• Play Games: 10 Erfolge + 7 Bestenlisten (IDs aktiv)\n" +
  "• PGS-Anmeldedaten mit Firebase verknuepft\n" +
  "• Siege melden Erfolge und Scores an Play Games\n" +
  "• Menue: Erfolge und Bestenlisten oeffnen\n" +
  "• Firestore-Highscores unveraendert";

const notesEn =
  "Lumina PingPong 1.3.1 – Play Games live\n\n" +
  "• Play Games: 10 achievements + 7 leaderboards (IDs active)\n" +
  "• PGS credentials linked with Firebase\n" +
  "• Wins report achievements and scores to Play Games\n" +
  "• Menu: open achievements and leaderboards\n" +
  "• Firestore highscores unchanged";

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
  console.log("Uploaded bundle versionCode", vc);

  const releaseNotes = [
    { language: "de-DE", text: notesDe },
    { language: "en-US", text: notesEn },
  ];

  const tracks = ["internal", "alpha", "production"];
  for (const track of tracks) {
    try {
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
    } catch (e) {
      console.error("TRACK FAIL", track, e.message);
      if (e.response?.data) console.error(JSON.stringify(e.response.data));
      throw e;
    }
  }

  await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS", vc, VERSION_NAME);
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data));
  process.exit(1);
});
