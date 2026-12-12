package dev.NoCoPa.cAuctionHouse.hook;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.model.Listing;
import dev.NoCoPa.cAuctionHouse.model.Status;
import dev.NoCoPa.cAuctionHouse.service.AuctionService;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.UUID;

/**
 * %cauctionhouse_<param>% placeholders. Every lookup is cached per data revision, so it is safe for scoreboards.
 */
final class AuctionExpansion extends PlaceholderExpansion {

    private final CAuctionHouse plugin;

    AuctionExpansion(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "cauctionhouse";
    }

    @Override
    public String getAuthor() {
        return "NoCoPa";
    }

    @Override
    public String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        String p = params.toLowerCase(Locale.ROOT);
        AuctionService service = plugin.service();

        switch (p) {
            case "total_active", "total" -> {
                return String.valueOf(service.totals().active());
            }
            case "total_value" -> {
                return plugin.formats().price(service.totals().value());
            }
            case "total_claimable" -> {
                return String.valueOf(service.totals().returned());
            }
            case "tax" -> {
                return plugin.service().globalPlaceholders().raw().get("tax");
            }
            case "duration" -> {
                return String.valueOf(plugin.settings().durationHours);
            }
            case "offer_min" -> {
                return plugin.service().globalPlaceholders().raw().get("offer-min");
            }
            case "min_price" -> {
                return plugin.formats().price(plugin.settings().minPrice);
            }
            case "max_price" -> {
                return plugin.formats().price(plugin.settings().maxPrice);
            }
            default -> {
            }
        }

        if (p.startsWith("listings_of_")) {
            String name = params.substring("listings_of_".length());
            UUID id = lookup(name);
            return id == null ? "0" : String.valueOf(service.stats(id).active());
        }
        if (p.startsWith("value_of_")) {
            String name = params.substring("value_of_".length());
            UUID id = lookup(name);
            return plugin.formats().price(id == null ? 0 : service.stats(id).value());
        }

        if (player == null) {
            return "";
        }
        AuctionService.Stats stats = service.stats(player.getUniqueId());
        switch (p) {
            case "selling", "active", "listings" -> {
                return String.valueOf(stats.active());
            }
            case "limit" -> {
                if (player instanceof Player online) {
                    int limit = service.limitFor(online);
                    return limit == Integer.MAX_VALUE ? "\u221e" : String.valueOf(limit);
                }
                return String.valueOf(plugin.settings().defaultMaxListings);
            }
            case "remaining" -> {
                if (player instanceof Player online) {
                    int limit = service.limitFor(online);
                    return limit == Integer.MAX_VALUE ? "\u221e" : String.valueOf(Math.max(0, limit - stats.active()));
                }
                return "0";
            }
            case "returned", "claimable" -> {
                return String.valueOf(stats.returned());
            }
            case "pending_offers", "offers" -> {
                return String.valueOf(stats.offers());
            }
            case "value" -> {
                return plugin.formats().price(stats.value());
            }
            case "next_expiry" -> {
                if (stats.nextExpiry() <= 0) {
                    return "-";
                }
                return plugin.formats().duration(stats.nextExpiry() - System.currentTimeMillis());
            }
            default -> {
                return null;
            }
        }
    }

    private UUID lookup(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }
        for (Listing l : plugin.store().all()) {
            if (l.status == Status.ACTIVE && l.sellerName.equalsIgnoreCase(name)) {
                return l.seller;
            }
        }
        return null;
    }
}
