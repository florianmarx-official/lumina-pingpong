const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");
const PACKAGE = "com.luminapingpong.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const VERSION_NAME = "1.1.6";
const notesDe = "Lumina PingPong 1.1.6\n\n• Ballgeschwindigkeit deutlich erhoeht (alle Stufen)\n• Einfach schon flott, Unmoeglich sehr rasant\n• KI und Max-Tempo angepasst";
const notesEn = "Lumina PingPong 1.1.6\n\n• Ball speed increased across all difficulties\n• Easy already snappy, Impossible very fast\n• AI and speed caps adjusted";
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
