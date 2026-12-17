// Node 18+, no dependencies
const http = require("http"), crypto = require("crypto");
const { GEMINI_API_KEY: KEY, APP_TOKEN: TOKEN, GEMINI_MODEL: MODEL = "gemini-3.8-flash", PORT = 8080,
  GEMINI_BASE: BASE = "https://generativelanguage.googleapis.com/v1beta" } = process.env;
if (!KEY || !TOKEN || TOKEN.length < 16) { console.error("Set GEMINI_API_KEY and APP_TOKEN (16+ chars)"); process.exit(1); }

const SYSTEM = "Sen ALTRON, o‘zbek tilidagi yordamchisan. Doim lotin yozuvidagi o‘zbek tilida qisqa javob ber. " +
  "Foydalanuvchi ilova ochishni so‘rasa action=open_app, target=ilova nomi; aks holda action=none. " +
  "Qo‘ng‘iroq, SMS, budilnik va eslatma hali yo‘q: bajardim dema.";
const S = { type: "STRING" };
const schema = { type: "OBJECT", required: ["reply", "action", "target"],
  properties: { reply: S, action: { type: "STRING", enum: ["none", "open_app"] }, target: S } };
const hash = s => crypto.createHash("sha256").update(s).digest();
let hits = 0; setInterval(() => (hits = 0), 60000).unref();

http.createServer((req, res) => {
  const send = (code, body) => { res.writeHead(code, { "Content-Type": "application/json" }); res.end(JSON.stringify(body)); };
  if (req.method !== "POST" || req.url !== "/chat") return send(404, { error: "not found" });
  if (++hits > 30) return send(429, { error: "rate limit" });
  if (!crypto.timingSafeEqual(hash(req.headers.authorization || ""), hash("Bearer " + TOKEN))) return send(401, { error: "unauthorized" });
  const chunks = []; let size = 0;
  req.on("data", d => { size += d.length; if (size > 100000) req.destroy(); else chunks.push(d); });
  req.on("end", async () => {
    try {
      const { message, history = [] } = JSON.parse(Buffer.concat(chunks));
      if (typeof message !== "string" || !message.trim()) return send(400, { error: "message required" });
      const turn = (role, text) => ({ role, parts: [{ text: String(text).slice(0, 4000) }] });
      const body = JSON.stringify({
        systemInstruction: { parts: [{ text: SYSTEM }] },
        contents: [...history.slice(-10).map(h => turn(h.role === "model" ? "model" : "user", h.text)), turn("user", message)],
        generationConfig: { responseMimeType: "application/json", responseSchema: schema } });
      const call = () => fetch(`${BASE}/models/${MODEL}:generateContent`, { method: "POST", body,
        headers: { "x-goog-api-key": KEY, "Content-Type": "application/json" }, signal: AbortSignal.timeout(25000) });
      let r = await call();
      if (r.status === 503) { await new Promise(f => setTimeout(f, 1500)); r = await call(); }
      if (!r.ok) { console.error("Gemini", r.status, await r.text()); return send(502, { error: "gemini " + r.status }); }
      const parts = (await r.json()).candidates[0].content.parts;
      send(200, JSON.parse(parts.filter(p => p.text && !p.thought).map(p => p.text).join("")));
    } catch (e) { console.error(e.message); send(502, { error: "request failed" }); }
  });
}).listen(PORT, () => console.log("ALTRON backend on " + PORT));
