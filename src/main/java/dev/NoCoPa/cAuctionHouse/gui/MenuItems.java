package dev.NoCoPa.cAuctionHouse.gui;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import dev.NoCoPa.cAuctionHouse.text.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class MenuItems {

    private final CAuctionHouse plugin;

    public MenuItems(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    private Material material(String name, Material fallback) {
        if (name == null) {
            return fallback;
        }
        Material material = Material.matchMaterial(name);
        if (material == null || material.isAir() || !material.isItem()) {
            plugin.getLogger().warning("Unknown material in menus.yml: " + name);
            return fallback;
        }
        return material;
    }

    public ItemStack build(ConfigurationSection s, Player viewer, Ph ph, Map<String, List<Component>> multi) {
        return build(s, viewer, ph, multi, null);
    }

    public ItemStack build(ConfigurationSection s, Player viewer, Ph ph, Map<String, List<Component>> multi,
                           Material override) {
        Material type = override != null ? override : material(s.getString("material"), Material.STONE);
        ItemStack item = new ItemStack(type,
                Math.max(1, Math.min(64, s.getInt("amount", 1))));
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        String name = s.getString("name");
        if (name != null) {
            meta.displayName(Text.name(viewer, name, ph));
        }
        List<String> lore = s.getStringList("lore");
        if (!lore.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            Text.addLines(viewer, lines, lore, multi, ph);
            meta.lore(lines);
        }
        if (s.getBoolean("glow", false)) {
            meta.setEnchantmentGlintOverride(true);
        }
        String model = s.getString("item-model", "");
        if (!model.isBlank()) {
            NamespacedKey key = NamespacedKey.fromString(model);
            if (key != null) {
                meta.setItemModel(key);
            }
        }
        if (meta instanceof SkullMeta skull && "viewer".equalsIgnoreCase(s.getString("skull", ""))) {
            skull.setOwningPlayer(viewer);
        }
        meta.addItemFlags(ItemFlag.values());
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack holder(ConfigurationSection s) {
        ItemStack item = new ItemStack(material(s.getString("material"), Material.GRAY_STAINED_GLASS_PANE));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setHideTooltip(true);
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        return item;
    }
}
