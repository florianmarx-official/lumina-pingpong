const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");
const PACKAGE = "com.luminapingpong.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const VERSION_NAME = "1.4.0";
const notesDe =
  "Lumina PingPong 1.4.0\n\n" +
  "• Oberflaeche im Stil von Android 17 (Material 3 Expressive)\n" +
  "• Menue mit zwei Bereichen auf breiten Displays\n" +
  "• Groessere Schaltflaechen und klarere Spielerfarben\n" +
  "• Rangliste, Highscores, Einstellungen und Dialoge ueberarbeitet";
const notesEn =
  "Lumina PingPong 1.4.0\n\n" +
  "• Android 17 look (Material 3 Expressive)\n" +
  "• Two-pane menu on wide screens\n" +
  "• Larger buttons and clearer player colors\n" +
  "• Ranking, high scores, settings, and dialogs refreshed";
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
