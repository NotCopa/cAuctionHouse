package dev.NoCoPa.cAuctionHouse.gui;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.sprite.SpriteRegistry;
import dev.NoCoPa.cAuctionHouse.sprite.SpriteRegistry.Kind;
import dev.NoCoPa.cAuctionHouse.sprite.SpriteRegistry.Sprite;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import dev.NoCoPa.cAuctionHouse.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /ahadmin sprites: browse every vanilla sprite (items atlas, blocks atlas, or every material with the sprite
 * the plugin resolved for it). Click an entry to copy its tag.
 */
public final class SpritesMenu extends Menu {

    private record Entry(Sprite sprite, Material material, String label) {
    }

    private Kind kind = Kind.MATERIALS;
    private String query;
    private int page;

    public SpritesMenu(CAuctionHouse plugin, Player player) {
        super(plugin, player);
    }

    @Override
    protected void render() {
        ConfigurationSection c = menu("sprites");
        SpriteRegistry registry = plugin.sprites();
        List<Entry> entries = entries(registry);
        List<Integer> slots = Slots.parse(c.getList("item-slots"));
        int perPage = Math.max(1, slots.size());
        int pages = Math.max(1, (entries.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        Ph ph = Ph.of()
                .text("page", page + 1)
                .text("pages", pages)
                .text("total", entries.size())
                .text("mode", c.getString("modes." + kind.name(), kind.name()))
                .text("query", query == null ? "" : query)
                .text("atlas", registry.itemAtlas())
                .text("supported", registry.supported());
        create(c.getInt("rows", 6), Text.title(player, c.getString("title", ""), ph));
        fillHolder(c);

        ConfigurationSection entry = c.getConfigurationSection("entry");
        int start = page * perPage;
        for (int i = 0; i < slots.size() && start + i < entries.size(); i++) {
            Entry e = entries.get(start + i);
            Ph ep = Ph.of()
                    .text("path", e.sprite() == null ? "-" : e.sprite().path())
                    .text("atlas", e.sprite() == null ? "-" : e.sprite().atlas())
                    .text("tag", e.sprite() == null ? "-" : e.sprite().tag())
                    .text("label", e.label())
                    .parsed("icon", e.sprite() == null ? "" : e.sprite().tag())
                    .parsed("state", c.getString(e.sprite() == null ? "state-missing" : "state-ok", ""));
            Material icon = e.material() != null ? e.material() : Material.PAPER;
            ItemStack item = plugin.menuItems().build(entry, player, ep, null, icon);
            put(slots.get(i), item, ev -> copy(e));
        }

        ConfigurationSection b = c.getConfigurationSection("buttons");
        button(b, "info", ph.merge(Ph.of().text("resolved", registry.resolvedCount())), null, null);
        button(b, "mode", ph, null, ev -> {
            kind = kind.next();
            page = 0;
            open();
        });
        button(b, "search", ph, null, this::onSearch);
        button(b, "close", ph, null, ev -> player.closeInventory());
        if (page > 0) {
            button(b, "previous", ph, null, ev -> {
                page--;
                open();
            });
        }
        if (page < pages - 1) {
            button(b, "next", ph, null, ev -> {
                page++;
                open();
            });
        }
    }

    private List<Entry> entries(SpriteRegistry registry) {
        List<Entry> out = new ArrayList<>();
        String q = query == null ? null : query.toLowerCase(Locale.ROOT);
        if (kind == Kind.MATERIALS) {
            for (Material material : registry.materials()) {
                String key = material.getKey().getKey();
                if (q != null && !key.contains(q)) {
                    continue;
                }
                out.add(new Entry(registry.resolve(material), material, key));
            }
        } else {
            for (Sprite sprite : registry.list(kind)) {
                if (q != null && !sprite.path().toLowerCase(Locale.ROOT).contains(q)) {
                    continue;
                }
                out.add(new Entry(sprite, registry.materialOf(sprite), sprite.path()));
            }
        }
        return out;
    }

    private void onSearch(InventoryClickEvent e) {
        if (e.getClick().isRightClick()) {
            query = null;
            page = 0;
            open();
            return;
        }
        plugin.prompts().ask(player, "sprite-search", Ph.of(), text -> {
            String value = text.trim();
            query = value.isEmpty() ? null : value;
            page = 0;
            open();
        }, this::open);
    }

    private void copy(Entry entry) {
        if (entry.sprite() == null) {
            plugin.messages().send(player, "sprite-missing", Ph.of().text("name", entry.label()));
            plugin.settings().play(player, "error");
            return;
        }
        Ph ph = Ph.of()
                .text("name", entry.label())
                .text("tag", entry.sprite().tag())
                .parsed("icon", entry.sprite().tag());
        Component line = Text.parse(player, plugin.configs().messages().getString("sprite-copy", "<tag>"), ph)
                .clickEvent(ClickEvent.copyToClipboard(entry.sprite().tag()));
        player.sendMessage(line);
        plugin.settings().play(player, "success");
    }
}
