package dev.NoCoPa.cAuctionHouse.gui;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.model.Listing;
import dev.NoCoPa.cAuctionHouse.model.Offer;
import dev.NoCoPa.cAuctionHouse.model.Status;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import dev.NoCoPa.cAuctionHouse.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

public final class OffersMenu extends Menu {

    private final int listingId;

    public OffersMenu(CAuctionHouse plugin, Player player, int listingId) {
        super(plugin, player);
        this.listingId = listingId;
    }

    @Override
    protected void render() {
        ConfigurationSection c = menu("offers");
        Listing l = plugin.store().get(listingId);
        if (l == null || l.status != Status.ACTIVE) {
            create(c.getInt("rows", 6), Text.title(player, c.getString("title", ""), Ph.of()));
            fillHolder(c);
            button(c.getConfigurationSection("buttons"), "return", Ph.of(), null,
                    e -> new MyItemsMenu(plugin, player).open());
            return;
        }
        Ph base = plugin.service().placeholders(l).merge(plugin.service().globalPlaceholders());
        create(c.getInt("rows", 6), Text.title(player, c.getString("title", ""), base));
        fillHolder(c);
        put(c.getInt("listing-slot", 4), plugin.display().render(l, ListingDisplay.Mode.CONFIRM, player));

        List<Integer> slots = Slots.parse(c.getList("item-slots"));
        List<Offer> offers = new ArrayList<>(l.offers);
        offers.sort((a, b) -> Double.compare(b.price, a.price));
        ConfigurationSection template = c.getConfigurationSection("offer-item");
        for (int i = 0; i < slots.size() && i < offers.size(); i++) {
            Offer offer = offers.get(i);
            double percent = l.price <= 0 ? 0 : offer.price / l.price * 100.0;
            Ph ph = Ph.of()
                    .text("buyer", offer.bidderName)
                    .parsed("head-id", headId(offer))
                    .text("offer", plugin.formats().price(offer.price))
                    .text("percent", String.format("%.1f", percent))
                    .text("offer-date", plugin.formats().date(offer.time))
                    .merge(base);
            ItemStack item = plugin.menuItems().build(template, player, ph, null);
            if (item.getItemMeta() instanceof SkullMeta skull) {
                skull.setOwningPlayer(Bukkit.getOfflinePlayer(offer.bidder));
                item.setItemMeta(skull);
            }
            put(slots.get(i), item, e -> onOffer(e, offer, item, ph));
        }
        button(c.getConfigurationSection("buttons"), "return", base, null,
                e -> new MyItemsMenu(plugin, player).open());
    }

    private static String headId(Offer offer) {
        String name = offer.bidderName;
        if (name != null && name.matches("[A-Za-z0-9_.]{1,16}")) {
            return name;
        }
        return offer.bidder.toString();
    }

    private void onOffer(InventoryClickEvent e, Offer offer, ItemStack display, Ph ph) {
        if (e.getClick().isRightClick()) {
            plugin.service().denyOffer(player, listingId, offer.id);
            open();
            return;
        }
        if (e.getClick().isLeftClick()) {
            new ConfirmMenu(plugin, player, "accept-offer", display, ph, () -> {
                plugin.service().acceptOffer(player, listingId, offer.id);
                Listing l = plugin.store().get(listingId);
                if (l != null && l.status == Status.ACTIVE && l.seller.equals(player.getUniqueId())) {
                    open();
                } else {
                    new MyItemsMenu(plugin, player).open();
                }
            }, this::open).open();
        }
    }
}
