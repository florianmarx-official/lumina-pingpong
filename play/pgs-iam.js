const fs = require("fs");
const path = require("path");
const os = require("os");
const { google } = require("googleapis");

const cfg = JSON.parse(
  fs.readFileSync(path.join(os.homedir(), ".config", "configstore", "firebase-tools.json"), "utf8")
);
const token = cfg.tokens.access_token;
const refresh = cfg.tokens.refresh_token;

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
  // List all cloud projects
  const projs = await api("https://cloudresourcemanager.googleapis.com/v1/projects");
  console.log("CRM status", projs.status);
  if (projs.data.projects) {
    for (const p of projs.data.projects) {
      console.log("-", p.projectId, "|", p.name, "|", p.projectNumber, "|", p.lifecycleState);
    }
  } else {
    console.log(JSON.stringify(projs.data).slice(0, 800));
  }

  // Get specific projects
  for (const id of ["lumina-sudoku-80585", "app-f2219"]) {
    const g = await api("https://cloudresourcemanager.googleapis.com/v1/projects/" + id);
    console.log("\nGET", id, g.status, JSON.stringify(g.data).slice(0, 400));
    const iam = await api("https://cloudresourcemanager.googleapis.com/v1/projects/" + id + ":getIamPolicy", {
      method: "POST",
      body: "{}",
    });
    console.log("IAM", id, iam.status);
    if (iam.data.bindings) {
      for (const b of iam.data.bindings) {
        const members = (b.members || []).filter((m) => /florian|owner|editor/i.test(m) || b.role.includes("owner"));
        if (b.role.includes("owner") || b.role.includes("editor") || /florian/i.test(JSON.stringify(b.members))) {
          console.log(" ", b.role, (b.members || []).join(", "));
        }
      }
    } else {
      console.log(JSON.stringify(iam.data).slice(0, 300));
    }
  }

  // Enable more APIs on sudoku
  for (const svc of [
    "games.googleapis.com",
    "playcustomapp.googleapis.com",
    "androidpublisher.googleapis.com",
    "gamesConfiguration.googleapis.com",
    "iam.googleapis.com",
    "cloudresourcemanager.googleapis.com",
  ]) {
    const e = await api(
      `https://serviceusage.googleapis.com/v1/projects/lumina-sudoku-80585/services/${svc}:enable`,
      { method: "POST", body: "{}" }
    );
    console.log("enable", svc, e.status, e.data?.error?.message || e.data?.name || "ok");
  }

  // OAuth clients - try list via Google API (not public for all)
  // Firebase management
  const fb = await api("https://firebase.googleapis.com/v1beta1/projects/lumina-sudoku-80585");
  console.log("\nFirebase project", fb.status, JSON.stringify(fb.data).slice(0, 500));

  const apps = await api("https://firebase.googleapis.com/v1beta1/projects/lumina-sudoku-80585/androidApps");
  console.log("Android apps", apps.status);
  if (apps.data.apps) {
    for (const a of apps.data.apps) {
      console.log(" app", a.appId, a.packageName, a.displayName);
    }
  }
}
main().catch((e) => console.error(e));
