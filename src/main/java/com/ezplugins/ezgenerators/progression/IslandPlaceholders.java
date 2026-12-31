package com.ezplugins.ezgenerators.progression;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.entity.Player;

final class IslandPlaceholders {
    private IslandPlaceholders() {}
    static Double numeric(Player player, String placeholder) {
        try {
            String text = PlaceholderAPI.setPlaceholders(player, placeholder).trim();
            double number = Double.parseDouble(text);
            return Double.isFinite(number) ? number : null;
        } catch (RuntimeException error) { return null; }
    }
}
