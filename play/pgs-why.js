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
  return { status: r.status, data, text };
}

async function main() {
  for (const id of ["lumina-sudoku-80585", "app-f2219"]) {
    console.log("\n========", id);
    const p = await api("https://cloudresourcemanager.googleapis.com/v3/projects/" + id);
    console.log("project", p.status, JSON.stringify(p.data, null, 2).slice(0, 800));

    // ancestry
    const a = await api(
      "https://cloudresourcemanager.googleapis.com/v1/projects/" + id + ":getAncestry",
      { method: "POST", body: "{}" }
    );
    console.log("ancestry", a.status, JSON.stringify(a.data));

    // billing
    const b = await api(
      "https://cloudbilling.googleapis.com/v1/projects/" + id + "/billingInfo"
    );
    console.log("billing", b.status, JSON.stringify(b.data).slice(0, 300));

    // enabled services count / key services
    const s = await api(
      "https://serviceusage.googleapis.com/v1/projects/" + id + "/services?filter=state:ENABLED&pageSize=200"
    );
    const names = (s.data.services || []).map((x) => (x.config && x.config.name) || x.name);
    console.log("enabled count", names.length);
    console.log(
      "key",
      names.filter((n) => /game|play|oauth|identity|firebase|android/i.test(n || "")).join("\n  ")
    );
  }

  // List ALL projects with display names - what Play might show
  const list = await api("https://cloudresourcemanager.googleapis.com/v3/projects?pageSize=100");
  console.log("\nAll projects v3:");
  for (const p of list.data.projects || []) {
    console.log("-", p.displayName || p.name, "|", p.projectId, "| parent:", p.parent);
  }
}
main().catch(console.error);
