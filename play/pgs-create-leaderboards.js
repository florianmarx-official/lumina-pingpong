const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const APP_ID = "938352188782";
const auth = new google.auth.GoogleAuth({
  keyFile: path.join(__dirname, "play-service-account.json"),
  scopes: ["https://www.googleapis.com/auth/androidpublisher"],
});

const LEADERBOARDS = [
  {
    key: "leaderboard_overall",
    name: "Gesamtpunkte",
    nameEn: "Overall Score",
    scoreFormat: "NUMERIC",
  },
  {
    key: "leaderboard_easy",
    name: "Einfach",
    nameEn: "Easy",
    scoreFormat: "NUMERIC",
  },
  {
    key: "leaderboard_medium",
    name: "Mittel",
    nameEn: "Medium",
    scoreFormat: "NUMERIC",
  },
  {
    key: "leaderboard_hard",
    name: "Schwer",
    nameEn: "Hard",
    scoreFormat: "NUMERIC",
  },
  {
    key: "leaderboard_very_hard",
    name: "Sehr schwer",
    nameEn: "Very Hard",
    scoreFormat: "NUMERIC",
  },
  {
    key: "leaderboard_extreme",
    name: "Extrem",
    nameEn: "Extreme",
    scoreFormat: "NUMERIC",
  },
  {
    key: "leaderboard_impossible",
    name: "Unmöglich",
    nameEn: "Impossible",
    scoreFormat: "NUMERIC",
  },
];

function bundle(de, en) {
  return {
    kind: "gamesConfiguration#localizedStringBundle",
    translations: [
      { kind: "gamesConfiguration#localizedString", locale: "de-DE", value: de },
      { kind: "gamesConfiguration#localizedString", locale: "en-US", value: en },
    ],
  };
}

async function main() {
  const client = await auth.getClient();
  const gc = google.gamesConfiguration({ version: "v1configuration", auth: client });

  // List existing
  let items = [];
  try {
    const existing = await gc.leaderboardConfigurations.list({
      applicationId: APP_ID,
      maxResults: 200,
    });
    items = existing.data.items || [];
  } catch (e) {
    console.log("list fail", e.message);
    if (e.response?.data) console.log(JSON.stringify(e.response.data).slice(0, 400));
  }

  console.log("Existing leaderboards:", items.length);
  const byName = new Map();
  for (const it of items) {
    const n =
      it.published?.name?.translations?.[0]?.value ||
      it.draft?.name?.translations?.[0]?.value ||
      it.id;
    byName.set(n, it);
    console.log(" -", n, it.id, it.scoreOrder || it.scoreFormat);
  }

  const results = {};

  for (const lb of LEADERBOARDS) {
    // Prefer ping-pong specific names; also skip if exact match
    if (byName.has(lb.name) || byName.has(lb.nameEn)) {
      const ex = byName.get(lb.name) || byName.get(lb.nameEn);
      console.log("SKIP exists", lb.name, ex.id);
      results[lb.key] = ex.id;
      continue;
    }

    // Prefix to distinguish from any Sudoku boards
    const nameDe = `PingPong – ${lb.name}`;
    const nameEn = `PingPong – ${lb.nameEn}`;

    if (byName.has(nameDe) || byName.has(nameEn)) {
      const ex = byName.get(nameDe) || byName.get(nameEn);
      console.log("SKIP exists", nameDe, ex.id);
      results[lb.key] = ex.id;
      continue;
    }

    const body = {
      scoreOrder: "LARGER_IS_BETTER",
      scoreFormat: {
        kind: "gamesConfiguration#gamesNumberFormatConfiguration",
        numberFormatType: "NUMERIC",
      },
      draft: {
        kind: "gamesConfiguration#leaderboardConfigurationDetail",
        name: bundle(nameDe, nameEn),
        // iconUrl optional
      },
    };

    try {
      const created = await gc.leaderboardConfigurations.insert({
        applicationId: APP_ID,
        requestBody: body,
      });
      console.log("CREATED", nameDe, created.data.id);
      results[lb.key] = created.data.id;
    } catch (e) {
      console.log("FAIL", lb.name, e.message);
      if (e.response?.data) console.log(JSON.stringify(e.response.data).slice(0, 600));
    }
  }

  fs.writeFileSync(
    path.join(__dirname, "pgs-leaderboard-ids.json"),
    JSON.stringify(results, null, 2)
  );
  console.log("\n=== IDs ===");
  console.log(JSON.stringify(results, null, 2));
}
main().catch((e) => {
  console.error(e);
  process.exit(1);
});
