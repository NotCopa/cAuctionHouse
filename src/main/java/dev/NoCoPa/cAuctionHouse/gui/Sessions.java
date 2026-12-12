package dev.NoCoPa.cAuctionHouse.gui;

import dev.NoCoPa.cAuctionHouse.model.ViewState;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Sessions {

    private final Map<UUID, ViewState> states = new HashMap<>();

    public ViewState get(Player player) {
        return states.computeIfAbsent(player.getUniqueId(), k -> new ViewState());
    }

    public void remove(Player player) {
        states.remove(player.getUniqueId());
    }
}
