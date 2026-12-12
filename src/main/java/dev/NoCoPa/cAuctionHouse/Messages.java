package dev.NoCoPa.cAuctionHouse;

import dev.NoCoPa.cAuctionHouse.text.Ph;
import dev.NoCoPa.cAuctionHouse.text.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.title.Title;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * Every message is a string or a list in messages.yml. A line can start with a type:
 * [chat] (default), [actionbar], [title] (title || subtitle) or [none] to silence it.
 */
public final class Messages {

    private final CAuctionHouse plugin;

    public Messages(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    public void send(CommandSender to, String key, Ph ph) {
        FileConfiguration file = plugin.configs().messages();
        List<String> lines = file.isList(key) ? file.getStringList(key) : List.of(file.getString(key, key));
        TagResolver resolver = TagResolver.resolver(
                Placeholder.parsed("prefix", Text.legacy(file.getString("prefix", ""))),
                ph.resolver());
        Player player = to instanceof Player p ? p : null;
        for (String line : lines) {
            deliver(to, player, line, resolver);
        }
    }

    public void send(CommandSender to, String key) {
        send(to, key, Ph.of());
    }

    private void deliver(CommandSender to, Player player, String line, TagResolver resolver) {
        String type = "chat";
        String body = line;
        if (line.startsWith("[")) {
            int end = line.indexOf(']');
            if (end > 1) {
                String tag = line.substring(1, end).toLowerCase(Locale.ROOT);
                if (tag.equals("chat") || tag.equals("actionbar") || tag.equals("title") || tag.equals("none")) {
                    type = tag;
                    body = line.substring(end + 1).stripLeading();
                }
            }
        }
        if (type.equals("none") || body.isBlank()) {
            return;
        }
        switch (type) {
            case "actionbar" -> {
                Component component = Text.parse(player, body, resolver);
                if (player != null) {
                    player.sendActionBar(component);
                } else {
                    to.sendMessage(component);
                }
            }
            case "title" -> {
                String[] parts = body.split("\\|\\|", 2);
                Component main = Text.parse(player, parts[0].trim(), resolver);
                Component sub = parts.length > 1 ? Text.parse(player, parts[1].trim(), resolver) : Component.empty();
                if (player != null) {
                    player.showTitle(Title.title(main, sub));
                } else {
                    to.sendMessage(main);
                }
            }
            default -> to.sendMessage(Text.parse(player, body, resolver));
        }
    }
}
