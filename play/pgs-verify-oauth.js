const fs = require("fs");
const path = require("path");
const os = require("os");
const cfg = JSON.parse(fs.readFileSync(path.join(os.homedir(), ".config", "configstore", "firebase-tools.json"), "utf8"));
const token = cfg.tokens.access_token;
const APP = "1:249082079951:android:5eb5a572c99233815325ba";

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
  const cfgOut = await api(
    `https://firebase.googleapis.com/v1beta1/projects/app-f2219/androidApps/${encodeURIComponent(APP)}/config`
  );
  const decoded = Buffer.from(cfgOut.data.configFileContents, "base64").toString("utf8");
  const j = JSON.parse(decoded);
  console.log("oauth_clients on app-f2219:");
  for (const c of j.client || []) {
    for (const o of c.oauth_client || []) {
      console.log(" type", o.client_type, "id", o.client_id, "hash", o.android_info?.certificate_hash || "-");
    }
  }
  fs.writeFileSync("google-services-app-f2219-pingpong.json", decoded);

  // Re-add SHA to Sudoku for Firebase Auth (may fail if clients already bound to app-f2219)
  const SUDOKU_APP = "1:938352188782:android:ded34a35f7a8fa5363357f";
  const SHA1S = [
    "a70b27a7d31c69f8736e116b8d9fde3e0e04327b",
    "0d387ec664decef8eccc5ccf5b06b533ab66d173",
    "189e89763928fedb4ab2ec395006455d94df3998",
  ];
  console.log("\nRe-add SHA to Sudoku Firebase (for Auth):");
  for (const hash of SHA1S) {
    const add = await api(
      `https://firebase.googleapis.com/v1beta1/projects/lumina-sudoku-80585/androidApps/${encodeURIComponent(SUDOKU_APP)}/sha`,
      { method: "POST", body: JSON.stringify({ shaHash: hash, certType: "SHA_1" }) }
    );
    console.log(hash.slice(0, 12), add.status, add.data?.error?.message || "ok");
  }
}
main().catch(console.error);
