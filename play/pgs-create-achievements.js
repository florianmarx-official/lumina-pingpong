const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const APP_ID = "938352188782";
const auth = new google.auth.GoogleAuth({
  keyFile: path.join(__dirname, "play-service-account.json"),
  scopes: ["https://www.googleapis.com/auth/androidpublisher"],
});

// Achievements for PingPong (distinct names from Sudoku)
const ACHIEVEMENTS = [
  {
    key: "achievement_first_win",
    type: "STANDARD",
    name: "Erster Sieg",
    nameEn: "First Win",
    desc: "Gewinne dein erstes Spiel gegen die KI.",
    descEn: "Win your first match against the AI.",
    points: 5,
    icon: "ach_first_win.png",
  },
  {
    key: "achievement_win_easy",
    type: "STANDARD",
    name: "Einfach gemeistert",
    nameEn: "Easy Mastered",
    desc: "Siege auf Schwierigkeit Einfach.",
    descEn: "Win on Easy difficulty.",
    points: 5,
    icon: "ach_easy.png",
  },
  {
    key: "achievement_win_medium",
    type: "STANDARD",
    name: "Mittel gemeistert",
    nameEn: "Medium Mastered",
    desc: "Siege auf Schwierigkeit Mittel.",
    descEn: "Win on Medium difficulty.",
    points: 10,
    icon: "ach_medium.png",
  },
  {
    key: "achievement_win_hard",
    type: "STANDARD",
    name: "Schwer gemeistert",
    nameEn: "Hard Mastered",
    desc: "Siege auf Schwierigkeit Schwer.",
    descEn: "Win on Hard difficulty.",
    points: 15,
    icon: "ach_hard.png",
  },
  {
    key: "achievement_win_very_hard",
    type: "STANDARD",
    name: "Sehr schwer gemeistert",
    nameEn: "Very Hard Mastered",
    desc: "Siege auf Schwierigkeit Sehr schwer.",
    descEn: "Win on Very Hard difficulty.",
    points: 20,
    icon: "ach_very_hard.png",
  },
  {
    key: "achievement_win_extreme",
    type: "STANDARD",
    name: "Extrem gemeistert",
    nameEn: "Extreme Mastered",
    desc: "Siege auf Schwierigkeit Extrem.",
    descEn: "Win on Extreme difficulty.",
    points: 25,
    icon: "ach_extreme.png",
  },
  {
    key: "achievement_win_impossible",
    type: "STANDARD",
    name: "Unmöglich!",
    nameEn: "Impossible!",
    desc: "Siege auf Schwierigkeit Unmöglich.",
    descEn: "Win on Impossible difficulty.",
    points: 50,
    icon: "ach_impossible.png",
  },
  {
    key: "achievement_two_player",
    type: "STANDARD",
    name: "Doppelspieler",
    nameEn: "Two Player",
    desc: "Gewinne ein lokales 2-Spieler-Match.",
    descEn: "Win a local two-player match.",
    points: 10,
    icon: "ach_two_player.png",
  },
  {
    key: "achievement_wins_10",
    type: "INCREMENTAL",
    name: "10 Siege",
    nameEn: "10 Wins",
    desc: "Gewinne 10 Spiele gegen die KI.",
    descEn: "Win 10 matches against the AI.",
    points: 20,
    steps: 10,
    icon: "ach_wins_10.png",
  },
  {
    key: "achievement_wins_50",
    type: "INCREMENTAL",
    name: "50 Siege",
    nameEn: "50 Wins",
    desc: "Gewinne 50 Spiele gegen die KI.",
    descEn: "Win 50 matches against the AI.",
    points: 50,
    steps: 50,
    icon: "ach_wins_50.png",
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
  const authClient = await auth.getClient();
  const gc = google.gamesConfiguration({ version: "v1configuration", auth: authClient });

  // List existing to avoid duplicates
  const existing = await gc.achievementConfigurations.list({ applicationId: APP_ID, maxResults: 200 });
  const items = existing.data.items || [];
  console.log("Existing achievements:", items.length);
  const byName = new Map();
  for (const it of items) {
    const n =
      it.published?.name?.translations?.[0]?.value ||
      it.draft?.name?.translations?.[0]?.value ||
      it.id;
    byName.set(n, it);
    console.log(" -", n, it.id, it.achievementType, it.published ? "published" : "draft");
  }

  const results = {};

  for (const ach of ACHIEVEMENTS) {
    if (byName.has(ach.name) || byName.has(ach.nameEn)) {
      const ex = byName.get(ach.name) || byName.get(ach.nameEn);
      console.log("SKIP exists", ach.name, ex.id);
      results[ach.key] = ex.id;
      continue;
    }

    const body = {
      achievementType: ach.type,
      initialState: "REVEALED",
      stepsToUnlock: ach.type === "INCREMENTAL" ? ach.steps : undefined,
      draft: {
        kind: "gamesConfiguration#achievementConfigurationDetail",
        name: bundle(ach.name, ach.nameEn),
        description: bundle(ach.desc, ach.descEn),
        pointValue: ach.points,
      },
    };

    try {
      const created = await gc.achievementConfigurations.insert({
        applicationId: APP_ID,
        requestBody: body,
      });
      console.log("CREATED", ach.name, created.data.id, created.data.token?.slice?.(0, 20));
      results[ach.key] = created.data.id;

      // Try upload icon if API supports - image URLs might need separate call
    } catch (e) {
      console.log("FAIL", ach.name, e.message);
      if (e.response?.data) console.log(JSON.stringify(e.response.data).slice(0, 500));
    }
  }

  // Write mapping
  fs.writeFileSync(
    path.join(__dirname, "pgs-achievement-ids.json"),
    JSON.stringify(results, null, 2)
  );
  console.log("\n=== IDs ===");
  console.log(JSON.stringify(results, null, 2));
}
main().catch((e) => {
  console.error(e);
  process.exit(1);
});
