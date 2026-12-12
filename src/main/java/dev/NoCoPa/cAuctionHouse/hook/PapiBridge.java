package dev.NoCoPa.cAuctionHouse.hook;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.OfflinePlayer;

/**
 * Only touched after PlaceholderAPI has been confirmed to be present.
 */
final class PapiBridge {

    private PapiBridge() {
    }

    static void register(CAuctionHouse plugin) {
        AuctionExpansion expansion = new AuctionExpansion(plugin);
        expansion.register();
        Papi.expansion(expansion);
    }

    static void unregister() {
        Object current = Papi.expansion();
        if (current instanceof AuctionExpansion expansion) {
            expansion.unregister();
        }
        Papi.expansion(null);
    }

    static String apply(OfflinePlayer player, String text) {
        return PlaceholderAPI.setPlaceholders(player, text);
    }
}
