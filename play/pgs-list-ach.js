const fs = require("fs");
const path = require("path");
const os = require("os");
const { google } = require("googleapis");

const cfg = JSON.parse(
  fs.readFileSync(path.join(os.homedir(), ".config", "configstore", "firebase-tools.json"), "utf8")
);
const token = cfg.tokens.access_token;
const APP_ID = "938352188782";

async function main() {
  // Try list achievements via games configuration
  const urls = [
    `https://www.googleapis.com/games/v1configuration/applications/${APP_ID}/achievements`,
    `https://gamesconfiguration.googleapis.com/games/v1configuration/applications/${APP_ID}/achievements`,
    `https://www.googleapis.com/games/v1configuration/achievements`,
  ];
  for (const u of urls) {
    const r = await fetch(u, { headers: { Authorization: "Bearer " + token } });
    const t = await r.text();
    console.log("USER", r.status, u.slice(0, 80), t.slice(0, 250));
  }

  // SA with androidpublisher
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: [
      "https://www.googleapis.com/auth/androidpublisher",
      "https://www.googleapis.com/auth/games",
      "https://www.googleapis.com/auth/androidpublisher",
    ],
  });
  const client = await auth.getClient();
  const at = (await client.getAccessToken()).token;
  for (const u of urls) {
    const r = await fetch(u, { headers: { Authorization: "Bearer " + at } });
    const t = await r.text();
    console.log("SA", r.status, u.slice(0, 80), t.slice(0, 250));
  }

  // gamesConfiguration client
  try {
    const gc = google.gamesConfiguration({ version: "v1configuration", auth });
    const list = await gc.achievementConfigurations.list({ applicationId: APP_ID });
    console.log("list via client", JSON.stringify(list.data).slice(0, 500));
  } catch (e) {
    console.log("gc list", e.message);
    if (e.response?.data) console.log(JSON.stringify(e.response.data).slice(0, 400));
  }
}
main().catch(console.error);
