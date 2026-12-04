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

async function showConfig(label, project, appId) {
  const sha = await api(`https://firebase.googleapis.com/v1beta1/projects/${project}/androidApps/${encodeURIComponent(appId)}/sha`);
  console.log("\n==", label, "SHA count", (sha.data.certificates || []).length);
  const cfgOut = await api(`https://firebase.googleapis.com/v1beta1/projects/${project}/androidApps/${encodeURIComponent(appId)}/config`);
  if (!cfgOut.data?.configFileContents) {
    console.log("no config", cfgOut.status, JSON.stringify(cfgOut.data).slice(0, 200));
    return;
  }
  const j = JSON.parse(Buffer.from(cfgOut.data.configFileContents, "base64").toString("utf8"));
  for (const c of j.client || []) {
    console.log("package", c.client_info?.android_client_info?.package_name);
    for (const o of c.oauth_client || []) {
      console.log("  oauth type", o.client_type, o.client_id, o.android_info?.certificate_hash || "");
    }
  }
}

async function main() {
  await showConfig("SUDOKU", "lumina-sudoku-80585", "1:938352188782:android:ded34a35f7a8fa5363357f");
  await showConfig("APP-F2219", "app-f2219", "1:249082079951:android:5eb5a572c99233815325ba");
}
main().catch(console.error);
