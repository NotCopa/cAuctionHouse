package dev.NoCoPa.cAuctionHouse.gui;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.model.Listing;
import dev.NoCoPa.cAuctionHouse.model.Status;
import dev.NoCoPa.cAuctionHouse.text.Formats;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import dev.NoCoPa.cAuctionHouse.text.Text;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class MyItemsMenu extends Menu {

    private int page;

    public MyItemsMenu(CAuctionHouse plugin, Player player) {
        super(plugin, player);
    }

    @Override
    protected void render() {
        ConfigurationSection c = menu("my-items");
        List<Listing> list = new ArrayList<>(plugin.service().activeOf(player.getUniqueId()));
        list.sort(Comparator.comparingLong((Listing l) -> l.expires));
        List<Listing> returned = plugin.service().returnedOf(player.getUniqueId());
        returned.sort(Comparator.comparingLong((Listing l) -> l.created));
        int activeCount = list.size();
        list.addAll(returned);

        List<Integer> slots = Slots.parse(c.getList("item-slots"));
        int perPage = Math.max(1, slots.size());
        int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));
        int limit = plugin.service().limitFor(player);
        Ph ph = Ph.of()
                .text("page", page + 1)
                .text("pages", pages)
                .text("total", list.size())
                .text("selling", activeCount)
                .text("limit", limit == Integer.MAX_VALUE ? "\u221e" : String.valueOf(limit))
                .text("returned", returned.size())
                .text("pending-offers", plugin.service().stats(player.getUniqueId()).offers())
                .merge(plugin.service().globalPlaceholders());
        create(c.getInt("rows", 6), Text.title(player, c.getString("title", ""), ph));
        fillHolder(c);

        int start = page * perPage;
        for (int i = 0; i < slots.size() && start + i < list.size(); i++) {
            Listing l = list.get(start + i);
            ListingDisplay.Mode mode = l.status == Status.ACTIVE
                    ? ListingDisplay.Mode.MY_ACTIVE : ListingDisplay.Mode.MY_RETURNED;
            put(slots.get(i), plugin.display().render(l, mode, player), e -> onItem(e, l));
        }

        ConfigurationSection b = c.getConfigurationSection("buttons");
        button(b, "info", ph, null, null);
        button(b, "return", ph, null, e -> new AuctionMenu(plugin, player, plugin.sessions().get(player), false).open());
        button(b, "close", ph, null, e -> player.closeInventory());
        if (page > 0) {
            button(b, "previous", ph, null, e -> {
                page--;
                open();
            });
        }
        if (page < pages - 1) {
            button(b, "next", ph, null, e -> {
                page++;
                open();
            });
        }
    }

    private void onItem(InventoryClickEvent e, Listing clicked) {
        Listing l = plugin.store().get(clicked.id);
        if (l == null || !l.seller.equals(player.getUniqueId())) {
            open();
            return;
        }
        if (l.status == Status.RETURNED) {
            plugin.service().claim(player, l.id);
            open();
            return;
        }
        ClickType type = e.getClick();
        if (type == ClickType.DROP || type == ClickType.CONTROL_DROP) {
            plugin.prompts().ask(player, "price-change", plugin.service().placeholders(l).merge(plugin.service().globalPlaceholders()), text -> {
                Double price = Formats.parsePrice(text);
                if (price == null) {
                    plugin.messages().send(player, "invalid-price");
                } else {
                    plugin.service().changePrice(player, l.id, price);
                }
                open();
            }, this::open);
            return;
        }
        if (type.isRightClick()) {
            new OffersMenu(plugin, player, l.id).open();
            return;
        }
        if (type.isLeftClick()) {
            new ConfirmMenu(plugin, player, "take-back",
                    plugin.display().render(l, ListingDisplay.Mode.CONFIRM, player),
                    plugin.service().placeholders(l),
                    () -> {
                        plugin.service().cancel(player, l.id);
                        open();
                    }, this::open).open();
        }
    }
}
