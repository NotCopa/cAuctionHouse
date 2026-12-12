package dev.NoCoPa.cAuctionHouse.service;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.Settings;
import dev.NoCoPa.cAuctionHouse.model.Listing;
import dev.NoCoPa.cAuctionHouse.model.Notice;
import dev.NoCoPa.cAuctionHouse.model.Offer;
import dev.NoCoPa.cAuctionHouse.model.Reason;
import dev.NoCoPa.cAuctionHouse.model.Status;
import dev.NoCoPa.cAuctionHouse.model.ViewState;
import dev.NoCoPa.cAuctionHouse.text.ItemText;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AuctionService {

    private static final String LIMIT_PREFIX = "cauctionhouse.limit.";

    public record Stats(int active, int returned, int offers, double value, long nextExpiry) {
    }

    private record CachedStats(int revision, Stats stats) {
    }

    private final CAuctionHouse plugin;
    private final Map<UUID, CachedStats> statsCache = new ConcurrentHashMap<>();
    private volatile CachedStats totalsCache = new CachedStats(-1, new Stats(0, 0, 0, 0, 0));

    public AuctionService(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    /** Per player numbers, recomputed only when the listings changed. Safe to call from any thread. */
    public Stats stats(UUID owner) {
        int revision = plugin.store().revision();
        CachedStats cached = statsCache.get(owner);
        if (cached != null && cached.revision() == revision) {
            return cached.stats();
        }
        int active = 0;
        int returned = 0;
        int offers = 0;
        double value = 0;
        long next = 0;
        for (Listing l : plugin.store().all()) {
            if (!l.seller.equals(owner)) {
                continue;
            }
            if (l.status == Status.ACTIVE) {
                active++;
                offers += l.offers.size();
                value += l.price;
                if (next == 0 || l.expires < next) {
                    next = l.expires;
                }
            } else {
                returned++;
            }
        }
        Stats stats = new Stats(active, returned, offers, value, next);
        if (statsCache.size() > 2048) {
            statsCache.clear();
        }
        statsCache.put(owner, new CachedStats(revision, stats));
        return stats;
    }

    /** Server wide numbers (active listings, claimable items, total value). */
    public Stats totals() {
        int revision = plugin.store().revision();
        CachedStats cached = totalsCache;
        if (cached.revision() == revision) {
            return cached.stats();
        }
        int active = 0;
        int returned = 0;
        int offers = 0;
        double value = 0;
        for (Listing l : plugin.store().all()) {
            if (l.status == Status.ACTIVE) {
                active++;
                offers += l.offers.size();
                value += l.price;
            } else {
                returned++;
            }
        }
        Stats stats = new Stats(active, returned, offers, value, 0);
        totalsCache = new CachedStats(revision, stats);
        return stats;
    }

    private Settings cfg() {
        return plugin.settings();
    }

    public Ph placeholders(Listing l) {
        long now = System.currentTimeMillis();
        return Ph.of()
                .parsed("id", l.id)
                .text("seller", l.sellerName)
                .text("price", plugin.formats().price(l.price))
                .text("item", ItemText.plain(l.item))
                .text("amount", l.item.getAmount())
                .text("date", plugin.formats().date(l.created))
                .text("hours", plugin.formats().hoursSince(l.created))
                .text("elapsed", plugin.formats().duration(now - l.created))
                .text("expires", plugin.formats().duration(l.expires - now))
                .text("offers", l.offers.size())
                .parsed("icon", plugin.sprites().tag(l.item.getType()));
    }

    public Ph globalPlaceholders() {
        Settings s = cfg();
        return Ph.of()
                .text("tax", trim(s.taxPercent))
                .text("duration", s.durationHours)
                .text("min-price", plugin.formats().price(s.minPrice))
                .text("max-price", plugin.formats().price(s.maxPrice))
                .text("offer-min", trim(s.offerMinPercent))
                .text("max-offers", s.offerMaxPerListing);
    }

    private static String trim(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    public List<Listing> activeOf(UUID owner) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : plugin.store().all()) {
            if (l.status == Status.ACTIVE && l.seller.equals(owner)) {
                out.add(l);
            }
        }
        return out;
    }

    public List<Listing> returnedOf(UUID owner) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : plugin.store().all()) {
            if (l.status == Status.RETURNED && l.seller.equals(owner)) {
                out.add(l);
            }
        }
        return out;
    }

    public List<Listing> allOf(UUID owner) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : plugin.store().all()) {
            if (l.seller.equals(owner)) {
                out.add(l);
            }
        }
        return out;
    }

    public int pendingOffers(UUID owner) {
        int count = 0;
        for (Listing l : activeOf(owner)) {
            count += l.offers.size();
        }
        return count;
    }

    public List<Listing> browse(ViewState state) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : plugin.store().all()) {
            if (l.status != Status.ACTIVE) {
                continue;
            }
            if (state.seller != null && !l.seller.equals(state.seller)) {
                continue;
            }
            if (!state.category.matches(l.item.getType())) {
                continue;
            }
            if (state.query != null && !matches(l, state.query)) {
                continue;
            }
            out.add(l);
        }
        out.sort(state.sort.comparator());
        return out;
    }

    public boolean matches(Listing l, String query) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        if (q.isEmpty()) {
            return true;
        }
        List<String> haystacks = new ArrayList<>();
        String key = l.item.getType().getKey().getKey();
        haystacks.add(key);
        haystacks.add(key.replace('_', ' '));
        haystacks.add(ItemText.plain(l.item).toLowerCase(Locale.ROOT));
        if (cfg().searchMatchLore) {
            ItemMeta meta = l.item.getItemMeta();
            if (meta != null && meta.lore() != null) {
                for (Component line : meta.lore()) {
                    haystacks.add(dev.NoCoPa.cAuctionHouse.text.Text.plain(line).toLowerCase(Locale.ROOT));
                }
            }
        }
        for (String h : haystacks) {
            if (!cfg().searchWordStart || q.contains(" ")) {
                if (h.contains(q)) {
                    return true;
                }
                continue;
            }
            for (String token : h.split("[^a-z0-9]+")) {
                if (token.startsWith(q)) {
                    return true;
                }
            }
        }
        return false;
    }

    public int limitFor(Player player) {
        if (player.hasPermission(LIMIT_PREFIX + "unlimited")) {
            return Integer.MAX_VALUE;
        }
        int limit = cfg().defaultMaxListings;
        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            String perm = info.getPermission();
            if (info.getValue() && perm.startsWith(LIMIT_PREFIX)) {
                try {
                    limit = Math.max(limit, Integer.parseInt(perm.substring(LIMIT_PREFIX.length())));
                } catch (NumberFormatException ignored) {
                    continue;
                }
            }
        }
        return limit;
    }

    public boolean blacklisted(ItemStack item) {
        Settings s = cfg();
        if (s.blacklistMaterials.contains(item.getType())) {
            return true;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        if (!s.blacklistNames.isEmpty()) {
            String name = ItemText.plain(item).toLowerCase(Locale.ROOT);
            for (String bad : s.blacklistNames) {
                if (name.contains(bad)) {
                    return true;
                }
            }
        }
        if (!s.blacklistLore.isEmpty() && meta.lore() != null) {
            for (Component line : meta.lore()) {
                String text = dev.NoCoPa.cAuctionHouse.text.Text.plain(line).toLowerCase(Locale.ROOT);
                for (String bad : s.blacklistLore) {
                    if (text.contains(bad)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static boolean fits(Inventory inventory, ItemStack item) {
        int need = item.getAmount();
        for (ItemStack slot : inventory.getStorageContents()) {
            if (slot == null || slot.getType().isAir()) {
                need -= item.getMaxStackSize();
            } else if (slot.isSimilar(item)) {
                need -= Math.max(0, slot.getMaxStackSize() - slot.getAmount());
            }
            if (need <= 0) {
                return true;
            }
        }
        return need <= 0;
    }

    private Map<String, Object> fields(Listing l) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("listing", l.id);
        map.put("item", l.item.getType().getKey().getKey());
        map.put("item-name", ItemText.plain(l.item));
        map.put("amount", l.item.getAmount());
        map.put("price", l.price);
        map.put("seller", l.sellerName);
        map.put("seller-uuid", l.seller.toString());
        return map;
    }

    private void log(String action, CommandSender actor, Listing l, Map<String, Object> extra) {
        Map<String, Object> map = fields(l);
        map.putAll(extra);
        String name = actor == null ? "system" : actor.getName();
        UUID uuid = actor instanceof Player p ? p.getUniqueId() : null;
        plugin.actionLog().log(action, name, uuid, map);
    }

    private void log(String action, CommandSender actor, Listing l) {
        log(action, actor, l, Map.of());
    }

    private void fail(Player player, String key, Ph ph) {
        plugin.messages().send(player, key, ph);
        cfg().play(player, "error");
    }

    private void fail(Player player, String key) {
        fail(player, key, Ph.of());
    }

    private void ok(Player player, String key, Ph ph) {
        plugin.messages().send(player, key, ph);
        cfg().play(player, "success");
    }

    public void notifyPlayer(UUID target, String key, Ph ph) {
        Player online = Bukkit.getPlayer(target);
        if (online != null) {
            plugin.messages().send(online, key, ph);
            cfg().play(online, "notify");
        } else {
            plugin.store().addNotice(target, new Notice(key, new LinkedHashMap<>(ph.raw())));
        }
    }

    public void sell(Player player, double price, Integer requested) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            fail(player, "no-item");
            return;
        }
        if (blacklisted(hand)) {
            fail(player, "blacklisted");
            return;
        }
        int amount = requested == null ? hand.getAmount() : requested;
        if (amount < 1 || amount > hand.getAmount()) {
            fail(player, "invalid-amount");
            return;
        }
        Settings s = cfg();
        if (price < s.minPrice) {
            fail(player, "price-too-low", globalPlaceholders());
            return;
        }
        if (price > s.maxPrice) {
            fail(player, "price-too-high", globalPlaceholders());
            return;
        }
        int limit = limitFor(player);
        if (activeOf(player.getUniqueId()).size() >= limit) {
            fail(player, "limit-reached", Ph.of().text("limit", limit));
            return;
        }
        ItemStack sold = hand.clone();
        sold.setAmount(amount);
        if (amount == hand.getAmount()) {
            player.getInventory().setItemInMainHand(null);
        } else {
            ItemStack remaining = hand.clone();
            remaining.setAmount(hand.getAmount() - amount);
            player.getInventory().setItemInMainHand(remaining);
        }
        long now = System.currentTimeMillis();
        Listing l = new Listing(plugin.store().nextListingId(), player.getUniqueId(), player.getName(), sold, price,
                now, now + s.durationHours * 3600000L);
        plugin.store().add(l);
        ok(player, "listed", placeholders(l).merge(globalPlaceholders()));
        log("SELL", player, l);
    }

    public void buy(Player buyer, int id) {
        Listing l = plugin.store().get(id);
        if (l == null || l.status != Status.ACTIVE) {
            fail(buyer, "listing-unavailable");
            return;
        }
        if (!cfg().allowBuyOwn && l.seller.equals(buyer.getUniqueId())) {
            fail(buyer, "own-listing");
            return;
        }
        if (!plugin.economy().available()) {
            fail(buyer, "economy-missing");
            return;
        }
        if (!plugin.economy().has(buyer, l.price)) {
            fail(buyer, "not-enough-money", placeholders(l));
            return;
        }
        if (!fits(buyer.getInventory(), l.item)) {
            fail(buyer, "inventory-full");
            return;
        }
        if (!plugin.economy().withdraw(buyer, l.price)) {
            fail(buyer, "not-enough-money", placeholders(l));
            return;
        }
        double proceeds = l.price * (1.0 - cfg().taxPercent / 100.0);
        OfflinePlayer seller = Bukkit.getOfflinePlayer(l.seller);
        if (!plugin.economy().deposit(seller, proceeds)) {
            plugin.economy().deposit(buyer, l.price);
            fail(buyer, "economy-missing");
            return;
        }
        plugin.store().remove(l.id);
        buyer.getInventory().addItem(l.item.clone());
        Ph ph = placeholders(l).text("buyer", buyer.getName()).text("proceeds", plugin.formats().price(proceeds));
        ok(buyer, "purchased", ph);
        notifyPlayer(l.seller, "sold-notice", ph);
        log("BUY", buyer, l, Map.of("buyer", buyer.getName(), "proceeds", proceeds));
    }

    public boolean deliver(Player player, Listing l) {
        if (!fits(player.getInventory(), l.item)) {
            return false;
        }
        player.getInventory().addItem(l.item.clone());
        plugin.store().remove(l.id);
        return true;
    }

    public void cancel(Player player, int id) {
        Listing l = plugin.store().get(id);
        if (l == null || l.status != Status.ACTIVE) {
            fail(player, "listing-unavailable");
            return;
        }
        if (!l.seller.equals(player.getUniqueId())) {
            fail(player, "not-yours");
            return;
        }
        l.status = Status.RETURNED;
        l.reason = Reason.CANCELLED;
        l.offers.clear();
        plugin.store().markDirty();
        log("CANCEL", player, l);
        if (deliver(player, l)) {
            ok(player, "taken-back", placeholders(l));
        } else {
            ok(player, "taken-back-stored", placeholders(l));
        }
    }

    public void claim(Player player, int id) {
        Listing l = plugin.store().get(id);
        if (l == null || l.status != Status.RETURNED || !l.seller.equals(player.getUniqueId())) {
            fail(player, "listing-unavailable");
            return;
        }
        if (!deliver(player, l)) {
            fail(player, "inventory-full");
            return;
        }
        ok(player, "claimed", placeholders(l));
        log("CLAIM", player, l);
    }

    public void expireDue() {
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (Listing l : new ArrayList<>(plugin.store().all())) {
            if (l.status == Status.ACTIVE && l.expires <= now) {
                l.status = Status.RETURNED;
                l.reason = Reason.EXPIRED;
                l.offers.clear();
                changed = true;
                notifyPlayer(l.seller, "listing-expired", placeholders(l));
                log("EXPIRE", null, l);
            }
        }
        if (changed) {
            plugin.store().markDirty();
        }
    }

    public void offer(Player player, int id, double price) {
        Settings s = cfg();
        Listing l = plugin.store().get(id);
        if (!s.offersEnabled) {
            fail(player, "offers-disabled");
            return;
        }
        if (l == null || l.status != Status.ACTIVE) {
            fail(player, "listing-unavailable");
            return;
        }
        if (l.seller.equals(player.getUniqueId())) {
            fail(player, "own-listing");
            return;
        }
        double floor = l.price * s.offerMinPercent / 100.0;
        if (price >= l.price) {
            fail(player, "offer-too-high", placeholders(l));
            return;
        }
        if (price < floor) {
            fail(player, "offer-too-low", placeholders(l).merge(globalPlaceholders()));
            return;
        }
        Offer existing = null;
        for (Offer o : l.offers) {
            if (o.bidder.equals(player.getUniqueId())) {
                existing = o;
                break;
            }
        }
        if (existing == null && l.offers.size() >= s.offerMaxPerListing) {
            fail(player, "offer-limit");
            return;
        }
        long now = System.currentTimeMillis();
        if (existing != null) {
            existing.price = price;
            existing.time = now;
        } else {
            l.offers.add(new Offer(plugin.store().nextOfferId(), player.getUniqueId(), player.getName(), price, now));
        }
        plugin.store().markDirty();
        Ph ph = placeholders(l).text("offer", plugin.formats().price(price)).text("buyer", player.getName());
        ok(player, "offer-sent", ph);
        notifyPlayer(l.seller, "offer-received", ph);
        log("OFFER", player, l, Map.of("offer", price));
    }

    public void acceptOffer(Player seller, int listingId, int offerId) {
        Listing l = plugin.store().get(listingId);
        if (l == null || l.status != Status.ACTIVE || !l.seller.equals(seller.getUniqueId())) {
            fail(seller, "listing-unavailable");
            return;
        }
        Offer offer = findOffer(l, offerId);
        if (offer == null) {
            fail(seller, "offer-not-found");
            return;
        }
        OfflinePlayer bidder = Bukkit.getOfflinePlayer(offer.bidder);
        if (!plugin.economy().available() || !plugin.economy().has(bidder, offer.price)) {
            l.offers.remove(offer);
            plugin.store().markDirty();
            fail(seller, "offer-no-funds", Ph.of().text("buyer", offer.bidderName));
            return;
        }
        if (!plugin.economy().withdraw(bidder, offer.price)) {
            l.offers.remove(offer);
            plugin.store().markDirty();
            fail(seller, "offer-no-funds", Ph.of().text("buyer", offer.bidderName));
            return;
        }
        double proceeds = offer.price * (1.0 - cfg().taxPercent / 100.0);
        if (!plugin.economy().deposit(seller, proceeds)) {
            plugin.economy().deposit(bidder, offer.price);
            fail(seller, "economy-missing");
            return;
        }
        Ph ph = placeholders(l)
                .text("offer", plugin.formats().price(offer.price))
                .text("buyer", offer.bidderName)
                .text("proceeds", plugin.formats().price(proceeds));
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("offer", offer.price);
        extra.put("buyer", offer.bidderName);
        extra.put("buyer-uuid", offer.bidder.toString());
        extra.put("proceeds", proceeds);
        log("OFFER_ACCEPT", seller, l, extra);
        l.seller = offer.bidder;
        l.sellerName = offer.bidderName;
        l.price = offer.price;
        l.status = Status.RETURNED;
        l.reason = Reason.OFFER_PURCHASE;
        l.offers.clear();
        plugin.store().markDirty();
        ok(seller, "offer-accepted-seller", ph);
        Player online = Bukkit.getPlayer(offer.bidder);
        if (online != null && deliver(online, l)) {
            plugin.messages().send(online, "offer-accepted-buyer", ph);
            cfg().play(online, "notify");
        } else {
            notifyPlayer(offer.bidder, "offer-accepted-buyer-stored", ph);
        }
    }

    public void denyOffer(Player seller, int listingId, int offerId) {
        Listing l = plugin.store().get(listingId);
        if (l == null || l.status != Status.ACTIVE || !l.seller.equals(seller.getUniqueId())) {
            fail(seller, "listing-unavailable");
            return;
        }
        Offer offer = findOffer(l, offerId);
        if (offer == null) {
            fail(seller, "offer-not-found");
            return;
        }
        l.offers.remove(offer);
        plugin.store().markDirty();
        Ph ph = placeholders(l).text("offer", plugin.formats().price(offer.price)).text("buyer", offer.bidderName);
        ok(seller, "offer-denied-seller", ph);
        notifyPlayer(offer.bidder, "offer-denied", ph);
        log("OFFER_DENY", seller, l, Map.of("offer", offer.price, "buyer", offer.bidderName));
    }

    private Offer findOffer(Listing l, int offerId) {
        for (Offer o : l.offers) {
            if (o.id == offerId) {
                return o;
            }
        }
        return null;
    }

    public boolean validPrice(Player player, double price) {
        if (price < cfg().minPrice) {
            fail(player, "price-too-low", globalPlaceholders());
            return false;
        }
        if (price > cfg().maxPrice) {
            fail(player, "price-too-high", globalPlaceholders());
            return false;
        }
        return true;
    }

    public void changePrice(Player player, int id, double price) {
        Listing l = plugin.store().get(id);
        if (l == null || l.status != Status.ACTIVE) {
            fail(player, "listing-unavailable");
            return;
        }
        if (!l.seller.equals(player.getUniqueId())) {
            fail(player, "not-yours");
            return;
        }
        if (!validPrice(player, price)) {
            return;
        }
        double old = l.price;
        applyPrice(l, price);
        ok(player, "price-changed", placeholders(l).text("old-price", plugin.formats().price(old)));
        log("PRICE_CHANGE", player, l, Map.of("old-price", old));
    }

    private void applyPrice(Listing l, double price) {
        l.price = price;
        if (cfg().offerClearOnPriceChange) {
            l.offers.clear();
        }
        plugin.store().markDirty();
    }

    public void adminSetPrice(CommandSender admin, int id, double price) {
        Listing l = plugin.store().get(id);
        if (l == null || l.status != Status.ACTIVE) {
            plugin.messages().send(admin, "admin-not-found");
            return;
        }
        if (price <= 0 || Double.isNaN(price) || Double.isInfinite(price)) {
            plugin.messages().send(admin, "invalid-price");
            return;
        }
        double old = l.price;
        applyPrice(l, price);
        plugin.messages().send(admin, "admin-price-set", placeholders(l).text("old-price", plugin.formats().price(old)));
        notifyPlayer(l.seller, "admin-price-notice", placeholders(l).text("old-price", plugin.formats().price(old)));
        log("ADMIN_SETPRICE", admin, l, Map.of("old-price", old));
    }

    public boolean adminRemove(CommandSender admin, int id, boolean quiet) {
        Listing l = plugin.store().get(id);
        if (l == null) {
            if (!quiet) {
                plugin.messages().send(admin, "admin-not-found");
            }
            return false;
        }
        Ph ph = placeholders(l);
        if (cfg().adminReturnItems && l.status == Status.ACTIVE) {
            l.status = Status.RETURNED;
            l.reason = Reason.REMOVED;
            l.offers.clear();
            plugin.store().markDirty();
            notifyPlayer(l.seller, "admin-removed-notice", ph);
        } else {
            plugin.store().remove(l.id);
        }
        log("ADMIN_REMOVE", admin, l);
        if (!quiet) {
            plugin.messages().send(admin, "admin-removed", ph);
        }
        return true;
    }

    public int adminClear(CommandSender admin, UUID target) {
        int count = 0;
        for (Listing l : activeOf(target)) {
            if (adminRemove(admin, l.id, true)) {
                count++;
            }
        }
        return count;
    }
}
