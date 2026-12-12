package dev.NoCoPa.cAuctionHouse.gui;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.model.Listing;
import dev.NoCoPa.cAuctionHouse.service.Contents;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import dev.NoCoPa.cAuctionHouse.text.Text;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class ContentsMenu extends Menu {

    private final Listing listing;
    private final Runnable back;

    public ContentsMenu(CAuctionHouse plugin, Player player, Listing listing, Runnable back) {
        super(plugin, player);
        this.listing = listing;
        this.back = back;
    }

    @Override
    protected void render() {
        ConfigurationSection c = menu("contents");
        Ph ph = plugin.service().placeholders(listing);
        create(c.getInt("rows", 5), Text.title(player, c.getString("title", ""), ph));
        fillHolder(c);
        List<Integer> slots = Slots.parse(c.getList("item-slots"));
        List<ItemStack> stacks = Contents.stacks(listing.item);
        for (int i = 0; i < slots.size() && i < stacks.size(); i++) {
            put(slots.get(i), stacks.get(i).clone());
        }
        button(c.getConfigurationSection("buttons"), "return", ph, null, e -> back.run());
    }
}
