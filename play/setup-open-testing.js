/**
 * Open testing (beta) for Lumina PingPong:
 * - release 1.2.0 (vc 11) with worldwide country targeting
 */
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminapingpong.app";
const TRACK = "beta";
const VERSION_NAME = "1.2.0";
const VC = "11";

const notesDe = `Lumina PingPong 1.2.0 – Offener Test

• Neon Arcade Tischtennis / Ping Pong Game
• 1P gegen KI und 2P lokal
• 6 Schwierigkeitsstufen, Online-Highscores
• Tutorial, Einstellungen, Datenschutz & AGB
• Zurueck-Navigation und Beenden-Dialog

Vielen Dank fuers Testen! Feedback gerne an florianmarx75@gmail.com`;

const notesEn = `Lumina PingPong 1.2.0 – Open testing

• Neon arcade table tennis / ping pong game
• 1P vs AI and 2P local
• 6 difficulty levels, online highscores
• Tutorial, settings, privacy & terms
• Back navigation and exit dialog

Thanks for testing! Feedback: florianmarx75@gmail.com`;

// Broad country set + rest of world
const COUNTRIES = [
  "DE", "AT", "CH", "LI", "LU",
  "US", "CA", "GB", "IE",
  "FR", "BE", "NL", "ES", "PT", "IT",
  "PL", "CZ", "SK", "HU", "RO", "BG",
  "SE", "NO", "DK", "FI", "EE", "LV", "LT",
  "GR", "HR", "SI", "RS", "UA",
  "TR", "IL",
  "AU", "NZ",
  "BR", "MX", "AR", "CL", "CO",
  "IN", "JP", "KR", "SG", "MY", "TH", "PH", "ID", "VN",
  "ZA", "NG", "EG",
];

async function main() {
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  console.log("editId", editId);

  const releaseNotes = [
    { language: "de-DE", text: notesDe },
    { language: "en-US", text: notesEn },
  ];

  const releaseBody = {
    name: "Lumina PingPong " + VERSION_NAME + " open",
    versionCodes: [VC],
    status: "completed",
    releaseNotes,
    countryTargeting: {
      countries: COUNTRIES,
      includeRestOfWorld: true,
    },
  };

  // Try completed first
  try {
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track: TRACK,
      requestBody: {
        track: TRACK,
        releases: [releaseBody],
      },
    });
    console.log("TRACK beta completed + countries OK");
  } catch (e) {
    console.log("completed failed:", e.message);
    if (e.response?.data) console.log(JSON.stringify(e.response.data, null, 2));

    // Draft with countries
    releaseBody.status = "draft";
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track: TRACK,
      requestBody: {
        track: TRACK,
        releases: [releaseBody],
      },
    });
    console.log("TRACK beta draft + countries OK");
  }

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("COMMITTED", JSON.stringify(committed.data));

  const e2 = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const r = await play.edits.tracks.get({
    packageName: PACKAGE,
    editId: e2.data.id,
    track: TRACK,
  });
  console.log(
    "VERIFY beta",
    JSON.stringify(
      (r.data.releases || []).map((x) => ({
        name: x.name,
        status: x.status,
        vc: x.versionCodes,
        countries: x.countryTargeting,
      })),
      null,
      2
    )
  );
  await play.edits.delete({ packageName: PACKAGE, editId: e2.data.id }).catch(() => {});
  console.log("SUCCESS open testing beta", VERSION_NAME, "vc", VC);
  console.log(
    "Opt-in link (after Google processes): https://play.google.com/apps/testing/" + PACKAGE
  );
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
