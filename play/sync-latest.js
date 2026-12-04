/**
 * Ensure latest AAB (1.1.0 / vc2) is on internal + closed (alpha),
 * and store listing is refreshed.
 */
const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");
const { spawnSync } = require("child_process");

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
const VERSION_NAME = "1.1.0";
const EXPECTED_VC = "2";

const notesDe = `Lumina PingPong 1.1.0

• Online-Highscores (Firebase) pro Schwierigkeit
• Sechs Stufen: Einfach, Mittel, Schwer, Sehr schwer, Extrem schwer, Unmöglich
• Punkte gegen die KI zählen online und lokal
• Anzeigename im Highscore wählbar
• Target API 36`;

const notesEn = `Lumina PingPong 1.1.0

• Online highscores (Firebase) per difficulty
• Six levels: Easy through Impossible
• Points vs AI count online and locally
• Display name on leaderboard
• Target API 36`;

async function main() {
  // 1) Store listing + assets
  console.log("--- store listing ---");
  const listing = spawnSync(process.execPath, [path.join(__dirname, "setup-play-content.js")], {
    cwd: __dirname,
    encoding: "utf8",
    stdio: "inherit",
  });
  if (listing.status !== 0) {
    console.warn("setup-play-content exited", listing.status);
  }

  // 2) Tracks to latest
  console.log("--- tracks ---");
  if (!fs.existsSync(AAB)) throw new Error("AAB missing: " + AAB);

  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;

  let vc = EXPECTED_VC;
  const bundles = await play.edits.bundles.list({ packageName: PACKAGE, editId });
  const codes = (bundles.data.bundles || []).map((b) => String(b.versionCode));
  console.log("bundles on Play:", codes.join(", ") || "(none)");

  if (!codes.includes(EXPECTED_VC)) {
    console.log("uploading AAB…");
    const up = await play.edits.bundles.upload({
      packageName: PACKAGE,
      editId,
      media: { mimeType: "application/octet-stream", body: fs.createReadStream(AAB) },
    });
    vc = String(up.data.versionCode);
  } else {
    console.log("reuse versionCode", EXPECTED_VC);
  }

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
    console.log("TRACK OK", track, "vc", vc, "status completed");
  }

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("COMMITTED", JSON.stringify(committed.data));

  // verify
  const e2 = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  for (const t of ["alpha", "internal"]) {
    const r = await play.edits.tracks.get({
      packageName: PACKAGE,
      editId: e2.data.id,
      track: t,
    });
    const rel = (r.data.releases || []).map((x) => ({
      name: x.name,
      status: x.status,
      vc: x.versionCodes,
    }));
    console.log("VERIFY", t, JSON.stringify(rel));
  }
  await play.edits.delete({ packageName: PACKAGE, editId: e2.data.id }).catch(() => {});
  console.log("SUCCESS latest", VERSION_NAME, "vc", vc);
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
