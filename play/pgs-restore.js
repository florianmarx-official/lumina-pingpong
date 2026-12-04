const fs = require("fs");
const path = require("path");
const os = require("os");
const cfg = JSON.parse(fs.readFileSync(path.join(os.homedir(), ".config", "configstore", "firebase-tools.json"), "utf8"));
const token = cfg.tokens.access_token;

const SUDOKU = "lumina-sudoku-80585";
const SUDOKU_APP = "1:938352188782:android:ded34a35f7a8fa5363357f";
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

async function main() {
  // Restore Sudoku SHAs so Google Login works again
  console.log("=== Restore SHA on Sudoku (Auth) ===");
  for (const hash of SHA1S) {
    const add = await api(
      `https://firebase.googleapis.com/v1beta1/projects/${SUDOKU}/androidApps/${encodeURIComponent(SUDOKU_APP)}/sha`,
      { method: "POST", body: JSON.stringify({ shaHash: hash, certType: "SHA_1" }) }
    );
    console.log("SHA1", hash.slice(0, 12), add.status, add.data?.error?.message || "ok");
  }
  await api(
    `https://firebase.googleapis.com/v1beta1/projects/${SUDOKU}/androidApps/${encodeURIComponent(SUDOKU_APP)}/sha`,
    { method: "POST", body: JSON.stringify({ shaHash: SHA256, certType: "SHA_256" }) }
  );

  await new Promise((r) => setTimeout(r, 5000));
  const cfgOut = await api(
    `https://firebase.googleapis.com/v1beta1/projects/${SUDOKU}/androidApps/${encodeURIComponent(SUDOKU_APP)}/config`
  );
  const j = JSON.parse(Buffer.from(cfgOut.data.configFileContents, "base64").toString("utf8"));
  for (const c of j.client || []) {
    if (c.client_info?.android_client_info?.package_name !== "com.luminapingpong.app") continue;
    for (const o of c.oauth_client || []) {
      console.log("Sudoku oauth", o.client_type, o.client_id, o.android_info?.certificate_hash || "");
    }
  }

  // Try OAuth consent / branding APIs for app-f2219
  console.log("\n=== Try set OAuth brand on app-f2219 ===");
  // IAP getBrand
  let r = await api("https://iap.googleapis.com/v1/projects/app-f2219/brands");
  console.log("iap brands", r.status, JSON.stringify(r.data).slice(0, 300));

  // Google Auth Platform - oauth2 client create via cloud
  // https://developers.google.com/identity/protocols/oauth2/resources/client-registration
}
main().catch(console.error);
