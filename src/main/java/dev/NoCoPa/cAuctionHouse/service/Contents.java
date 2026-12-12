package dev.NoCoPa.cAuctionHouse.service;

import org.bukkit.block.Container;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class Contents {

    public record Entry(ItemStack item, int amount) {
    }

    private Contents() {
    }

    public static List<ItemStack> stacks(ItemStack item) {
        List<ItemStack> out = new ArrayList<>();
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof BlockStateMeta bsm && bsm.hasBlockState()) {
            if (bsm.getBlockState() instanceof Container container) {
                for (ItemStack s : container.getSnapshotInventory().getContents()) {
                    if (s != null && !s.getType().isAir()) {
                        out.add(s);
                    }
                }
            }
        } else if (meta instanceof BundleMeta bundle) {
            for (ItemStack s : bundle.getItems()) {
                if (s != null && !s.getType().isAir()) {
                    out.add(s);
                }
            }
        }
        return out;
    }

    public static List<Entry> merged(ItemStack item) {
        List<Entry> out = new ArrayList<>();
        for (ItemStack stack : stacks(item)) {
            boolean found = false;
            for (int i = 0; i < out.size(); i++) {
                Entry entry = out.get(i);
                if (entry.item().isSimilar(stack)) {
                    out.set(i, new Entry(entry.item(), entry.amount() + stack.getAmount()));
                    found = true;
                    break;
                }
            }
            if (!found) {
                out.add(new Entry(stack.clone(), stack.getAmount()));
            }
        }
        return out;
    }

    public static boolean has(ItemStack item) {
        return !stacks(item).isEmpty();
    }
}
