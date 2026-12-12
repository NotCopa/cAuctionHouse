package dev.NoCoPa.cAuctionHouse.command;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.gui.AuctionMenu;
import dev.NoCoPa.cAuctionHouse.gui.MyItemsMenu;
import dev.NoCoPa.cAuctionHouse.gui.OffersMenu;
import dev.NoCoPa.cAuctionHouse.gui.StaticMenu;
import dev.NoCoPa.cAuctionHouse.model.Listing;
import dev.NoCoPa.cAuctionHouse.model.Status;
import dev.NoCoPa.cAuctionHouse.model.ViewState;
import dev.NoCoPa.cAuctionHouse.text.Formats;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class AhCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of("sell", "search", "view", "help", "myitems");

    private final CAuctionHouse plugin;

    public AhCommand(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "players-only");
            return true;
        }
        if (!player.hasPermission("cauctionhouse.use")) {
            plugin.messages().send(player, "no-permission");
            return true;
        }
        if (args.length == 0) {
            openMain(player, null);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "sell" -> sell(player, args);
            case "search" -> search(player, args);
            case "help" -> new StaticMenu(plugin, player, "help").open();
            case "myitems", "items" -> new MyItemsMenu(plugin, player).open();
            case "offers" -> offers(player, args);
            case "view" -> view(player, args);
            default -> plugin.messages().send(player, "unknown-command");
        }
        return true;
    }

    private void openMain(Player player, String query) {
        ViewState state = plugin.sessions().get(player);
        state.reset();
        state.query = query;
        new AuctionMenu(plugin, player, state, false).open();
    }

    private void sell(Player player, String[] args) {
        if (!player.hasPermission("cauctionhouse.sell")) {
            plugin.messages().send(player, "no-permission");
            return;
        }
        if (args.length < 2) {
            plugin.messages().send(player, "usage-sell");
            return;
        }
        Double price = Formats.parsePrice(args[1]);
        if (price == null) {
            plugin.messages().send(player, "invalid-price");
            return;
        }
        Integer amount = null;
        if (args.length >= 3) {
            try {
                amount = Integer.parseInt(args[2]);
            } catch (NumberFormatException ex) {
                plugin.messages().send(player, "invalid-amount");
                return;
            }
        }
        plugin.service().sell(player, price, amount);
    }

    private void search(Player player, String[] args) {
        if (args.length < 2) {
            plugin.prompts().ask(player, "search", Ph.of(), text -> {
                String query = text.trim();
                openMain(player, query.isEmpty() ? null : query);
            }, () -> { });
            return;
        }
        openMain(player, String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
    }

    private void view(Player player, String[] args) {
        if (!player.hasPermission("cauctionhouse.view")) {
            plugin.messages().send(player, "no-permission");
            return;
        }
        if (args.length < 2) {
            plugin.messages().send(player, "usage-view");
            return;
        }
        String name = args[1];
        UUID id = null;
        String display = name;
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            id = online.getUniqueId();
            display = online.getName();
        } else {
            for (Listing l : plugin.store().all()) {
                if (l.sellerName.equalsIgnoreCase(name)) {
                    id = l.seller;
                    display = l.sellerName;
                    break;
                }
            }
        }
        if (id == null) {
            OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
            if (cached != null) {
                id = cached.getUniqueId();
                display = cached.getName() != null ? cached.getName() : name;
            }
        }
        if (id == null) {
            plugin.messages().send(player, "view-unknown", Ph.of().text("player", name));
            return;
        }
        if (plugin.service().stats(id).active() == 0) {
            plugin.messages().send(player, "view-empty", Ph.of().text("player", display));
            return;
        }
        ViewState state = plugin.sessions().get(player);
        state.reset();
        state.seller = id;
        state.sellerName = display;
        new AuctionMenu(plugin, player, state, false).open();
    }

    private void offers(Player player, String[] args) {
        if (args.length < 2) {
            new MyItemsMenu(plugin, player).open();
            return;
        }
        try {
            Listing l = plugin.store().get(Integer.parseInt(args[1]));
            if (l == null || l.status != Status.ACTIVE || !l.seller.equals(player.getUniqueId())) {
                plugin.messages().send(player, "listing-unavailable");
                return;
            }
            new OffersMenu(plugin, player, l.id).open();
        } catch (NumberFormatException ex) {
            plugin.messages().send(player, "listing-unavailable");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : SUBS) {
                if (sub.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(sub);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("search")) {
            String typed = args[1].toLowerCase(Locale.ROOT);
            for (Listing l : plugin.store().all()) {
                if (l.status != Status.ACTIVE) {
                    continue;
                }
                String key = l.item.getType().getKey().getKey();
                if (key.contains(typed) && !out.contains(key)) {
                    out.add(key);
                }
                if (out.size() >= 40) {
                    break;
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("view")) {
            String typed = args[1].toLowerCase(Locale.ROOT);
            for (Listing l : plugin.store().all()) {
                if (l.status == Status.ACTIVE && l.sellerName.toLowerCase(Locale.ROOT).startsWith(typed)
                        && !out.contains(l.sellerName)) {
                    out.add(l.sellerName);
                }
                if (out.size() >= 40) {
                    break;
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("sell")) {
            out.addAll(List.of("100", "1k", "10k", "1m"));
        }
        return out;
    }
}
