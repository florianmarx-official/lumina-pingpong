const fs = require("fs");
const path = require("path");
const os = require("os");
const cfg = JSON.parse(fs.readFileSync(path.join(os.homedir(), ".config", "configstore", "firebase-tools.json"), "utf8"));
const token = cfg.tokens.access_token;

async function api(url, opts = {}) {
  const r = await fetch(url, {
    ...opts,
    headers: { Authorization: "Bearer " + token, "Content-Type": "application/json", ...(opts.headers || {}) },
  });
  const text = await r.text();
  let data; try { data = JSON.parse(text); } catch { data = text; }
  return { status: r.status, data };
}

async function main() {
  // List android apps on app-f2219
  const apps = await api("https://firebase.googleapis.com/v1beta1/projects/app-f2219/androidApps");
  console.log("app-f2219 android apps", apps.status, JSON.stringify(apps.data, null, 2).slice(0, 1500));

  // Also list oauth clients via Google Analytics? 
  // Try identity toolkit getProjectConfig
  for (const pid of ["lumina-sudoku-80585", "app-f2219"]) {
    const c = await api(`https://identitytoolkit.googleapis.com/admin/v2/projects/${pid}/config`);
    console.log("\nidentity config", pid, c.status, JSON.stringify(c.data).slice(0, 400));
  }
}
main().catch(console.error);
