const express = require("express");
const mineflayer = require("mineflayer");

const app = express();
const PORT = Number(process.env.PORT || 10000);

const HOST = process.env.MC_HOST || "asfadfafwqddaadadadadzdadadd.mcsh.gg";
const MC_PORT = Number(process.env.MC_PORT || 34606);
const BOT_NAME = process.env.BOT_NAME || "Botgdl";
const BOT_PASSWORD = process.env.BOT_PASSWORD || "";
const MC_VERSION = process.env.MC_VERSION || false;

const BLANK_PAGE = `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title></title>
  <style>html,body{margin:0;width:100%;height:100%;background:#fff}</style>
</head>
<body></body>
</html>`;

app.get("*", (_req, res) => {
  res.status(200).type("html").send(BLANK_PAGE);
});

app.listen(PORT, "0.0.0.0", () => {
  console.log(`Blank white page listening on port ${PORT}`);
});

let bot;
let reconnectTimer;
let stopping = false;

function startBot() {
  if (stopping) return;

  console.log(`Connecting ${BOT_NAME} to ${HOST}:${MC_PORT}`);

  bot = mineflayer.createBot({
    host: HOST,
    port: MC_PORT,
    username: BOT_NAME,
    auth: "offline",
    version: MC_VERSION
  });

  bot.once("spawn", () => {
    console.log(`${BOT_NAME} joined the server`);

    if (!BOT_PASSWORD) {
      console.error("BOT_PASSWORD is missing. Set it in Render Environment; AuthMe and server commands are skipped.");
    } else {
      // AuthMe: try registering first. If the account already exists,
      // the register attempt is rejected and the following login succeeds.
      setTimeout(() => {
        if (bot && bot.player) bot.chat(`/register ${BOT_PASSWORD} ${BOT_PASSWORD}`);
      }, 1500);

      setTimeout(() => {
        if (bot && bot.player) bot.chat(`/login ${BOT_PASSWORD}`);
      }, 4000);

      const commands = [
        "/mv tp test",
        "/tp 93.71 -61 45.32",
        "/gamemode creative"
      ];

      commands.forEach((command, index) => {
        setTimeout(() => {
          if (bot && bot.player) {
            console.log("Sending command:", command);
            bot.chat(command);
          }
        }, 7000 + 2000 * index);
      });
    }

    const jumpTimer = setInterval(() => {
      if (!bot || !bot.entity) return;
      bot.setControlState("jump", true);
      setTimeout(() => {
        if (bot && bot.entity) bot.setControlState("jump", false);
      }, 250);
    }, 1000);

    bot.once("end", () => clearInterval(jumpTimer));
    bot.once("kicked", () => clearInterval(jumpTimer));
  });

  bot.on("kicked", (reason) => {
    console.log("Bot kicked:", reason);
  });

  bot.on("error", (error) => {
    console.error("Minecraft bot error:", error.message);
  });

  bot.on("end", () => {
    console.log("Bot disconnected; reconnecting in 10 seconds");
    if (!stopping && !reconnectTimer) {
      reconnectTimer = setTimeout(() => {
        reconnectTimer = null;
        startBot();
      }, 10000);
    }
  });
}

process.on("SIGTERM", () => {
  stopping = true;
  if (reconnectTimer) clearTimeout(reconnectTimer);
  if (bot) bot.quit("Service stopping");
  process.exit(0);
});

startBot();
