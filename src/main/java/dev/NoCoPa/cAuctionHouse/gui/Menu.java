package dev.NoCoPa.cAuctionHouse.gui;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public abstract class Menu implements InventoryHolder {

    protected final CAuctionHouse plugin;
    protected final Player player;
    protected Inventory inventory;
    private final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();

    protected Menu(CAuctionHouse plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    protected abstract void render();

    public final void open() {
        render();
        player.openInventory(inventory);
    }

    protected final void create(int rows, Component title) {
        inventory = Bukkit.createInventory(this, Math.max(1, Math.min(6, rows)) * 9, title);
        actions.clear();
    }

    protected final ConfigurationSection menu(String key) {
        return plugin.configs().menus().getConfigurationSection(key);
    }

    protected final void put(int slot, ItemStack item) {
        if (slot >= 0 && slot < inventory.getSize()) {
            inventory.setItem(slot, item);
        }
    }

    protected final void put(int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        if (slot >= 0 && slot < inventory.getSize()) {
            inventory.setItem(slot, item);
            if (action != null) {
                actions.put(slot, action);
            }
        }
    }

    protected final void fillHolder(ConfigurationSection menu) {
        fill(menu.getConfigurationSection("holder"));
        fill(menu.getConfigurationSection("accent"));
    }

    private void fill(ConfigurationSection section) {
        if (section == null) {
            return;
        }
        String material = section.getString("material", "GRAY_STAINED_GLASS_PANE");
        if (material.isBlank() || material.equalsIgnoreCase("AIR") || material.equalsIgnoreCase("NONE")) {
            return;
        }
        ItemStack item = plugin.menuItems().holder(section);
        for (int slot : Slots.parse(section.getList("slots"))) {
            put(slot, item);
        }
    }

    protected final void button(ConfigurationSection buttons, String key, Ph ph,
                                Map<String, List<Component>> multi, Consumer<InventoryClickEvent> action) {
        if (buttons == null) {
            return;
        }
        ConfigurationSection s = buttons.getConfigurationSection(key);
        if (s == null) {
            return;
        }
        put(s.getInt("slot", 0), plugin.menuItems().build(s, player, ph, multi), action);
    }

    public final void click(InventoryClickEvent event) {
        Consumer<InventoryClickEvent> action = actions.get(event.getRawSlot());
        if (action != null) {
            plugin.settings().play(player, "click");
            action.accept(event);
        }
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
