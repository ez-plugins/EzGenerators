package com.ezplugins.ezgenerators.i18n;

import java.io.File;
import java.util.*;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Per-player locale with an English fallback. Files are loaded only on startup/reload. */
public final class Messages {
    private static final List<String> LANGUAGES = List.of("en_US", "de_DE", "es_ES", "fr_FR", "pt_BR");
    private final JavaPlugin plugin;
    private final Map<String, YamlConfiguration> files = new HashMap<>();
    private String language;
    public Messages(JavaPlugin plugin) {
        this.plugin = plugin;
        for (String locale : LANGUAGES) {
            String path = "messages/" + locale + ".yml";
            if (!new File(plugin.getDataFolder(), path).exists()) plugin.saveResource(path, false);
        }
        reload();
    }
    public void reload() {
        files.clear();
        language = plugin.getConfig().getString("language", "en_US");
        for (String locale : LANGUAGES) {
            String path = "messages/" + locale + ".yml";
            var config = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), path));
            try (var stream = plugin.getResource(path)) {
                if (stream != null) {
                    var defaults = YamlConfiguration.loadConfiguration(new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8));
                    config.setDefaults(defaults);
                }
            } catch (java.io.IOException error) {
                plugin.getLogger().warning("Could not load default messages for " + locale);
            }
            files.put(locale, config);
        }
    }
    public String text(CommandSender sender, String key, Object... replacements) {
        String locale = language;
        if ("auto".equalsIgnoreCase(locale) && sender instanceof Player player) {
            String client = player.getLocale().replace('-', '_').toLowerCase(Locale.ROOT);
            locale = switch (client.split("_")[0]) {
                case "de" -> "de_DE";
                case "es" -> "es_ES";
                case "fr" -> "fr_FR";
                case "pt" -> "pt_BR";
                default -> "en_US";
            };
        }
        YamlConfiguration english = files.get("en_US");
        YamlConfiguration selected = files.getOrDefault(locale, english);
        String value = selected.getString(key);
        if (value == null) value = english.getString(key, key);
        for (int i = 0; i + 1 < replacements.length; i += 2)
            value = value.replace("{" + replacements[i] + "}", String.valueOf(replacements[i + 1]));
        return ChatColor.translateAlternateColorCodes('&', value);
    }
}
