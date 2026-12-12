package dev.NoCoPa.cAuctionHouse.gui;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.model.Category;
import dev.NoCoPa.cAuctionHouse.model.Listing;
import dev.NoCoPa.cAuctionHouse.model.SortMode;
import dev.NoCoPa.cAuctionHouse.model.Status;
import dev.NoCoPa.cAuctionHouse.model.ViewState;
import dev.NoCoPa.cAuctionHouse.service.Contents;
import dev.NoCoPa.cAuctionHouse.text.Formats;
import dev.NoCoPa.cAuctionHouse.text.ItemText;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import dev.NoCoPa.cAuctionHouse.text.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class AuctionMenu extends Menu {

    private final ViewState state;
    private final boolean admin;

    public AuctionMenu(CAuctionHouse plugin, Player player, ViewState state, boolean admin) {
        super(plugin, player);
        this.state = state;
        this.admin = admin;
    }

    @Override
    protected void render() {
        ConfigurationSection c = menu("main");
        List<Integer> slots = Slots.parse(c.getList("item-slots"));
        List<Listing> list = plugin.service().browse(state);
        int perPage = Math.max(1, slots.size());
        int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
        state.page = Math.max(0, Math.min(state.page, pages - 1));

        String sortSummary = plugin.configs().menus().getString("sorts." + state.sort.name() + ".summary", state.sort.name());
        String filterName = plugin.configs().menus().getString("filters." + state.category.name(), state.category.name());
        Ph ph = Ph.of()
                .text("page", state.page + 1)
                .text("pages", pages)
                .text("total", list.size())
                .text("sort", sortSummary)
                .text("filter", filterName)
                .text("query", state.query == null ? "" : state.query)
                .text("result", resultName(list))
                .text("selling", plugin.service().stats(player.getUniqueId()).active())
                .text("seller", state.sellerName == null ? "" : state.sellerName)
                .text("limit", limitText())
                .merge(plugin.service().globalPlaceholders());

        String titleKey = state.seller != null ? "view-title" : state.query != null ? "search-title"
                : admin ? "admin-title" : "title";
        create(c.getInt("rows", 6), Text.title(player, c.getString(titleKey, ""), ph));
        fillHolder(c);

        int start = state.page * perPage;
        ListingDisplay.Mode mode = admin ? ListingDisplay.Mode.ADMIN : ListingDisplay.Mode.BROWSE;
        for (int i = 0; i < slots.size() && start + i < list.size(); i++) {
            Listing l = list.get(start + i);
            put(slots.get(i), plugin.display().render(l, mode, player), e -> onListing(e, l));
        }

        ConfigurationSection b = c.getConfigurationSection("buttons");
        button(b, "info", ph, null, e -> new StaticMenu(plugin, player, "help").open());
        button(b, "search", ph, null, this::onSearch);
        button(b, "sort", ph, Map.of("options", sortOptions(b.getConfigurationSection("sort"))), e -> {
            state.sort = e.getClick().isRightClick() ? state.sort.previous() : state.sort.next();
            state.page = 0;
            open();
        });
        button(b, "filter", ph, Map.of("options", filterOptions(b.getConfigurationSection("filter"))), e -> {
            state.category = e.getClick().isRightClick() ? state.category.previous() : state.category.next();
            state.page = 0;
            open();
        });
        button(b, "close", ph, null, e -> player.closeInventory());
        if (!admin) {
            button(b, "my-items", ph, null, e -> new MyItemsMenu(plugin, player).open());
        }
        button(b, "refresh", ph, null, e -> open());
        if (state.page > 0) {
            button(b, "back", ph, null, e -> {
                state.page--;
                open();
            });
        }
        if (state.page < pages - 1) {
            button(b, "next", ph, null, e -> {
                state.page++;
                open();
            });
        }
    }

    private String limitText() {
        int limit = plugin.service().limitFor(player);
        return limit == Integer.MAX_VALUE ? "\u221e" : String.valueOf(limit);
    }

    private String resultName(List<Listing> list) {
        if (!list.isEmpty()) {
            Material first = list.get(0).item.getType();
            boolean same = true;
            for (Listing l : list) {
                if (l.item.getType() != first) {
                    same = false;
                    break;
                }
            }
            if (same) {
                return ItemText.pretty(first);
            }
        }
        return state.query == null ? "" : state.query;
    }

    private List<Component> sortOptions(ConfigurationSection button) {
        List<Component> out = new ArrayList<>();
        if (button == null) {
            return out;
        }
        for (SortMode mode : SortMode.values()) {
            String name = plugin.configs().menus().getString("sorts." + mode.name() + ".name", mode.name());
            String template = mode == state.sort
                    ? button.getString("option-selected", "<light_purple><name>")
                    : button.getString("option-unselected", "<white><name>");
            out.add(Text.lore(template.replace("<n>", "<name>"), Ph.of().text("name", name)));
        }
        return out;
    }

    private List<Component> filterOptions(ConfigurationSection button) {
        List<Component> out = new ArrayList<>();
        if (button == null) {
            return out;
        }
        for (Category category : Category.values()) {
            String name = plugin.configs().menus().getString("filters." + category.name(), category.name());
            String template = category == state.category
                    ? button.getString("option-selected", "<light_purple><name>")
                    : button.getString("option-unselected", "<white><name>");
            out.add(Text.lore(template.replace("<n>", "<name>"), Ph.of().text("name", name)));
        }
        return out;
    }

    private void onSearch(InventoryClickEvent e) {
        if (e.getClick().isRightClick()) {
            state.query = null;
            state.page = 0;
            open();
            return;
        }
        plugin.prompts().ask(player, "search", Ph.of(), text -> {
            String query = text.trim();
            state.query = query.isEmpty() ? null : query;
            state.page = 0;
            open();
        }, this::open);
    }

    private void onListing(InventoryClickEvent e, Listing clicked) {
        Listing l = plugin.store().get(clicked.id);
        if (l == null || l.status != Status.ACTIVE) {
            plugin.messages().send(player, "listing-unavailable");
            plugin.settings().play(player, "error");
            open();
            return;
        }
        ClickType type = e.getClick();
        if (admin) {
            if (type.isRightClick()) {
                plugin.prompts().ask(player, "admin-price", plugin.service().placeholders(l), text -> {
                    Double price = Formats.parsePrice(text);
                    if (price == null) {
                        plugin.messages().send(player, "invalid-price");
                    } else {
                        plugin.service().adminSetPrice(player, l.id, price);
                    }
                    open();
                }, this::open);
            } else {
                new ConfirmMenu(plugin, player, "admin-remove",
                        plugin.display().render(l, ListingDisplay.Mode.CONFIRM, player),
                        plugin.service().placeholders(l),
                        () -> {
                            plugin.service().adminRemove(player, l.id, false);
                            open();
                        }, this::open).open();
            }
            return;
        }
        if (type == ClickType.DROP || type == ClickType.CONTROL_DROP) {
            if (!player.hasPermission("cauctionhouse.offer")) {
                plugin.messages().send(player, "no-permission");
                return;
            }
            if (!plugin.settings().offersEnabled) {
                plugin.messages().send(player, "offers-disabled");
                return;
            }
            if (l.seller.equals(player.getUniqueId())) {
                plugin.messages().send(player, "own-listing");
                plugin.settings().play(player, "error");
                return;
            }
            plugin.prompts().ask(player, "offer", plugin.service().placeholders(l).merge(plugin.service().globalPlaceholders()), text -> {
                Double price = Formats.parsePrice(text);
                if (price == null) {
                    plugin.messages().send(player, "invalid-price");
                    plugin.settings().play(player, "error");
                    return;
                }
                plugin.service().offer(player, l.id, price);
            }, this::open);
            return;
        }
        if (type.isRightClick()) {
            if (Contents.has(l.item)) {
                new ContentsMenu(plugin, player, l, this::open).open();
            }
            return;
        }
        if (type.isLeftClick()) {
            if (!plugin.settings().allowBuyOwn && l.seller.equals(player.getUniqueId())) {
                plugin.messages().send(player, "own-listing");
                plugin.settings().play(player, "error");
                return;
            }
            new ConfirmMenu(plugin, player, "buy",
                    plugin.display().render(l, ListingDisplay.Mode.CONFIRM, player),
                    plugin.service().placeholders(l),
                    () -> {
                        plugin.service().buy(player, l.id);
                        open();
                    }, this::open).open();
        }
    }
}
