package dev.NoCoPa.cAuctionHouse.listener;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.model.Notice;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.List;

public final class JoinListener implements Listener {

    private final CAuctionHouse plugin;

    public JoinListener(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            List<Notice> notices = plugin.store().takeNotices(player.getUniqueId());
            for (Notice notice : notices) {
                plugin.messages().send(player, notice.key(), Ph.fromRaw(notice.args()));
            }
            int returned = plugin.service().returnedOf(player.getUniqueId()).size();
            int offers = plugin.service().pendingOffers(player.getUniqueId());
            if (returned > 0 || offers > 0) {
                plugin.messages().send(player, "join-summary",
                        Ph.of().text("returned", returned).text("offers", offers));
            }
            if (!notices.isEmpty()) {
                plugin.settings().play(player, "notify");
            }
        }, plugin.settings().joinNoticeDelayTicks);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.sessions().remove(event.getPlayer());
    }
}
