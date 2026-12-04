const fs = require("fs");
const path = require("path");
const os = require("os");
const { google } = require("googleapis");

const cfg = JSON.parse(
  fs.readFileSync(path.join(os.homedir(), ".config", "configstore", "firebase-tools.json"), "utf8")
);
// Use raw token - Firebase scopes may not include cloud-platform full
const token = cfg.tokens.access_token;

async function main() {
  // Try v3 projects update
  let r = await fetch(
    "https://cloudresourcemanager.googleapis.com/v3/projects/lumina-sudoku-80585?updateMask=displayName",
    {
      method: "PATCH",
      headers: { Authorization: "Bearer " + token, "Content-Type": "application/json" },
      body: JSON.stringify({ displayName: "AAA Lumina Sudoku Firebase" }),
    }
  );
  console.log("v3 displayName", r.status, (await r.text()).slice(0, 500));

  r = await fetch(
    "https://cloudresourcemanager.googleapis.com/v1/projects/lumina-sudoku-80585",
    {
      method: "PUT",
      headers: { Authorization: "Bearer " + token, "Content-Type": "application/json" },
      body: JSON.stringify({
        projectId: "lumina-sudoku-80585",
        name: "AAA Lumina Sudoku Firebase",
      }),
    }
  );
  console.log("v1 PUT", r.status, (await r.text()).slice(0, 500));

  // tokeninfo scopes
  r = await fetch("https://www.googleapis.com/oauth2/v3/tokeninfo?access_token=" + token);
  console.log("tokeninfo", await r.json());
}
main().catch(console.error);
