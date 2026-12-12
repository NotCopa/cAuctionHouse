package dev.NoCoPa.cAuctionHouse.gui;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import dev.NoCoPa.cAuctionHouse.text.Text;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ConfirmMenu extends Menu {

    private final String type;
    private final ItemStack display;
    private final Ph ph;
    private final Runnable onConfirm;
    private final Runnable onCancel;
    private boolean used;

    public ConfirmMenu(CAuctionHouse plugin, Player player, String type, ItemStack display, Ph ph,
                       Runnable onConfirm, Runnable onCancel) {
        super(plugin, player);
        this.type = type;
        this.display = display;
        this.ph = ph;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    @Override
    protected void render() {
        ConfigurationSection c = menu("confirm");
        create(c.getInt("rows", 6), Text.title(player, c.getString("titles." + type, "Confirm"), ph));
        fillHolder(c);
        put(c.getInt("item-slot", 22), display);
        ConfigurationSection b = c.getConfigurationSection("buttons");
        button(b, "confirm", ph, null, e -> {
            if (used) {
                return;
            }
            used = true;
            onConfirm.run();
        });
        button(b, "cancel", ph, null, e -> {
            if (used) {
                return;
            }
            used = true;
            onCancel.run();
        });
        button(b, "info", ph, null, null);
    }
}
