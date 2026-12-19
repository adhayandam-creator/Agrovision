import fs from "fs";
import http from "node:http";
import https from "node:https";
import path from "path";
import express from "express";
import QRCode from "qrcode";
import makeWASocket, {
  DisconnectReason,
  fetchLatestBaileysVersion,
  useMultiFileAuthState,
} from "@whiskeysockets/baileys";

const PORT = Number(process.env.WA_BRIDGE_PORT || 8005);
const BACKEND_URL = process.env.AGROVISION_BACKEND_URL || "http://127.0.0.1:8000";
const FIXED_SENDER_PHONE = process.env.FIXED_SENDER_PHONE || "9046249846";
const AUTH_DIR = path.resolve("./auth_info");

const quietLogger = {
  level: "error",
  child() {
    return quietLogger;
  },
  trace() {},
  debug() {},
  info() {},
  warn() {},
  error(...args) {
    console.error("[WA-Bridge]", ...args);
  },
};

let sock = null;
let connecting = false;
let reconnectTimer = null;
const recentMsgIds = new Set();

const state = {
  status: "starting",
  fixedSenderPhone: FIXED_SENDER_PHONE,
  qrDataUrl: null,
  pairingCode: null,
  connectedJid: null,
  connectedPhone: null,
  lastError: null,
  updatedAt: new Date().toISOString(),
};

function updateState(patch) {
  Object.assign(state, patch, { updatedAt: new Date().toISOString() });
}

function normalizePhoneDigits(raw) {
  const digits = String(raw || "").replace(/[^\d]/g, "");
  if (!digits) return "";
  if (digits.length === 10) return `91${digits}`;
  return digits;
}

function extractText(message) {
  if (!message) return "";
  return (
    message.conversation ||
    message.extendedTextMessage?.text ||
    message.imageMessage?.caption ||
    message.videoMessage?.caption ||
    message.buttonsResponseMessage?.selectedDisplayText ||
    message.listResponseMessage?.title ||
    ""
  ).trim();
}

async function startSocket() {
  if (connecting) return;
  connecting = true;
  if (reconnectTimer) {
    clearTimeout(reconnectTimer);
    reconnectTimer = null;
  }

  try {
    fs.mkdirSync(AUTH_DIR, { recursive: true });
    const { state: authState, saveCreds } = await useMultiFileAuthState(AUTH_DIR);
    let version;
    try {
      const latest = await fetchLatestBaileysVersion();
      version = latest?.version;
    } catch {
      version = undefined;
    }

    updateState({ status: "connecting", lastError: null });

    const newSock = makeWASocket({
      version,
      auth: authState,
      logger: quietLogger,
      printQRInTerminal: false,
      browser: ["AGROVISION Desktop", "Chrome", "124.0"],
      markOnlineOnConnect: false,
    });
    sock = newSock;

    newSock.ev.on("creds.update", saveCreds);

    newSock.ev.on("connection.update", async (update) => {
      const { connection, lastDisconnect, qr } = update;

      if (qr) {
        try {
          const qrDataUrl = await QRCode.toDataURL(qr, { width: 260, margin: 2 });
          updateState({
            status: "qr",
            qrDataUrl,
            connectedJid: null,
            connectedPhone: null,
            lastError: null,
          });
          console.log("[WA-Bridge] Live QR code generated; awaiting phone scan.");
        } catch (err) {
          updateState({ lastError: `QR encode failed: ${err.message}` });
        }
      }

      if (connection === "open") {
        const jid = newSock.user?.id || "";
        const phoneDigits = jid.split(":")[0].split("@")[0];
        updateState({
          status: "connected",
          qrDataUrl: null,
          connectedJid: jid,
          connectedPhone: phoneDigits,
          lastError: null,
        });
        console.log(`[WA-Bridge] Connected to WhatsApp Multi-Device as +${phoneDigits}`);
      } else if (connection === "close") {
        const code = lastDisconnect?.error?.output?.statusCode;
        const msg = lastDisconnect?.error?.message || `Closed (${code || "unknown"})`;
        const isLoggedOut = code === DisconnectReason.loggedOut;

        sock = null;
        if (isLoggedOut) {
          console.log("[WA-Bridge] Logged out; clearing saved session and restarting QR.");
          try {
            fs.rmSync(AUTH_DIR, { recursive: true, force: true });
          } catch {}
          updateState({
            status: "logged_out",
            qrDataUrl: null,
            connectedJid: null,
            connectedPhone: null,
            lastError: "WhatsApp session logged out. Generating fresh QR...",
          });
          reconnectTimer = setTimeout(() => startSocket(), 1800);
        } else {
          updateState({
            status: "reconnecting",
            lastError: msg,
          });
          reconnectTimer = setTimeout(() => startSocket(), 3500);
        }
      }
    });

    newSock.ev.on("messages.upsert", async ({ messages, type }) => {
      if (type !== "notify" || !Array.isArray(messages)) return;
      for (const msg of messages) {
        if (!msg || !msg.key || msg.key.fromMe) continue;
        const jid = msg.key.remoteJidAlt || msg.key.remoteJid || "";
        if (!jid || jid === "status@broadcast" || jid.endsWith("@g.us")) continue;

        const msgId = msg.key.id;
        if (msgId && recentMsgIds.has(msgId)) continue;
        if (msgId) {
          recentMsgIds.add(msgId);
          if (recentMsgIds.size > 200) {
            const first = recentMsgIds.values().next().value;
            recentMsgIds.delete(first);
          }
        }

        const text = extractText(msg.message);
        if (!text) continue;

        const senderDigits = jid.split("@")[0].split(":")[0].replace(/[^\d]/g, "");
        if (!senderDigits) continue;

        try {
          const targetUrl = new URL(`${BACKEND_URL}/api/notifications/whatsapp/webhook`);
          const payloadStr = JSON.stringify({
            channel: "whatsapp",
            from: senderDigits,
            message: text,
            provider: "local_qr",
          });
          const client = targetUrl.protocol === "https:" ? https : http;
          await new Promise((resolve, reject) => {
            const req = client.request(
              targetUrl,
              {
                method: "POST",
                headers: {
                  "Content-Type": "application/json",
                  "Content-Length": Buffer.byteLength(payloadStr),
                },
              },
              (res) => {
                res.resume();
                resolve(res.statusCode);
              }
            );
            req.on("error", reject);
            req.write(payloadStr);
            req.end();
          });
          console.log(`[WA-Bridge] Forwarded inbound WhatsApp from ${senderDigits} -> FastAPI`);
        } catch (err) {
          console.error("[WA-Bridge] Webhook forward error:", err.message);
        }
      }
    });
  } catch (err) {
    console.error("[WA-Bridge] Socket startup error:", err.message);
    updateState({ status: "error", lastError: err.message });
    reconnectTimer = setTimeout(() => startSocket(), 5000);
  } finally {
    connecting = false;
  }
}

