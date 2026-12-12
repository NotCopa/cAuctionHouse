package dev.NoCoPa.cAuctionHouse.gui;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import dev.NoCoPa.cAuctionHouse.text.Text;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.function.Consumer;

public final class StaticMenu extends Menu {

    private final String section;

    public StaticMenu(CAuctionHouse plugin, Player player, String section) {
        super(plugin, player);
        this.section = section;
    }

    @Override
    protected void render() {
        ConfigurationSection c = menu(section);
        Ph ph = plugin.service().globalPlaceholders()
                .text("limit", plugin.service().limitFor(player) == Integer.MAX_VALUE
                        ? "\u221e" : String.valueOf(plugin.service().limitFor(player)));
        create(c.getInt("rows", 5), Text.title(player, c.getString("title", ""), ph));
        fillHolder(c);
        ConfigurationSection items = c.getConfigurationSection("items");
        if (items == null) {
            return;
        }
        for (String key : items.getKeys(false)) {
            ConfigurationSection s = items.getConfigurationSection(key);
            if (s == null) {
                continue;
            }
            put(s.getInt("slot", 0), plugin.menuItems().build(s, player, ph, null), action(s.getString("action", "none")));
        }
    }

    private Consumer<InventoryClickEvent> action(String name) {
        return switch (name.toLowerCase()) {
            case "close" -> e -> player.closeInventory();
            case "main" -> e -> new AuctionMenu(plugin, player, plugin.sessions().get(player), false).open();
            case "my-items" -> e -> new MyItemsMenu(plugin, player).open();
            default -> null;
        };
    }
}
