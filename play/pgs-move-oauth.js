const fs = require("fs");
const path = require("path");
const os = require("os");

const cfg = JSON.parse(
  fs.readFileSync(path.join(os.homedir(), ".config", "configstore", "firebase-tools.json"), "utf8")
);
const token = cfg.tokens.access_token;

const SUDOKU = "lumina-sudoku-80585";
const PINGPONG_CLOUD = "app-f2219";
const PP_APP = "1:938352188782:android:ded34a35f7a8fa5363357f";

const SHA1S = [
  "a70b27a7d31c69f8736e116b8d9fde3e0e04327b", // Play App Signing
  "0d387ec664decef8eccc5ccf5b06b533ab66d173", // Upload key
  "189e89763928fedb4ab2ec395006455d94df3998", // Debug
];
const SHA256 = "f7f56b3ec0e9b061d4b1a876b780e25c4c37f5596f5c1f96d9535b3200c35abb";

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
  try {
    data = JSON.parse(text);
  } catch {
    data = text;
  }
  return { status: r.status, data };
}

function sleep(ms) {
  return new Promise((r) => setTimeout(r, ms));
}

async function main() {
  console.log("=== 1) List SHA on Sudoku PingPong app ===");
  const list = await api(
    `https://firebase.googleapis.com/v1beta1/projects/${SUDOKU}/androidApps/${encodeURIComponent(PP_APP)}/sha`
  );
  console.log(list.status, JSON.stringify(list.data, null, 2));

  const certs = list.data.certificates || [];
  console.log("\n=== 2) Delete SHA certs from Sudoku (frees package+fingerprint) ===");
  for (const c of certs) {
    const del = await api(
      `https://firebase.googleapis.com/v1beta1/${c.name}`,
      { method: "DELETE" }
    );
    console.log("DELETE", c.shaHash.slice(0, 12), del.status, del.data?.error?.message || "ok");
  }

  await sleep(3000);

  console.log("\n=== 3) Ensure games API on app-f2219 ===");
  for (const svc of ["games.googleapis.com", "gamesmanagement.googleapis.com", "identitytoolkit.googleapis.com"]) {
    const e = await api(
      `https://serviceusage.googleapis.com/v1/projects/${PINGPONG_CLOUD}/services/${svc}:enable`,
      { method: "POST", body: "{}" }
    );
    console.log("enable", svc, e.status, e.data?.error?.message || "ok");
  }

  console.log("\n=== 4) Create Android app on app-f2219 ===");
  let create = await api(
    `https://firebase.googleapis.com/v1beta1/projects/${PINGPONG_CLOUD}/androidApps`,
    {
      method: "POST",
      body: JSON.stringify({
        packageName: "com.luminapingpong.app",
        displayName: "Lumina PingPong",
      }),
    }
  );
  console.log("create app", create.status, JSON.stringify(create.data).slice(0, 600));

  // Operation may be async
  let appName = create.data?.name; // operations/...
  let appId = create.data?.appId;
  if (create.data?.name && create.data.name.includes("operations")) {
    for (let i = 0; i < 15; i++) {
      await sleep(2000);
      const op = await api(`https://firebase.googleapis.com/v1beta1/${create.data.name}`);
      console.log("op poll", op.status, op.data?.done, JSON.stringify(op.data).slice(0, 300));
      if (op.data?.done) {
        appId = op.data.response?.appId;
        appName = op.data.response?.name;
        break;
      }
    }
  } else if (create.data?.name && create.data.name.includes("androidApps")) {
    appName = create.data.name;
    appId = create.data.appId;
  }

  // If already exists, list apps
  if (!appId || create.status >= 400) {
    const apps = await api(
      `https://firebase.googleapis.com/v1beta1/projects/${PINGPONG_CLOUD}/androidApps`
    );
    console.log("list apps", apps.status, JSON.stringify(apps.data, null, 2));
    const found = (apps.data.apps || []).find((a) => a.packageName === "com.luminapingpong.app");
    if (found) {
      appId = found.appId;
      appName = found.name;
      console.log("using existing", appId, appName);
    }
  }

  if (!appId) {
    // Try get from name format
    const apps2 = await api(
      `https://firebase.googleapis.com/v1beta1/projects/${PINGPONG_CLOUD}/androidApps`
    );
    console.log("apps retry", JSON.stringify(apps2.data, null, 2));
    const found = (apps2.data.apps || []).find((a) => a.packageName === "com.luminapingpong.app");
    if (found) {
      appId = found.appId;
      appName = found.name;
    }
  }

  if (!appId) {
    console.error("FAILED: no appId on app-f2219");
    process.exit(1);
  }
  console.log("Android appId", appId, "name", appName);

  console.log("\n=== 5) Add SHA fingerprints to app-f2219 ===");
  for (const hash of SHA1S) {
    const add = await api(
      `https://firebase.googleapis.com/v1beta1/projects/${PINGPONG_CLOUD}/androidApps/${encodeURIComponent(appId)}/sha`,
      {
        method: "POST",
        body: JSON.stringify({ shaHash: hash, certType: "SHA_1" }),
      }
    );
    console.log("SHA1", hash.slice(0, 12), add.status, add.data?.error?.message || add.data?.name || "ok");
  }
  const add256 = await api(
    `https://firebase.googleapis.com/v1beta1/projects/${PINGPONG_CLOUD}/androidApps/${encodeURIComponent(appId)}/sha`,
    {
      method: "POST",
      body: JSON.stringify({ shaHash: SHA256, certType: "SHA_256" }),
    }
  );
  console.log("SHA256", add256.status, add256.data?.error?.message || "ok");

  await sleep(2000);
  const finalSha = await api(
    `https://firebase.googleapis.com/v1beta1/projects/${PINGPONG_CLOUD}/androidApps/${encodeURIComponent(appId)}/sha`
  );
  console.log("\n=== Final SHA on app-f2219 ===");
  console.log(JSON.stringify(finalSha.data, null, 2));

  // Get config / oauth info
  const cfgOut = await api(
    `https://firebase.googleapis.com/v1beta1/projects/${PINGPONG_CLOUD}/androidApps/${encodeURIComponent(appId)}/config`
  );
  console.log("\n=== config status", cfgOut.status);
  if (typeof cfgOut.data?.configFileContents === "string") {
    const decoded = Buffer.from(cfgOut.data.configFileContents, "base64").toString("utf8");
    console.log(decoded.slice(0, 1200));
    fs.writeFileSync(path.join(__dirname, "google-services-app-f2219-pingpong.json"), decoded);
    console.log("wrote google-services-app-f2219-pingpong.json");
  }

  console.log("\nDONE. Use Play Console: Lumina PingPong (app-f2219) → Anmeldedaten → OAuth-Clients aktualisieren");
}
main().catch((e) => {
  console.error(e);
  process.exit(1);
});
