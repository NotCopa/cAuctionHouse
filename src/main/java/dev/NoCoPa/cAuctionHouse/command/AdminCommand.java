package dev.NoCoPa.cAuctionHouse.command;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.gui.AuctionMenu;
import dev.NoCoPa.cAuctionHouse.gui.SpritesMenu;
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
import java.util.Map;

public final class AdminCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of("help", "reload", "manage", "sprites", "list", "info", "remove", "setprice", "clear", "base64");

    private final CAuctionHouse plugin;

    public AdminCommand(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("cauctionhouse.admin")) {
            plugin.messages().send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            plugin.messages().send(sender, "admin-help");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help" -> plugin.messages().send(sender, "admin-help");
            case "reload" -> {
                plugin.reloadAll();
                plugin.messages().send(sender, "admin-reloaded");
                plugin.actionLog().log("RELOAD", sender.getName(),
                        sender instanceof Player p ? p.getUniqueId() : null, Map.of());
            }
            case "manage" -> {
                if (sender instanceof Player player) {
                    ViewState state = new ViewState();
                    new AuctionMenu(plugin, player, state, true).open();
                } else {
                    plugin.messages().send(sender, "players-only");
                }
            }
            case "sprites" -> {
                if (sender instanceof Player player) {
                    new SpritesMenu(plugin, player).open();
                } else {
                    plugin.messages().send(sender, "players-only");
                }
            }
            case "list" -> list(sender, args);
            case "info" -> info(sender, args);
            case "remove" -> {
                Integer id = id(sender, args);
                if (id != null) {
                    plugin.service().adminRemove(sender, id, false);
                }
            }
            case "setprice" -> {
                Integer id = id(sender, args);
                if (id == null) {
                    return true;
                }
                Double price = args.length >= 3 ? Formats.parsePrice(args[2]) : null;
                if (price == null) {
                    plugin.messages().send(sender, "invalid-price");
                    return true;
                }
                plugin.service().adminSetPrice(sender, id, price);
            }
            case "clear" -> {
                if (args.length < 2) {
                    plugin.messages().send(sender, "admin-help");
                    return true;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                int count = plugin.service().adminClear(sender, target.getUniqueId());
                plugin.messages().send(sender, "admin-cleared",
                        Ph.of().text("player", args[1]).text("count", count));
            }
            case "base64" -> plugin.base64().handle(sender, args);
            default -> plugin.messages().send(sender, "admin-help");
        }
        return true;
    }

    private Integer id(CommandSender sender, String[] args) {
        if (args.length < 2) {
            plugin.messages().send(sender, "admin-help");
            return null;
        }
        try {
            return Integer.parseInt(args[1]);
        } catch (NumberFormatException ex) {
            plugin.messages().send(sender, "admin-not-found");
            return null;
        }
    }

    private void list(CommandSender sender, String[] args) {
        List<Listing> matches = new ArrayList<>();
        String filter = args.length >= 2 ? args[1] : null;
        for (Listing l : plugin.store().all()) {
            if (filter == null || l.sellerName.equalsIgnoreCase(filter)) {
                matches.add(l);
            }
        }
        plugin.messages().send(sender, "admin-list-header", Ph.of().text("count", matches.size()));
        int shown = 0;
        for (Listing l : matches) {
            if (shown++ >= 30) {
                break;
            }
            plugin.messages().send(sender, "admin-list-line",
                    plugin.service().placeholders(l).text("status", l.status.name()));
        }
    }

    private void info(CommandSender sender, String[] args) {
        Integer id = id(sender, args);
        if (id == null) {
            return;
        }
        Listing l = plugin.store().get(id);
        if (l == null) {
            plugin.messages().send(sender, "admin-not-found");
            return;
        }
        plugin.messages().send(sender, "admin-info", plugin.service().placeholders(l)
                .text("status", l.status.name())
                .text("reason", l.reason.name())
                .text("seller-uuid", l.seller.toString()));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("cauctionhouse.admin")) {
            return out;
        }
        if (args.length == 1) {
            for (String sub : SUBS) {
                if (sub.startsWith(args[0].toLowerCase(Locale.ROOT))) {
                    out.add(sub);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("base64")) {
            for (String action : List.of("add", "remove", "list")) {
                if (action.startsWith(args[1].toLowerCase(Locale.ROOT))) {
                    out.add(action);
                }
            }
        } else if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("remove") || sub.equals("setprice") || sub.equals("info")) {
                for (Listing l : plugin.store().all()) {
                    String id = String.valueOf(l.id);
                    if (id.startsWith(args[1])) {
                        out.add(id);
                    }
                    if (out.size() >= 40) {
                        break;
                    }
                }
            } else if (sub.equals("list") || sub.equals("clear")) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (p.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) {
                        out.add(p.getName());
                    }
                }
                for (Listing l : plugin.store().all()) {
                    if (l.sellerName.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))
                            && !out.contains(l.sellerName)) {
                        out.add(l.sellerName);
                    }
                    if (out.size() >= 40) {
                        break;
                    }
                }
            }
        }
        return out;
    }
}
