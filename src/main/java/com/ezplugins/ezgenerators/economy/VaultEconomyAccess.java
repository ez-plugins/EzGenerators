package com.ezplugins.ezgenerators.economy;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;

final class VaultEconomyAccess implements EconomyAccess {
    private final Economy economy;

    private VaultEconomyAccess(Economy economy) {
        this.economy = economy;
    }

    static EconomyAccess find(JavaPlugin plugin) {
        var registration = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        return registration == null ? null : new VaultEconomyAccess(registration.getProvider());
    }

    public boolean has(OfflinePlayer player, double amount) { return economy.has(player, amount); }
    public boolean withdraw(OfflinePlayer player, double amount) {
        return economy.withdrawPlayer(player, amount).transactionSuccess();
    }
    public String format(double amount) { return economy.format(amount); }
}
