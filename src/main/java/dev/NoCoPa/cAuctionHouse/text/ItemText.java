package dev.NoCoPa.cAuctionHouse.text;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Locale;

public final class ItemText {

    private ItemText() {
    }

    public static String pretty(Material material) {
        String[] words = material.name().split("_");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(word.charAt(0)).append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return sb.toString();
    }

    public static String plain(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            if (meta.hasDisplayName() && meta.displayName() != null) {
                String name = Text.plain(meta.displayName());
                if (!name.isBlank()) {
                    return name;
                }
            }
            if (meta.hasItemName()) {
                String name = Text.plain(meta.itemName());
                if (!name.isBlank()) {
                    return name;
                }
            }
        }
        return pretty(item.getType());
    }
}
