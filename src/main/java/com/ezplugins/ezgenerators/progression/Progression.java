package com.ezplugins.ezgenerators.progression;

import com.ezplugins.ezgenerators.economy.EconomyAccess;
import java.io.File;
import java.util.Locale;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Tier access and purchase requirements, shared by menus and generation. */
public final class Progression {
    private final JavaPlugin plugin;
    private YamlConfiguration config;
    private final java.util.Map<String, java.util.Map<Integer, String>> permissions = new java.util.HashMap<>();
    private boolean grantPermissions;

    public Progression(JavaPlugin plugin) { this.plugin = plugin; reload(); }

    public void reload() {
        config = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "progression.yml"));
        permissions.clear();
        grantPermissions = config.getBoolean("permission-grants-tiers", false);
        for (String type : java.util.List.of("cobble", "basalt", "obsidian")) {
            var section = config.getConfigurationSection("tiers." + type);
            var tiers = new java.util.HashMap<Integer, String>();
            if (section != null) for (String key : section.getKeys(false)) {
                try {
                    int level = Integer.parseInt(key);
                    String permission = section.getString(key + ".permission", "");
                    if (level > 1 && !permission.isBlank()) tiers.put(level, permission);
                } catch (NumberFormatException ignored) {}
            }
            permissions.put(type, tiers);
        }
    }

    private String path(String type, int level) { return "tiers." + type + "." + level; }

    public boolean permitted(Player player, String type, int level) {
        String permission = permissions.getOrDefault(type, java.util.Map.of()).getOrDefault(level, "");
        return permission == null || permission.isBlank() || player.hasPermission(permission);
    }

    public int accessibleLevel(Player player, String type, int stored) {
        int level = 1;
        int maximum = plugin instanceof com.ezplugins.ezgenerators.EzGeneratorsPlugin generators
                && generators.service(type) != null ? generators.service(type).getMaxLevel() : stored;
        var tierPermissions = permissions.getOrDefault(type, java.util.Map.of());
        if (tierPermissions.isEmpty()) return Math.max(1, Math.min(stored, maximum));
        for (int next = 2; next <= maximum; next++) {
            if (next > stored && (!grantPermissions || !tierPermissions.containsKey(next))) break;
            if (!permitted(player, type, next)) break;
            level = next;
        }
        return level;
    }

    public String currency(String type, int level) {
        return config.getString(path(type, level) + ".currency", "money").toLowerCase(Locale.ROOT);
    }

    private double number(String path, double fallback) {
        Object raw = config.get(path);
        if (raw == null) return fallback;
        try {
            double value = Double.parseDouble(raw.toString());
            return Double.isFinite(value) && value >= 0 ? value : Double.NaN;
        } catch (NumberFormatException error) { return Double.NaN; }
    }

    public double amount(String type, int level, double defaultCost) {
        return number(path(type, level) + ".amount", defaultCost);
    }

    public double islandMinimum(String type, int level) {
        return number(path(type, level) + ".island-minimum", 0);
    }

    public String permission(String type, int level) {
        return permissions.getOrDefault(type, java.util.Map.of()).getOrDefault(level, "");
    }

    public boolean hasPermissionRequirement(String type, int level) {
        return permissions.getOrDefault(type, java.util.Map.of()).containsKey(level);
    }

    public String costText(org.bukkit.command.CommandSender sender, String type, int level, double defaultCost) {
        double amount = amount(type, level, defaultCost);
        if (!Double.isFinite(amount)) return plugin instanceof com.ezplugins.ezgenerators.EzGeneratorsPlugin generators
                ? generators.text(sender, "purchase-unavailable") : "Invalid cost";
        if (plugin instanceof com.ezplugins.ezgenerators.EzGeneratorsPlugin generators) {
            return switch (currency(type, level)) {
                case "xp" -> generators.text(sender, "cost-xp", "amount", (long) amount);
                case "xp-levels" -> generators.text(sender, "cost-levels", "amount", (long) amount);
                case "none" -> generators.text(sender, "cost-free");
                default -> costText(type, level, defaultCost);
            };
        }
        return costText(type, level, defaultCost);
    }

    public String costText(String type, int level, double defaultCost) {
        double amount = amount(type, level, defaultCost);
        EconomyAccess economy = EconomyAccess.find(plugin);
        return switch (currency(type, level)) {
            case "money" -> economy == null ? String.valueOf(amount) : economy.format(amount);
            case "xp" -> (long) amount + " XP";
            case "xp-levels" -> (long) amount + " XP levels";
            case "none" -> "Free";
            default -> "Invalid currency";
        };
    }

    /** Returns a message key on failure. All checks precede any debit. */
    public String purchase(Player player, String type, int level, double defaultCost) {
        if (!permitted(player, type, level)) return "permission";
        double minimum = islandMinimum(type, level);
        if (!Double.isFinite(minimum) || minimum < 0) return "unavailable";
        if (minimum > 0) {
            String placeholder = config.getString("island.placeholder", "");
            if (placeholder == null || placeholder.isBlank() || !plugin.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI"))
                return "island-unavailable";
            Double value = IslandPlaceholders.numeric(player, placeholder);
            if (value == null) return "island-unavailable";
            if (value < minimum) return "island-required";
        }
        double amount = amount(type, level, defaultCost);
        if (!Double.isFinite(amount)) return "unavailable";
        switch (currency(type, level)) {
            case "none": return null;
            case "money": {
                if (amount == 0) return null;
                EconomyAccess economy = EconomyAccess.find(plugin);
                if (economy == null) return "economy-unavailable";
                if (!economy.has(player, amount)) return "insufficient";
                return economy.withdraw(player, amount) ? null : "withdraw-failed";
            }
            case "xp": {
                if (amount != Math.rint(amount) || amount > Integer.MAX_VALUE) return "unavailable";
                int points = (int) amount;
                if (totalXp(player) < points) return "insufficient";
                double remaining = totalXp(player) - points;
                int low = 0, high = player.getLevel();
                while (low < high) {
                    int mid = low + (high - low + 1) / 2;
                    if (xpAtLevel(mid) <= remaining) low = mid;
                    else high = mid - 1;
                }
                player.setLevel(low);
                player.setExp((float) ((remaining - xpAtLevel(low)) / xpToNext(low)));
                player.setTotalExperience((int) Math.min(Integer.MAX_VALUE, remaining));
                return null;
            }
            case "xp-levels": {
                if (amount != Math.rint(amount) || amount > Integer.MAX_VALUE) return "unavailable";
                int levels = (int) amount;
                if (player.getLevel() < levels) return "insufficient";
                player.setLevel(player.getLevel() - levels);
                return null;
            }
            default: return "unavailable";
        }
    }

    // Bukkit totalExperience can be stale after enchantments and level commands.
    static double totalXp(Player player) {
        int level = player.getLevel();
        return xpAtLevel(level) + Math.round(player.getExp() * xpToNext(level));
    }

    static double xpAtLevel(int level) {
        return level <= 16 ? (double) level * level + 6.0 * level
                : level <= 31 ? 2.5 * level * level - 40.5 * level + 360
                : 4.5 * level * level - 162.5 * level + 2220;
    }

    static double xpToNext(int level) {
        return level >= 30 ? 9.0 * level - 158 : level >= 15 ? 5.0 * level - 38 : 2.0 * level + 7;
    }
}
