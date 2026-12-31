package com.ezplugins.ezgenerators.economy;

import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;

/** Optional economy boundary. EzEconomy supplies the Vault provider when installed. */
public interface EconomyAccess {
    boolean has(OfflinePlayer player, double amount);
    boolean withdraw(OfflinePlayer player, double amount);
    String format(double amount);

    static EconomyAccess find(JavaPlugin plugin) {
        if (!plugin.getServer().getPluginManager().isPluginEnabled("Vault")) return null;
        return VaultEconomyAccess.find(plugin);
    }
}
