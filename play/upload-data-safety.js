const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminapingpong.app";
const KEY = path.join(__dirname, "play-service-account.json");
const TEMPLATE = path.join(__dirname, "data_safety_template.csv");
const OUT = path.join(__dirname, "data_safety_filled.csv");

function parseCSV(text) {
  const rows = [];
  let row = [];
  let field = "";
  let inQ = false;
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    const n = text[i + 1];
    if (inQ) {
      if (c === '"' && n === '"') {
        field += '"';
        i++;
      } else if (c === '"') inQ = false;
      else field += c;
    } else {
      if (c === '"') inQ = true;
      else if (c === ",") {
        row.push(field);
        field = "";
      } else if (c === "\n") {
        row.push(field);
        rows.push(row);
        row = [];
        field = "";
      } else if (c !== "\r") field += c;
    }
  }
  if (field.length || row.length) {
    row.push(field);
    rows.push(row);
  }
  return rows;
}

function toCSV(rows) {
  return rows
    .map((r) =>
      r
        .map((cell) => {
          const s = cell == null ? "" : String(cell);
          if (/[",\n\r]/.test(s)) return `"${s.replace(/"/g, '""')}"`;
          return s;
        })
        .join(",")
    )
    .join("\n");
}

async function main() {
  const rows = parseCSV(fs.readFileSync(TEMPLATE, "utf8"));
  for (const r of rows) while (r.length < 5) r.push("");
  const index = new Map();
  for (let i = 1; i < rows.length; i++) {
    index.set(`${rows[i][0] || ""}\t${rows[i][1] || ""}`, i);
    rows[i][2] = "";
  }
  const k = "PSL_DATA_COLLECTION_COLLECTS_PERSONAL_DATA\t";
  if (!index.has(k)) throw new Error("missing collect flag row");
  rows[index.get(k)][2] = "FALSE";
  const csv = toCSV(rows);
  fs.writeFileSync(OUT, csv, "utf8");
  console.log("wrote", OUT);

  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const res = await play.applications.dataSafety({
    packageName: PACKAGE,
    requestBody: { safetyLabels: csv },
  });
  console.log("DATA_SAFETY OK", JSON.stringify(res.data || {}));
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
