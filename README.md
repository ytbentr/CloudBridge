# Botgdl

A Mineflayer Minecraft bot hosted as a Render Web Service. The HTTP service serves only a blank white page.

## Render deployment

Create a Render Web Service from this repository. Render can use the included `render.yaml`.

- Build command: `npm install`
- Start command: `npm start`

## Bot configuration

Defaults are already filled in:

- Minecraft host: `5.9.41.143`
- Minecraft port: `34606`
- Username: `Botgdl`
- Authentication: offline

Optional environment variables: `MC_HOST`, `MC_PORT`, `BOT_NAME`, and `MC_VERSION`.

After joining, the bot sends these commands in order:

1. `/mv tp test`
2. `/tp 93.71 -61 45.32`
3. `/gamemode creative`

The bot attempts to jump once per second and reconnects 10 seconds after disconnecting.

The Minecraft server must be online, reachable from Render, and configured to allow the Botgdl username and the requested commands. If the server is in online-mode, offline authentication will not work; configure a compatible authentication method before deployment.
