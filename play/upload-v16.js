const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");
const PACKAGE = "com.luminapingpong.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const VERSION_NAME = "1.4.1";
const notesDe =
  "Lumina PingPong 1.4.1\n\n" +
  "• Play Games Level Up: Spielstatistiken nach jeder Partie\n" +
  "• Siege, Punkte, Ballwechsel und Gesamtpunkte fuer das Spielerprofil\n" +
  "• Sidekick-Griff oben links, weg vom Schlaeger\n" +
  "• Niederlagen zaehlen jetzt auch in den Spielstatistiken";
const notesEn =
  "Lumina PingPong 1.4.1\n\n" +
  "• Play Games Level Up: game stats after every match\n" +
  "• Wins, points, rallies and total points for the gamer profile\n" +
  "• Sidekick handle at the top left, away from the paddle\n" +
  "• Losses are included in game stats";
async function main() {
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
  for (const track of ["internal", "alpha", "production"]) {
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track,
      requestBody: {
        track,
        releases: [{
          name: "Lumina PingPong " + VERSION_NAME,
          versionCodes: [vc],
          status: "completed",
          releaseNotes,
        }],
      },
    });
    console.log("TRACK OK", track, vc);
  }
  await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS", vc, VERSION_NAME);
}
main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data));
  process.exit(1);
});