const app = express();
app.use(express.json());
app.use((req, res, next) => {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");
  if (req.method === "OPTIONS") return res.sendStatus(204);
  next();
});

app.get("/status", (req, res) => {
  res.json(state);
});

app.post("/connect", async (req, res) => {
  if (state.status !== "connected" && state.status !== "qr") {
    startSocket();
  }
  res.json(state);
});

app.post("/logout", async (req, res) => {
  try {
    if (sock) {
      await sock.logout().catch(() => {});
      sock = null;
    }
    fs.rmSync(AUTH_DIR, { recursive: true, force: true });
    updateState({
      status: "starting",
      qrDataUrl: null,
      pairingCode: null,
      connectedJid: null,
      connectedPhone: null,
      lastError: null,
    });
    setTimeout(() => startSocket(), 800);
    res.json({ ok: true, message: "Session cleared; fresh QR generating." });
  } catch (err) {
    res.status(500).json({ ok: false, error: err.message });
  }
});

app.post("/pairing-code", async (req, res) => {
  const raw = (req.body && req.body.phone) || FIXED_SENDER_PHONE;
  const targetDigits = normalizePhoneDigits(raw);
  if (!sock) {
    startSocket();
    await new Promise((r) => setTimeout(r, 1500));
  }
  if (state.status === "connected") {
    return res.json({ ok: true, connected: true, connectedPhone: state.connectedPhone });
  }
  if (!sock) {
    return res.status(503).json({ ok: false, error: "WhatsApp socket still initializing; retry in 2s." });
  }
  try {
    const rawCode = await sock.requestPairingCode(targetDigits);
    const formatted = rawCode && rawCode.length === 8 ? `${rawCode.slice(0, 4)}-${rawCode.slice(4)}` : rawCode;
    updateState({ pairingCode: formatted, lastError: null });
    res.json({ ok: true, phone: targetDigits, pairingCode: formatted });
  } catch (err) {
    res.status(400).json({ ok: false, error: err.message });
  }
});

app.post("/send", async (req, res) => {
  const { phone, message } = req.body || {};
  if (!message || !phone) {
    return res.status(400).json({ ok: false, error: "phone and message are required." });
  }
  if (state.status !== "connected" || !sock) {
    return res.status(503).json({
      ok: false,
      status: state.status,
      error: "WhatsApp QR not linked yet. Scan QR code in Alerts Hub first.",
    });
  }

  const normalized = normalizePhoneDigits(phone);
  const jid = `${normalized}@s.whatsapp.net`;
  try {
    const sent = await sock.sendMessage(jid, { text: String(message) });
    res.json({ ok: true, id: sent?.key?.id || null, jid, phone: normalized });
  } catch (err) {
    res.status(500).json({ ok: false, error: err.message });
  }
});

app.listen(PORT, "127.0.0.1", () => {
  console.log(`[WA-Bridge] Listening on http://127.0.0.1:${PORT}`);
  startSocket();
});
