package dev.NoCoPa.cAuctionHouse.model;

import org.bukkit.Material;

public enum Category {
    ALL,
    FOOD,
    ARMOR,
    TOOLS,
    BLOCKS,
    MISC;

    public boolean matches(Material material) {
        if (this == ALL) {
            return true;
        }
        return of(material) == this;
    }

    public static Category of(Material material) {
        if (material.isEdible()) {
            return FOOD;
        }
        String n = material.name();
        if (n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE") || n.endsWith("_LEGGINGS") || n.endsWith("_BOOTS")
                || material == Material.ELYTRA || material == Material.SHIELD) {
            return ARMOR;
        }
        if (n.endsWith("_PICKAXE") || n.endsWith("_AXE") || n.endsWith("_SHOVEL") || n.endsWith("_HOE")
                || n.endsWith("_SWORD") || material == Material.BOW || material == Material.CROSSBOW
                || material == Material.TRIDENT || material == Material.MACE || material == Material.FISHING_ROD
                || material == Material.SHEARS || material == Material.FLINT_AND_STEEL) {
            return TOOLS;
        }
        if (material.isBlock()) {
            return BLOCKS;
        }
        return MISC;
    }

    public Category next() {
        Category[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public Category previous() {
        Category[] all = values();
        return all[(ordinal() + all.length - 1) % all.length];
    }
}
