# CloudBridge

A lightweight Bukkit/Purpur plugin that filters McServerHost promotional announcements from outgoing system-chat packets.

## Requirements

- Purpur 1.21.11
- Java 21 or newer
- ProtocolLib 5.5.0 development build (1.21.11 support)

## Build

Run:

```bash
mvn clean package
```

The plugin jar is created at:

```
target/CloudBridge.jar
```

## Install

1. Install ProtocolLib on the server.
2. Put `CloudBridge.jar` in the server's `plugins` folder.
3. Restart the server.
4. Edit `plugins/CloudBridge/config.yml` if you want to change the filtered phrases.

## Configuration

`blocked-phrases` contains case-insensitive text fragments. Any outgoing system-chat message containing one of them is cancelled for the recipient.

After changing the configuration, run:

```
/cloudbridge reload
```

The command requires `cloudbridge.admin` (operators by default).

## Notes

CloudBridge filters the outgoing system-chat packet type. It does not remove messages from server logs or change the hosting provider's service configuration.
