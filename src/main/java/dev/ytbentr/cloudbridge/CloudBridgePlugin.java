package dev.ytbentr.cloudbridge;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CloudBridgePlugin extends JavaPlugin {

    private volatile List<String> blockedPhrases = List.of();
    private volatile boolean debugEnabled;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!loadBlockedPhrases()) {
            getLogger().severe("CloudBridge configuration could not be loaded. Filtering is disabled until a valid config is loaded.");
        }

        ProtocolLibrary.getProtocolManager().addPacketListener(
                new PacketAdapter(
                        this,
                        ListenerPriority.NORMAL,
                        PacketType.Play.Server.SYSTEM_CHAT,
                        PacketType.Play.Server.DISGUISED_CHAT
                ) {
                    @Override
                    public void onPacketSending(PacketEvent event) {
                        if (shouldBlock(event)) {
                            event.setCancelled(true);
                        }
                    }
                }
        );

        getLogger().info("CloudBridge enabled. Filtering outgoing system and disguised chat announcements.");
    }

    @Override
    public void onDisable() {
        ProtocolLibrary.getProtocolManager().removePacketListeners(this);
    }

    /**
     * Loads and validates a candidate config before replacing the active filter list.
     * If parsing or validation fails, the currently active settings remain untouched.
     */
    private boolean loadBlockedPhrases() {
        File configFile = new File(getDataFolder(), "config.yml");
        YamlConfiguration candidate = new YamlConfiguration();

        try {
            candidate.load(configFile);

            Object configuredPhrases = candidate.get("blocked-phrases");
            if (!(configuredPhrases instanceof List<?> entries)) {
                getLogger().warning("Invalid config: 'blocked-phrases' must be a YAML list. Keeping the previous filters.");
                return false;
            }

            if (entries.isEmpty()) {
                getLogger().warning("The 'blocked-phrases' list is empty. Keeping the previous filters.");
                return false;
            }

            List<String> validatedPhrases = new ArrayList<>();
            for (Object entry : entries) {
                if (!(entry instanceof String phrase)) {
                    getLogger().warning("Invalid config: every blocked phrase must be a string. Keeping the previous filters.");
                    return false;
                }

                String normalized = phrase.trim().toLowerCase(Locale.ROOT);
                if (!normalized.isEmpty()) {
                    validatedPhrases.add(normalized);
                }
            }

            if (validatedPhrases.isEmpty()) {
                getLogger().warning("The 'blocked-phrases' list contains no usable phrases. Keeping the previous filters.");
                return false;
            }

            // Publish the fully validated, immutable configuration in one step.
            blockedPhrases = List.copyOf(validatedPhrases);
            debugEnabled = candidate.getBoolean("debug", false);
            getLogger().info("Loaded " + blockedPhrases.size() + " blocked phrase(s).");
            return true;
        } catch (IOException | InvalidConfigurationException exception) {
            getLogger().severe("Could not load config.yml: " + exception.getMessage());
            getLogger().warning("The previous blocked phrase list has been kept.");
            return false;
        }
    }

    private boolean shouldBlock(PacketEvent event) {
        try {
            WrappedChatComponent component = event.getPacket().getChatComponents().readSafely(0);
            if (component == null) {
                return false;
            }

            String json = component.getJson();
            if (json == null || json.isBlank()) {
                return false;
            }

            // Search visible component content plus clickEvent and hoverEvent payloads.
            StringBuilder visibleText = new StringBuilder();
            extractVisibleText(JsonParser.parseString(json), visibleText);

            if (visibleText.isEmpty()) {
                return false;
            }

            String normalized = visibleText.toString().toLowerCase(Locale.ROOT);
            for (String phrase : blockedPhrases) {
                if (normalized.contains(phrase)) {
                    if (debugEnabled) {
                        getLogger().info("Blocked an outgoing chat announcement matching: " + phrase);
                    }
                    return true;
                }
            }
        } catch (Exception exception) {
            if (debugEnabled) {
                getLogger().fine("Could not inspect outgoing chat packet (" + event.getPacketType() + "): "
                        + exception.getMessage());
            }
        }

        // Fail open: an unreadable packet is never cancelled.
        return false;
    }

    /**
     * Recursively extracts visible component content while excluding interaction metadata.
     */
    private void extractVisibleText(JsonElement element, StringBuilder output) {
        if (element == null || element.isJsonNull()) {
            return;
        }

        if (element.isJsonPrimitive()) {
            if (element.getAsJsonPrimitive().isString()) {
                output.append(element.getAsString());
            }
            return;
        }

        if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            for (JsonElement child : array) {
                extractVisibleText(child, output);
            }
            return;
        }

        if (!element.isJsonObject()) {
            return;
        }

        JsonObject object = element.getAsJsonObject();

        // Content fields used by Minecraft chat components.
        extractVisibleText(object.get("text"), output);
        extractVisibleText(object.get("extra"), output);
        extractVisibleText(object.get("with"), output);
        extractVisibleText(object.get("selector"), output);
        extractVisibleText(object.get("keybind"), output);
        extractVisibleText(object.get("nbt"), output);

        // Also inspect clickEvent targets (for example, the URL behind a clickable label).
        // This prevents a harmless-looking label from linking to a blocked domain.
        JsonElement clickEvent = object.get("clickEvent");
        if (clickEvent != null && clickEvent.isJsonObject()) {
            JsonObject clickObject = clickEvent.getAsJsonObject();
            extractVisibleText(clickObject.get("value"), output);
            // Newer component formats may expose the payload as "contents".
            extractVisibleText(clickObject.get("contents"), output);
        }

        // Inspect hoverEvent payloads too, including text components and legacy values.
        JsonElement hoverEvent = object.get("hoverEvent");
        if (hoverEvent != null && hoverEvent.isJsonObject()) {
            JsonObject hoverObject = hoverEvent.getAsJsonObject();
            extractVisibleText(hoverObject.get("contents"), output);
            extractVisibleText(hoverObject.get("value"), output);
        }

        JsonElement score = object.get("score");
        if (score != null && score.isJsonObject()) {
            extractVisibleText(score.getAsJsonObject().get("value"), output);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("cloudbridge")) {
            return false;
        }

        if (!sender.hasPermission("cloudbridge.admin")) {
            sender.sendMessage("§cBu komutu kullanma iznin yok.");
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (loadBlockedPhrases()) {
                sender.sendMessage("§aCloudBridge ayarları yenilendi. Aktif filtre: " + blockedPhrases.size());
            } else {
                sender.sendMessage("§cYapılandırma geçersiz. Önceki filtreler korunuyor; konsolu kontrol et.");
            }
            return true;
        }

        sender.sendMessage("§eKullanım: /cloudbridge reload");
        return true;
    }
}
