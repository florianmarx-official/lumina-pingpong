const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");
const PACKAGE = "com.luminapingpong.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const VERSION_NAME = "1.3.2";
const notesDe =
  "Lumina PingPong 1.3.2\n\n" +
  "• Edge-to-Edge (Android 15+ randlose Anzeige)\n" +
  "• R8-Optimierung (kleinere App, weniger RAM)\n" +
  "• Bessere Unterstuetzung grosser Displays (resizeable)\n" +
  "• Play Games Erfolge & Bestenlisten";
const notesEn =
  "Lumina PingPong 1.3.2\n\n" +
  "• Edge-to-edge display (Android 15+)\n" +
  "• R8 optimization (smaller app, less RAM)\n" +
  "• Better large-display support (resizeable)\n" +
  "• Play Games achievements & leaderboards";
async function main() {
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  const up = await play.edits.bundles.upload({
    packageName: PACKAGE, editId,
    media: { mimeType: "application/octet-stream", body: fs.createReadStream(AAB) },
  });
  const vc = String(up.data.versionCode);
  const releaseNotes = [
    { language: "de-DE", text: notesDe },
    { language: "en-US", text: notesEn },
  ];
  for (const track of ["internal", "alpha", "production"]) {
    await play.edits.tracks.update({
      packageName: PACKAGE, editId, track,
      requestBody: {
        track,
        releases: [{ name: "Lumina PingPong " + VERSION_NAME, versionCodes: [vc], status: "completed", releaseNotes }],
      },
    });
    console.log("TRACK OK", track, vc);
  }
  await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS", vc, VERSION_NAME);
}
main().catch((e) => { console.error("FAIL", e.message); if (e.response?.data) console.error(JSON.stringify(e.response.data)); process.exit(1); });
