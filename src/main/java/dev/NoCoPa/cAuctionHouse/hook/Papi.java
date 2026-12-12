package dev.NoCoPa.cAuctionHouse.hook;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

/**
 * Safe entry point for PlaceholderAPI. Nothing from PlaceholderAPI is loaded unless the plugin is installed.
 */
public final class Papi {

    private static volatile boolean enabled;
    private static Object expansion;

    private Papi() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void init(CAuctionHouse plugin) {
        enabled = false;
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            return;
        }
        try {
            PapiBridge.register(plugin);
            enabled = true;
            plugin.getLogger().info("PlaceholderAPI found: %cauctionhouse_...% placeholders registered.");
        } catch (Throwable ex) {
            plugin.getLogger().warning("PlaceholderAPI hook failed: " + ex.getMessage());
        }
    }

    public static void shutdown() {
        if (enabled) {
            try {
                PapiBridge.unregister();
            } catch (Throwable ignored) {
                enabled = false;
            }
        }
        enabled = false;
    }

    public static String apply(OfflinePlayer player, String text) {
        if (!enabled || text == null || text.indexOf('%') < 0) {
            return text;
        }
        try {
            return PapiBridge.apply(player, text);
        } catch (Throwable ex) {
            return text;
        }
    }

    static Object expansion() {
        return expansion;
    }

    static void expansion(Object value) {
        expansion = value;
    }
}
