# Botgdl

A Mineflayer Minecraft bot hosted as a Render Web Service. The HTTP service serves only a blank white page.

## Render deployment

Create a Web Service from this repository:

- Runtime: Node
- Build command: `npm install`
- Start command: `npm start`
- Health check path: `/`

## Environment variables

Set these in Render → your service → Environment:

- `MC_HOST` = `5.9.41.143`
- `MC_PORT` = `34606`
- `BOT_NAME` = `Botgdl`
- `BOT_PASSWORD` = a password you choose for Botgdl (keep it secret; do not commit it to GitHub)

Optional: `MC_VERSION` = the exact Minecraft protocol version if automatic version detection does not work.

## Startup behavior

After joining, the bot tries AuthMe commands in this order:

1. `/register <password> <password>`
2. `/login <password>`

This handles both a new AuthMe account and an account that was already registered. It then sends:

1. `/mv tp test`
2. `/tp 93.71 -61 45.32`
3. `/gamemode creative`

The bot attempts to jump once per second and reconnects 10 seconds after disconnecting.

The server must be reachable from Render, allow the Botgdl username, use a compatible offline-mode setup for this configuration, and grant the bot permission to run the requested commands. AuthMe must be installed for register/login to work. The password must be set as the Render environment variable `BOT_PASSWORD`.
