/**
 * Production release for Lumina PingPong 1.2.0 (versionCode 11).
 * Countries already configured in Play Console.
 */
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminapingpong.app";
const VERSION_NAME = "1.2.0";
const VC = "11";

const notesDe = `Lumina PingPong 1.2.0

Willkommen zum Neon-Arcade Ping Pong Game!

• 1 Spieler gegen KI und 2 Spieler lokal
• 6 Schwierigkeitsstufen von Einfach bis Unmöglich
• Online-Highscores und lokale Rangliste
• Tutorial, Einstellungen, Datenschutz und AGB
• Moderne Touch-Steuerung im Querformat

Viel Spaß beim Spielen!`;

const notesEn = `Lumina PingPong 1.2.0

Welcome to the neon arcade ping pong game!

• 1 player vs AI and 2 players local
• 6 difficulty levels from Easy to Impossible
• Online highscores and local ranking
• Tutorial, settings, privacy policy and terms
• Modern landscape touch controls

Enjoy the game!`;

async function main() {
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  console.log("editId", editId);

  // Confirm production has countries
  const ca = await play.edits.countryavailability.get({
    packageName: PACKAGE,
    editId,
    track: "production",
  });
  console.log(
    "production countries:",
    (ca.data.countries || []).length,
    "restOfWorld:",
    ca.data.restOfWorld
  );
  if (!(ca.data.countries || []).length && !ca.data.restOfWorld) {
    throw new Error("Production still has no countries — set them in Console first");
  }

  const releaseNotes = [
    { language: "de-DE", text: notesDe },
    { language: "en-US", text: notesEn },
  ];

  // Production release
  let status = "completed";
  try {
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track: "production",
      requestBody: {
        track: "production",
        releases: [
          {
            name: "Lumina PingPong " + VERSION_NAME,
            versionCodes: [VC],
            status: "completed",
            releaseNotes,
          },
        ],
      },
    });
    console.log("TRACK production completed OK");
  } catch (e) {
    console.log("completed failed:", e.message);
    if (e.response?.data) console.log(JSON.stringify(e.response.data, null, 2));
    status = "draft";
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track: "production",
      requestBody: {
        track: "production",
        releases: [
          {
            name: "Lumina PingPong " + VERSION_NAME,
            versionCodes: [VC],
            status: "draft",
            releaseNotes,
          },
        ],
      },
    });
    console.log("TRACK production draft OK");
  }

  // Keep open testing (beta) completed on same version
  try {
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track: "beta",
      requestBody: {
        track: "beta",
        releases: [
          {
            name: "Lumina PingPong " + VERSION_NAME + " open",
            versionCodes: [VC],
            status: "completed",
            releaseNotes,
          },
        ],
      },
    });
    console.log("TRACK beta completed OK");
  } catch (e) {
    console.log("beta skip:", e.message);
  }

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("COMMITTED", JSON.stringify(committed.data));

  const e2 = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  for (const t of ["production", "beta", "alpha", "internal"]) {
    try {
      const r = await play.edits.tracks.get({
        packageName: PACKAGE,
        editId: e2.data.id,
        track: t,
      });
      console.log(
        "VERIFY",
        t,
        JSON.stringify(
          (r.data.releases || []).map((x) => ({
            name: x.name,
            status: x.status,
            vc: x.versionCodes,
          }))
        )
      );
    } catch (e) {
      console.log("VERIFY", t, e.message);
    }
  }
  await play.edits.delete({ packageName: PACKAGE, editId: e2.data.id }).catch(() => {});

  console.log("SUCCESS production", VERSION_NAME, "vc", VC, "status", status);
  if (status === "completed") {
    console.log(
      "Release is submitted/rolled out. Google may still need review before it is fully live."
    );
  } else {
    console.log(
      "Draft only — open Console → Produktion → Review & roll out / send for review."
    );
  }
  console.log("Store: https://play.google.com/store/apps/details?id=" + PACKAGE);
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
