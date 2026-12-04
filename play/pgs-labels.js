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
  // Add firebase label if missing - app-f2219 has labels.firebase=enabled
  // Sudoku v3 didn't show labels in earlier get - add them
  const patch = await api(
    "https://cloudresourcemanager.googleapis.com/v3/projects/lumina-sudoku-80585?updateMask=labels",
    {
      method: "PATCH",
      body: JSON.stringify({
        labels: {
          firebase: "enabled",
          "firebase-core": "enabled",
          goog_play: "enabled",
        },
      }),
    }
  );
  console.log("labels patch", patch.status, JSON.stringify(patch.data).slice(0, 500));

  // Enable Google Play Developer API more thoroughly  
  for (const svc of [
    "androidpublisher.googleapis.com",
    "games.googleapis.com",
    "playdeveloperreporting.googleapis.com",
    "playintegrity.googleapis.com",
  ]) {
    const e = await api(
      `https://serviceusage.googleapis.com/v1/projects/lumina-sudoku-80585/services/${svc}:enable`,
      { method: "POST", body: "{}" }
    );
    console.log("enable", svc, e.status, e.data?.error?.message || "ok");
  }

  // Search projects by filter
  const search = await api(
    "https://cloudresourcemanager.googleapis.com/v3/projects:search?query=id:lumina-sudoku-80585"
  );
  console.log("search", search.status, JSON.stringify(search.data).slice(0, 600));

  const search2 = await api(
    "https://cloudresourcemanager.googleapis.com/v3/projects:search?query=displayName:AAA"
  );
  console.log("search AAA", search2.status, JSON.stringify(search2.data).slice(0, 600));
}
main().catch(console.error);
