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
  return { status: r.status, data, text: text.slice(0, 400) };
}

async function main() {
  // Try Cloud Resource Manager / Service Usage isn't helpful
  // Try Google API for client registration - clientauthconfig
  const attempts = [
    ["GET brands", "https://clientauthconfig.googleapis.com/v1/projects/249082079951/brands"],
    ["GET brands str", "https://clientauthconfig.googleapis.com/v1/projects/app-f2219/brands"],
    ["GET clients", "https://clientauthconfig.googleapis.com/v1/projects/249082079951/brands/-/identitytoolkitClients"],
    // Google Auth Platform
    ["GET authplatform", "https://serviceusage.googleapis.com/v1/projects/app-f2219/services/oauth2.googleapis.com"],
  ];
  for (const [n, u] of attempts) {
    const r = await api(u);
    console.log(n, r.status, r.text.slice(0, 200));
  }

  // Create brand for IAP-style (sometimes used)
  await api("https://serviceusage.googleapis.com/v1/projects/app-f2219/services/iap.googleapis.com:enable", {
    method: "POST", body: "{}",
  });
  
  // List existing oauth via Firebase again for f2219 after time
  const APP = "1:249082079951:android:5eb5a572c99233815325ba";
  // ensure SHA still there
  const sha = await api(`https://firebase.googleapis.com/v1beta1/projects/app-f2219/androidApps/${encodeURIComponent(APP)}/sha`);
  console.log("f2219 sha", JSON.stringify(sha.data));
}
main().catch(console.error);
