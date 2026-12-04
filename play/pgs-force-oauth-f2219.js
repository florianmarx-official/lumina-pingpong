const fs = require("fs");
const path = require("path");
const os = require("os");
const cfg = JSON.parse(fs.readFileSync(path.join(os.homedir(), ".config", "configstore", "firebase-tools.json"), "utf8"));
const token = cfg.tokens.access_token;

const SUDOKU = "lumina-sudoku-80585";
const SUDOKU_APP = "1:938352188782:android:ded34a35f7a8fa5363357f";
const F2219 = "app-f2219";
const F2219_APP = "1:249082079951:android:5eb5a572c99233815325ba";
const SHA1S = [
  "a70b27a7d31c69f8736e116b8d9fde3e0e04327b",
  "0d387ec664decef8eccc5ccf5b06b533ab66d173",
  "189e89763928fedb4ab2ec395006455d94df3998",
];
const SHA256 = "f7f56b3ec0e9b061d4b1a876b780e25c4c37f5596f5c1f96d9535b3200c35abb";

async function api(url, opts = {}) {
  const r = await fetch(url, {
    ...opts,
    headers: { Authorization: "Bearer " + token, "Content-Type": "application/json", ...(opts.headers || {}) },
  });
  const text = await r.text();
  let data; try { data = JSON.parse(text); } catch { data = text; }
  return { status: r.status, data };
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function deleteAllSha(project, appId) {
  const list = await api(`https://firebase.googleapis.com/v1beta1/projects/${project}/androidApps/${encodeURIComponent(appId)}/sha`);
  for (const c of list.data.certificates || []) {
    const del = await api(`https://firebase.googleapis.com/v1beta1/${c.name}`, { method: "DELETE" });
    console.log("DEL", project, c.shaHash.slice(0, 10), del.status);
  }
}

async function addShas(project, appId) {
  for (const hash of SHA1S) {
    const add = await api(
      `https://firebase.googleapis.com/v1beta1/projects/${project}/androidApps/${encodeURIComponent(appId)}/sha`,
      { method: "POST", body: JSON.stringify({ shaHash: hash, certType: "SHA_1" }) }
    );
    console.log("ADD SHA1", project, hash.slice(0, 10), add.status, add.data?.error?.message || "ok");
  }
  const add256 = await api(
    `https://firebase.googleapis.com/v1beta1/projects/${project}/androidApps/${encodeURIComponent(appId)}/sha`,
    { method: "POST", body: JSON.stringify({ shaHash: SHA256, certType: "SHA_256" }) }
  );
  console.log("ADD SHA256", project, add256.status, add256.data?.error?.message || "ok");
}

async function showOauth(project, appId) {
  const cfgOut = await api(
    `https://firebase.googleapis.com/v1beta1/projects/${project}/androidApps/${encodeURIComponent(appId)}/config`
  );
  if (!cfgOut.data?.configFileContents) {
    console.log(project, "no config", cfgOut.status);
    return;
  }
  const j = JSON.parse(Buffer.from(cfgOut.data.configFileContents, "base64").toString("utf8"));
  const clients = [];
  for (const c of j.client || []) {
    if (c.client_info?.android_client_info?.package_name !== "com.luminapingpong.app") continue;
    for (const o of c.oauth_client || []) {
      clients.push(o);
      console.log(project, "type", o.client_type, o.client_id, o.android_info?.certificate_hash || "");
    }
  }
  return clients;
}

async function main() {
  console.log("=== Clear SHA from BOTH projects ===");
  await deleteAllSha(SUDOKU, SUDOKU_APP);
  await deleteAllSha(F2219, F2219_APP);
  console.log("Waiting 10s for Google to free package+SHA...");
  await sleep(10000);

  console.log("\n=== Add SHA only to app-f2219 ===");
  await addShas(F2219, F2219_APP);

  console.log("\n=== Wait and poll for Android OAuth clients (up to ~90s) ===");
  for (let i = 0; i < 12; i++) {
    await sleep(8000);
    console.log("\n-- poll", i + 1);
    const clients = await showOauth(F2219, F2219_APP);
    const android = (clients || []).filter((c) => c.client_type === 1);
    if (android.length >= 1) {
      console.log("SUCCESS: Android OAuth clients present:", android.length);
      // write config
      const cfgOut = await api(
        `https://firebase.googleapis.com/v1beta1/projects/${F2219}/androidApps/${encodeURIComponent(F2219_APP)}/config`
      );
      fs.writeFileSync(
        "google-services-app-f2219-pingpong.json",
        Buffer.from(cfgOut.data.configFileContents, "base64").toString("utf8")
      );
      break;
    }
  }
  console.log("\n=== Sudoku OAuth (should have no pingpong android clients ideally) ===");
  await showOauth(SUDOKU, SUDOKU_APP);
}
main().catch(console.error);
