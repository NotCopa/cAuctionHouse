package dev.NoCoPa.cAuctionHouse.sprite;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.text.Ph;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Head texture Base64 values saved by admins, shown in chat as inline head sprites. */
public final class Base64Sprites {

    private static final Pattern SKIN_URL =
            Pattern.compile("\"url\"\\s*:\\s*\"https?://textures\\.minecraft\\.net/texture/[0-9a-fA-F]+\"");

    private final CAuctionHouse plugin;
    private final File file;
    private final List<String> values = new ArrayList<>();

    public Base64Sprites(CAuctionHouse plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "base64.yml");
    }

    public void load() {
        values.clear();
        if (file.exists()) {
            values.addAll(YamlConfiguration.loadConfiguration(file).getStringList("sprites"));
        }
    }

    public void handle(CommandSender sender, String[] args) {
        String action = args.length >= 2 ? args[1].toLowerCase(Locale.ROOT) : "";
        String value = args.length >= 3 ? args[2].trim() : null;
        switch (action) {
            case "add" -> add(sender, value);
            case "remove" -> remove(sender, value);
            case "list" -> list(sender);
            default -> plugin.messages().send(sender, "base64-usage");
        }
    }

    private void add(CommandSender sender, String value) {
        if (value == null) {
            plugin.messages().send(sender, "base64-usage");
            return;
        }
        if (!valid(value)) {
            plugin.messages().send(sender, "base64-invalid");
            return;
        }
        if (values.contains(value)) {
            plugin.messages().send(sender, "base64-exists");
            return;
        }
        values.add(value);
        if (!save()) {
            values.remove(value);
            plugin.messages().send(sender, "base64-save-failed");
            return;
        }
        plugin.messages().send(sender, "base64-added", Ph.of().text("number", values.size()));
        show(sender, values.size(), value);
    }

    private void remove(CommandSender sender, String value) {
        if (value == null) {
            plugin.messages().send(sender, "base64-usage");
            return;
        }
        int index = values.indexOf(value);
        if (index < 0 && value.matches("\\d{1,6}")) {
            index = Integer.parseInt(value) - 1;
        }
        if (index < 0 || index >= values.size()) {
            plugin.messages().send(sender, "base64-not-found");
            return;
        }
        String removed = values.remove(index);
        if (!save()) {
            values.add(index, removed);
            plugin.messages().send(sender, "base64-save-failed");
            return;
        }
        plugin.messages().send(sender, "base64-removed");
    }

    private void list(CommandSender sender) {
        if (values.isEmpty()) {
            plugin.messages().send(sender, "base64-empty");
            return;
        }
        plugin.messages().send(sender, "base64-header", Ph.of().text("count", values.size()));
        for (int i = 0; i < values.size(); i++) {
            show(sender, i + 1, values.get(i));
        }
    }

    static boolean valid(String value) {
        try {
            String json = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
            return SKIN_URL.matcher(json).find();
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    /** The vanilla object text component. The value is validated Base64, so it needs no escaping. */
    private static String json(String value) {
        return "{\"object\":\"player\",\"player\":{\"properties\":[{\"name\":\"textures\",\"value\":\""
                + value + "\"}]},\"hat\":true}";
    }

    private void show(CommandSender sender, int number, String value) {
        if (!valid(value)) {
            plugin.messages().send(sender, "base64-invalid");
            return;
        }
        Component sprite;
        try {
            if (!plugin.sprites().supported()) {
                plugin.messages().send(sender, "base64-unsupported");
                return;
            }
            sprite = GsonComponentSerializer.gson().deserialize(json(value));
        } catch (RuntimeException | LinkageError ex) {
            plugin.getLogger().warning("Could not build head sprite: " + ex.getMessage());
            plugin.messages().send(sender, "base64-unsupported");
            return;
        }
        sender.sendMessage(Component.text()
                .append(Component.text("#" + number + " ", NamedTextColor.GRAY))
                .append(sprite)
                .append(Component.text(" [Copy sprite]", NamedTextColor.AQUA)
                        .clickEvent(ClickEvent.copyToClipboard(json(value))))
                .append(Component.text(" [Copy Base64]", NamedTextColor.YELLOW)
                        .clickEvent(ClickEvent.copyToClipboard(value)))
                .build());
    }

    private boolean save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("sprites", values);
        try {
            yaml.save(file);
            return true;
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save base64.yml: " + ex.getMessage());
            return false;
        }
    }
}
