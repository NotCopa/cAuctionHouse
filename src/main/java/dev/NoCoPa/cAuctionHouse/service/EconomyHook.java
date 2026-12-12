package dev.NoCoPa.cAuctionHouse.service;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class EconomyHook {

    private final CAuctionHouse plugin;

    public EconomyHook(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    private Economy economy() {
        RegisteredServiceProvider<Economy> provider = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        return provider == null ? null : provider.getProvider();
    }

    public boolean available() {
        return economy() != null;
    }

    public boolean has(OfflinePlayer player, double amount) {
        Economy e = economy();
        return e != null && e.has(player, amount);
    }

    public boolean withdraw(OfflinePlayer player, double amount) {
        Economy e = economy();
        return e != null && e.withdrawPlayer(player, amount).transactionSuccess();
    }

    public boolean deposit(OfflinePlayer player, double amount) {
        Economy e = economy();
        return e != null && e.depositPlayer(player, amount).transactionSuccess();
    }
}
