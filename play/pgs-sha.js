const fs = require("fs");
const path = require("path");
const os = require("os");

const cfg = JSON.parse(
  fs.readFileSync(path.join(os.homedir(), ".config", "configstore", "firebase-tools.json"), "utf8")
);
const token = cfg.tokens.access_token;
const APP = "1:938352188782:android:ded34a35f7a8fa5363357f"; // PingPong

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
  // List SHA certificates for PingPong app
  const sha = await api(
    `https://firebase.googleapis.com/v1beta1/projects/lumina-sudoku-80585/androidApps/${encodeURIComponent(APP)}/sha`
  );
  console.log("SHA certs", sha.status, JSON.stringify(sha.data, null, 2));

  // Try clientauthconfig brands for sudoku project number
  for (const proj of ["938352188782", "249082079951", "lumina-sudoku-80585", "app-f2219"]) {
    const u = `https://clientauthconfig.googleapis.com/v1/projects/${proj}/brands`;
    const b = await api(u);
    console.log("brands", proj, b.status, JSON.stringify(b.data).slice(0, 250));
  }

  // List OAuth clients via cloud console internal? 
  // Try: https://oauth2.googleapis.com/v1/...
}
main().catch(console.error);
