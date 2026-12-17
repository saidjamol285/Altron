// Runs the server against a fake Gemini: node test.js
const http = require("http"), { spawn } = require("child_process"), assert = require("assert");
const out = { reply: "Salom!", action: "none", target: "" };
const fake = http.createServer((q, s) => s.end(JSON.stringify({ candidates: [{ content: { parts: [{ text: JSON.stringify(out) }] } }] })));
fake.listen(8791, () => {
  const token = "test-token-1234567890";
  const srv = spawn("node", [__dirname + "/server.js"], { env: { ...process.env, GEMINI_API_KEY: "x", APP_TOKEN: token, PORT: 8792, GEMINI_BASE: "http://127.0.0.1:8791" } });
  srv.stdout.once("data", async () => {
    const post = (t, body) => fetch("http://127.0.0.1:8792/chat", { method: "POST", headers: { Authorization: "Bearer " + t }, body: JSON.stringify(body) });
    try {
      assert.strictEqual((await post("wrong", { message: "a" })).status, 401);
      assert.strictEqual((await post(token, {})).status, 400);
      assert.deepStrictEqual(await (await post(token, { message: "Salom" })).json(), out);
      console.log("PASS: auth, validation, reply");
    } catch (e) { console.error(e); process.exitCode = 1; }
    srv.kill(); fake.close();
  });
});
