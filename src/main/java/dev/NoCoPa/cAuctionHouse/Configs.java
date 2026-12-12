package dev.NoCoPa.cAuctionHouse;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;

public final class Configs {

    private static final int VERSION = 2;
    private static final List<String> FILES = List.of("config.yml", "messages.yml", "menus.yml", "dialogs.yml");
    /** Settings kept when old files are replaced by the new defaults. */
    private static final List<String> CARRY = List.of(
            "auction.duration-hours", "auction.default-max-listings", "auction.min-price", "auction.max-price",
            "auction.tax-percent", "auction.allow-buy-own", "auction.admin-return-removed-items",
            "auction.blacklist.materials", "auction.blacklist.name-contains", "auction.blacklist.lore-contains",
            "offers.enabled", "offers.max-per-listing", "offers.clear-on-price-change",
            "date.calendar", "date.timezone", "date.format", "duration.format", "duration.expired",
            "price.pattern", "price.prefix", "price.suffix", "contents.max-lines", "contents.hide-native-tooltip",
            "search.mode", "search.match-lore", "logging.enabled", "logging.file", "logging.date-format",
            "storage.autosave-seconds", "tasks.expire-check-seconds", "tasks.join-notice-delay-ticks");

    private final CAuctionHouse plugin;
    private FileConfiguration main;
    private FileConfiguration messages;
    private FileConfiguration menus;
    private FileConfiguration dialogs;

    public Configs(CAuctionHouse plugin) {
        this.plugin = plugin;
    }

    public void load() {
        migrate();
        main = read("config.yml");
        messages = read("messages.yml");
        menus = read("menus.yml");
        upgradeMenus();
        dialogs = read("dialogs.yml");
    }

    /** Files from 1.0.0 contain the broken sprite tags, so they are backed up and replaced once. */
    private void migrate() {
        File config = new File(plugin.getDataFolder(), "config.yml");
        if (!config.exists()) {
            return;
        }
        YamlConfiguration old = YamlConfiguration.loadConfiguration(config);
        int version = old.getInt("config-version", 1);
        if (version >= VERSION) {
            return;
        }
        File backup = new File(plugin.getDataFolder(), "backup-config-v" + version);
        if (!backup.exists() && !backup.mkdirs()) {
            plugin.getLogger().warning("Could not create " + backup.getName() + ", keeping the old files.");
            return;
        }
        for (String name : FILES) {
            File file = new File(plugin.getDataFolder(), name);
            if (file.exists()) {
                try {
                    Files.move(file.toPath(), new File(backup, name).toPath(), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ex) {
                    plugin.getLogger().warning("Could not back up " + name + ": " + ex.getMessage());
                }
            }
        }
        plugin.saveResource("config.yml", false);
        YamlConfiguration fresh = YamlConfiguration.loadConfiguration(config);
        for (String path : CARRY) {
            if (old.contains(path)) {
                fresh.set(path, old.get(path));
            }
        }
        try {
            fresh.save(config);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save config.yml: " + ex.getMessage());
        }
        plugin.getLogger().info("Updated the configuration files to version " + VERSION
                + ". Your old files are in " + backup.getName() + ".");
    }

    /** One time fix of menus.yml files written by 1.0.1, keeping every other customisation. */
    private void upgradeMenus() {
        if (menus.contains("menus-version", true)) {
            return;
        }
        for (String key : menus.getKeys(true)) {
            Object value = menus.get(key);
            if (key.endsWith("accent.material") && "LIGHT_BLUE_STAINED_GLASS_PANE".equalsIgnoreCase(String.valueOf(value))) {
                menus.set(key, "GRAY_STAINED_GLASS_PANE");
            } else if ((key.endsWith(".option-selected") || key.endsWith(".option-unselected"))
                    && value instanceof String text) {
                menus.set(key, text.replace("<n>", "<name>"));
            }
        }
        menus.set("menus-version", 2);
        try {
            ((YamlConfiguration) menus).save(new File(plugin.getDataFolder(), "menus.yml"));
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not update menus.yml: " + ex.getMessage());
        }
    }

    private FileConfiguration read(String name) {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) {
            plugin.saveResource(name, false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        InputStream stream = plugin.getResource(name);
        if (stream != null) {
            config.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8)));
            config.options().copyDefaults(true);
        }
        return config;
    }

    public FileConfiguration main() {
        return main;
    }

    public FileConfiguration messages() {
        return messages;
    }

    public FileConfiguration menus() {
        return menus;
    }

    public FileConfiguration dialogs() {
        return dialogs;
    }
}
