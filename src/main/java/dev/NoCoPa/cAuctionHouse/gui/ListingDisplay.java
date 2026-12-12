package dev.NoCoPa.cAuctionHouse.gui;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.model.Listing;
import dev.NoCoPa.cAuctionHouse.service.Contents;
import dev.NoCoPa.cAuctionHouse.text.ItemText;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import dev.NoCoPa.cAuctionHouse.text.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

public final class ListingDisplay {

    public enum Mode {
        BROWSE,
        ADMIN,
        MY_ACTIVE,
        MY_RETURNED,
        CONFIRM
    }

    private final CAuctionHouse plugin;

    public ListingDisplay(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    /** A listing that cannot be decorated is still shown (and clickable) with a plain tooltip. */
    public ItemStack render(Listing l, Mode mode, Player viewer) {
        try {
            return decorate(l, mode, viewer);
        } catch (RuntimeException | LinkageError ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not render listing #" + l.id + ", using a plain tooltip", ex);
            return plain(l);
        }
    }

    private ItemStack plain(Listing l) {
        ItemStack item = l.item.clone();
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.lore(List.of(
                    Component.text("Seller: " + l.sellerName),
                    Component.text("Price: " + plugin.formats().price(l.price))));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack decorate(Listing l, Mode mode, Player viewer) {
        ItemStack item = l.item.clone();
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        ConfigurationSection lc = plugin.configs().menus().getConfigurationSection("listing");
        Ph ph = plugin.service().placeholders(l)
                .parsed("reason", plugin.configs().menus().getString("reasons." + l.reason.name(), l.reason.name()));
        List<Contents.Entry> entries = Contents.merged(l.item);
        boolean container = !entries.isEmpty();
        Map<String, List<Component>> multi = new HashMap<>();
        multi.put("contents", contentLines(entries, lc));

        List<Component> lore = new ArrayList<>();
        if (meta.lore() != null) {
            lore.addAll(meta.lore());
        }
        switch (mode) {
            case BROWSE -> {
                add(viewer, lore, lc, "info", multi, ph);
                if (container) {
                    add(viewer, lore, lc, "contents", multi, ph);
                }
                boolean own = l.seller.equals(viewer.getUniqueId());
                add(viewer, lore, lc, own ? "footer-own" : "footer", multi, ph);
                if (container) {
                    add(viewer, lore, lc, "footer-container", multi, ph);
                }
            }
            case ADMIN -> {
                add(viewer, lore, lc, "info", multi, ph);
                if (container) {
                    add(viewer, lore, lc, "contents", multi, ph);
                }
                add(viewer, lore, lc, "footer-admin", multi, ph);
                if (container) {
                    add(viewer, lore, lc, "footer-container", multi, ph);
                }
            }
            case MY_ACTIVE -> {
                add(viewer, lore, lc, "info", multi, ph);
                if (container) {
                    add(viewer, lore, lc, "contents", multi, ph);
                }
                add(viewer, lore, lc, "my-active", multi, ph);
            }
            case MY_RETURNED -> {
                add(viewer, lore, lc, "returned-info", multi, ph);
                if (container) {
                    add(viewer, lore, lc, "contents", multi, ph);
                }
                add(viewer, lore, lc, "my-returned", multi, ph);
            }
            case CONFIRM -> {
                add(viewer, lore, lc, "info", multi, ph);
                if (container) {
                    add(viewer, lore, lc, "contents", multi, ph);
                }
            }
        }
        meta.lore(lore);
        if (container && plugin.settings().contentsHideNative) {
            meta.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        }
        item.setItemMeta(meta);
        return item;
    }

    private void add(Player viewer, List<Component> lore, ConfigurationSection lc, String section,
                     Map<String, List<Component>> multi, Ph ph) {
        Text.addLines(viewer, lore, lc.getStringList("lore." + section), multi, ph);
    }

    private List<Component> contentLines(List<Contents.Entry> entries, ConfigurationSection lc) {
        List<Component> out = new ArrayList<>();
        int max = plugin.settings().contentsMaxLines;
        for (int i = 0; i < entries.size() && i < max; i++) {
            Contents.Entry entry = entries.get(i);
            Ph p = Ph.of()
                    .text("name", ItemText.plain(entry.item()))
                    .text("amount", entry.amount())
                    .parsed("icon", plugin.sprites().tag(entry.item().getType()));
            out.add(Text.lore(lc.getString("contents-line", "<white><name> <gray>x<amount>"), p));
        }
        if (entries.size() > max) {
            out.add(Text.lore(lc.getString("contents-more", "<gray>and <count> more"),
                    Ph.of().text("count", entries.size() - max)));
        }
        return out;
    }
}
