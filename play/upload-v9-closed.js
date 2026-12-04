const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");
const PACKAGE = "com.luminapingpong.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const VERSION_NAME = "1.1.7";
const notesDe = "Lumina PingPong 1.1.7\n\n• Einfach-Modus deutlich leichter\n• Langsamerer Ball, groesserer Schlaeger, traegere KI\n• KI macht auf Einfach absichtliche Fehler";
const notesEn = "Lumina PingPong 1.1.7\n\n• Easy mode much easier\n• Slower ball, larger paddle, slower AI\n• AI makes intentional mistakes on Easy";
async function main() {
  if (!fs.existsSync(AAB)) throw new Error("AAB missing");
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
  const releaseNotes = [{ language: "de-DE", text: notesDe }, { language: "en-US", text: notesEn }];
  for (const track of ["alpha", "internal"]) {
    await play.edits.tracks.update({
      packageName: PACKAGE, editId, track,
      requestBody: { track, releases: [{ name: "Lumina PingPong " + VERSION_NAME, versionCodes: [vc], status: "completed", releaseNotes }] },
    });
    console.log("TRACK OK", track, vc);
  }
  await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS", vc, VERSION_NAME);
}
main().catch((e) => { console.error("FAIL", e.message); process.exit(1); });
