const fs = require("fs");
const path = require("path");
const os = require("os");

const cfg = JSON.parse(
  fs.readFileSync(path.join(os.homedir(), ".config", "configstore", "firebase-tools.json"), "utf8")
);
const token = cfg.tokens.access_token;

async function api(url, opts = {}) {
  const r = await fetch(url, {
    ...opts,
    headers: {
      Authorization: "Bearer " + token,
      "Content-Type": "application/json",
      ...(opts.headers || {}),
    },
  });
  const text = await r.text();
  let data;
  try { data = JSON.parse(text); } catch { data = text; }
  return { status: r.status, data };
}

async function main() {
  // Rename project so it sorts to the TOP of Play Console lists
  // Note: projectId stays lumina-sudoku-80585, only display name changes
  const patch = await api(
    "https://cloudresourcemanager.googleapis.com/v1/projects/lumina-sudoku-80585?updateMask=name",
    {
      method: "PATCH",
      body: JSON.stringify({ name: "AAA Lumina Sudoku Firebase" }),
    }
  );
  console.log("rename", patch.status, JSON.stringify(patch.data).slice(0, 400));

  // Verify
  const get = await api("https://cloudresourcemanager.googleapis.com/v1/projects/lumina-sudoku-80585");
  console.log("after", get.data.name, get.data.projectId, get.data.projectNumber);

  // Ensure OAuth branding / consent - try search console APIs
  // Enable Identity Toolkit etc already there via Firebase

  // Open helpful: try to get play developer account link status via Firebase
  const integ = await api(
    "https://firebase.googleapis.com/v1beta1/projects/lumina-sudoku-80585/integrations"
  );
  console.log("integrations", integ.status, JSON.stringify(integ.data).slice(0, 600));
}
main().catch(console.error);
