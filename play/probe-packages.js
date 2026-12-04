const { google } = require("googleapis");
const path = require("path");
const fs = require("fs");
(async () => {
  const key = require("./play-service-account.json");
  console.log("service_account:", key.client_email);
  console.log("project_id:", key.project_id);
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const candidates = [
    "com.luminapingpong.app",
    "com.lumina.pingpong",
    "com.luminapingpong",
    "com.example.pingpong",
    "com.luminasudoku.app",
  ];
  for (const p of candidates) {
    try {
      const edit = await play.edits.insert({ packageName: p, requestBody: {} });
      console.log("OK", p, "editId=", edit.data.id);
      await play.edits.delete({ packageName: p, editId: edit.data.id }).catch(()=>{});
    } catch (e) {
      const m = e.message || "";
      const reason = e.response?.data?.error?.errors?.[0]?.reason || e.response?.data?.error?.status || "";
      console.log("FAIL", p, "->", m.slice(0, 100), reason);
    }
  }
})();
