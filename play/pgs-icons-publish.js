const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");
const APP_ID = "938352188782";
const ids = JSON.parse(fs.readFileSync("pgs-achievement-ids.json", "utf8"));
const auth = new google.auth.GoogleAuth({
  keyFile: path.join(__dirname, "play-service-account.json"),
  scopes: ["https://www.googleapis.com/auth/androidpublisher"],
});

async function main() {
  const client = await auth.getClient();
  const gc = google.gamesConfiguration({ version: "v1configuration", auth: client });
  const token = (await client.getAccessToken()).token;

  // Methods available?
  console.log("achievement methods", Object.keys(gc.achievementConfigurations));

  // Try image upload for first achievement
  const achId = ids.achievement_first_win;
  const get = await gc.achievementConfigurations.get({ achievementId: achId });
  console.log("get", JSON.stringify(get.data, null, 2).slice(0, 1500));

  // Publish: imageConfigurations or patch draft then publish
  // Try: POST .../achievements/{id}/images/{imageType}
  const iconPath = path.join(__dirname, "play-games/achievements/ach_first_win.png");
  const buf = fs.readFileSync(iconPath);

  // List image types
  const imageTypes = ["ACHIEVEMENT_ICON", "ICON", "achievementIcon"];
  for (const type of imageTypes) {
    const url = `https://www.googleapis.com/upload/games/v1configuration/achievements/${achId}/image?imageType=${type}&uploadType=media`;
    const r = await fetch(url, {
      method: "POST",
      headers: {
        Authorization: "Bearer " + token,
        "Content-Type": "image/png",
        "Content-Length": String(buf.length),
      },
      body: buf,
    });
    const t = await r.text();
    console.log("upload", type, r.status, t.slice(0, 200));
  }

  // Try publish all drafts - applications.publish?
  try {
    const pub = await fetch(
      `https://www.googleapis.com/games/v1configuration/applications/${APP_ID}/achievements:publishAll`,
      { method: "POST", headers: { Authorization: "Bearer " + token } }
    );
    console.log("publishAll", pub.status, (await pub.text()).slice(0, 300));
  } catch (e) {
    console.log(e.message);
  }
}
main().catch(console.error);
