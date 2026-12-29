package dev.ytbentr.cloudbridge;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Locale;

public final class CloudBridgePlugin extends JavaPlugin {

    private List<String> blockedPhrases;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadBlockedPhrases();

        ProtocolLibrary.getProtocolManager().addPacketListener(
                new PacketAdapter(this, ListenerPriority.NORMAL, PacketType.Play.Server.SYSTEM_CHAT) {
                    @Override
                    public void onPacketSending(PacketEvent event) {
                        if (shouldBlock(event)) {
                            event.setCancelled(true);
                        }
                    }
                }
        );

        getLogger().info("CloudBridge enabled. Filtering McServerHost system-chat announcements.");
    }

    @Override
    public void onDisable() {
        ProtocolLibrary.getProtocolManager().removePacketListeners(this);
    }

    private void loadBlockedPhrases() {
        blockedPhrases = getConfig().getStringList("blocked-phrases").stream()
                .map(phrase -> phrase.toLowerCase(Locale.ROOT).trim())
                .filter(phrase -> !phrase.isEmpty())
                .toList();
    }

    private boolean shouldBlock(PacketEvent event) {
        try {
            WrappedChatComponent component = event.getPacket().getChatComponents().readSafely(0);
            if (component == null) {
                return false;
            }

            String json = component.getJson();
            if (json == null || json.isEmpty()) {
                return false;
            }

            String normalized = json.toLowerCase(Locale.ROOT);
            for (String phrase : blockedPhrases) {
                if (normalized.contains(phrase)) {
                    if (getConfig().getBoolean("debug", false)) {
                        getLogger().info("Blocked a system-chat message matching: " + phrase);
                    }
                    return true;
                }
            }
        } catch (Exception exception) {
            getLogger().fine("Could not inspect an outgoing system-chat packet: " + exception.getMessage());
        }

        return false;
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
            reloadConfig();
            loadBlockedPhrases();
            sender.sendMessage("§aCloudBridge ayarları yenilendi.");
            return true;
        }

        sender.sendMessage("§eKullanım: /cloudbridge reload");
        return true;
    }
}
