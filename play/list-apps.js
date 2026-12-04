const { google } = require("googleapis");
const path = require("path");
(async () => {
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  // Try known packages
  for (const p of ["com.luminasudoku.app", "com.example.pingpong", "com.luminapingpong.app", "com.pingpong.app"]) {
    try {
      const edit = await play.edits.insert({ packageName: p, requestBody: {} });
      console.log("EXISTS", p, "edit", edit.data.id);
      await play.edits.delete({ packageName: p, editId: edit.data.id });
    } catch (e) {
      console.log("NO", p, e.message?.slice(0, 80));
    }
  }
})();
