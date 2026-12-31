package com.ezplugins.ezgenerators.placeholder;

import com.ezplugins.ezgenerators.EzGeneratorsPlugin;
import com.ezplugins.ezgenerators.api.GeneratorUpgradeService;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import java.util.Locale;

public final class GeneratorExpansion extends PlaceholderExpansion {
    private final EzGeneratorsPlugin plugin;
    public GeneratorExpansion(EzGeneratorsPlugin plugin) { this.plugin = plugin; }
    @Override public String getIdentifier() { return "ezgenerators"; }
    @Override public String getAuthor() { return "EzPlugins"; }
    @Override public String getVersion() { return plugin.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override public String onRequest(OfflinePlayer player, String params) {
        String[] parts = params.toLowerCase(Locale.ROOT).split("_", 2);
        if (parts.length != 2 || !java.util.Set.of("cobble", "basalt", "obsidian").contains(parts[0])) return null;
        String type = parts[0];
        GeneratorUpgradeService service = plugin.service(type);
        if (service == null) return "";
        if (parts[1].equals("max")) return String.valueOf(service.getMaxLevel());
        if (player == null || !player.isOnline() || !plugin.getPlayerGeneratorData().isReady(player.getUniqueId())) return "";
        int level = plugin.getPlayerGeneratorData().getLevel(player.getUniqueId(), type);
        return switch (parts[1]) {
            case "level" -> String.valueOf(level);
            case "active" -> String.valueOf(plugin.progression().accessibleLevel(player.getPlayer(), type, level));
            case "next_cost" -> {
                var next = service.getNextLevel(level);
                yield next == null ? "" : plugin.progression().costText(type, level + 1, next.cost());
            }
            default -> null;
        };
    }
}
