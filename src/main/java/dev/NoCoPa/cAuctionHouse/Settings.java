package dev.NoCoPa.cAuctionHouse;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.time.ZoneId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Settings {

    public record SoundSpec(String name, float volume, float pitch) {
    }

    public int durationHours;
    public int defaultMaxListings;
    public double minPrice;
    public double maxPrice;
    public double taxPercent;
    public boolean allowBuyOwn;
    public boolean adminReturnItems;
    public Set<Material> blacklistMaterials = new HashSet<>();
    public List<String> blacklistNames = List.of();
    public List<String> blacklistLore = List.of();

    public boolean offersEnabled;
    public double offerMinPercent;
    public int offerMaxPerListing;
    public boolean offerClearOnPriceChange;

    public boolean spriteEnabled;
    public String spriteItemAtlas;
    public Map<String, String> spriteOverrides = new HashMap<>();

    public boolean jalali;
    public ZoneId zone = ZoneId.of("UTC");
    public String dateFormat;
    public String durationFormat;
    public String expiredText;

    public String pricePattern;
    public String pricePrefix;
    public String priceSuffix;

    public int contentsMaxLines;
    public boolean contentsHideNative;

    public boolean searchWordStart;
    public boolean searchMatchLore;

    public boolean loggingEnabled;
    public String logFile;
    public String logDateFormat;

    public int autosaveSeconds;
    public int expireCheckSeconds;
    public int joinNoticeDelayTicks;

    private final Map<String, SoundSpec> sounds = new HashMap<>();

    public void load(FileConfiguration c) {
        durationHours = Math.max(1, c.getInt("auction.duration-hours", 168));
        defaultMaxListings = Math.max(1, c.getInt("auction.default-max-listings", 10));
        minPrice = Math.max(0.01, c.getDouble("auction.min-price", 1.0));
        maxPrice = Math.max(minPrice, c.getDouble("auction.max-price", 1.0E12));
        taxPercent = Math.max(0.0, Math.min(100.0, c.getDouble("auction.tax-percent", 5.0)));
        allowBuyOwn = c.getBoolean("auction.allow-buy-own", false);
        adminReturnItems = c.getBoolean("auction.admin-return-removed-items", true);

        blacklistMaterials = new HashSet<>();
        for (String name : c.getStringList("auction.blacklist.materials")) {
            Material material = Material.matchMaterial(name);
            if (material != null) {
                blacklistMaterials.add(material);
            }
        }
        blacklistNames = lower(c.getStringList("auction.blacklist.name-contains"));
        blacklistLore = lower(c.getStringList("auction.blacklist.lore-contains"));

        offersEnabled = c.getBoolean("offers.enabled", true);
        offerMinPercent = Math.max(0.0, Math.min(100.0, c.getDouble("offers.min-percent", 30.0)));
        offerMaxPerListing = Math.max(1, Math.min(28, c.getInt("offers.max-per-listing", 20)));
        offerClearOnPriceChange = c.getBoolean("offers.clear-on-price-change", true);

        spriteEnabled = c.getBoolean("sprite.enabled", true);
        spriteItemAtlas = c.getString("sprite.item-atlas", "auto");
        spriteOverrides = new HashMap<>();
        ConfigurationSection overrides = c.getConfigurationSection("sprite.overrides");
        if (overrides != null) {
            for (String key : overrides.getKeys(false)) {
                spriteOverrides.put(key.toLowerCase(Locale.ROOT), overrides.getString(key, ""));
            }
        }

        jalali = c.getString("date.calendar", "JALALI").equalsIgnoreCase("JALALI");
        try {
            zone = ZoneId.of(c.getString("date.timezone", "Asia/Tehran"));
        } catch (Exception ex) {
            zone = ZoneId.of("UTC");
        }
        dateFormat = c.getString("date.format", "{yyyy}/{MM}/{dd} {HH}:{mm}");
        durationFormat = c.getString("duration.format", "{d}d {h}h {m}m {s}s");
        expiredText = c.getString("duration.expired", "Expired");

        pricePattern = c.getString("price.pattern", "#,##0.##");
        pricePrefix = c.getString("price.prefix", "$");
        priceSuffix = c.getString("price.suffix", "");

        contentsMaxLines = Math.max(1, c.getInt("contents.max-lines", 8));
        contentsHideNative = c.getBoolean("contents.hide-native-tooltip", true);

        searchWordStart = c.getString("search.mode", "WORD_START").equalsIgnoreCase("WORD_START");
        searchMatchLore = c.getBoolean("search.match-lore", false);

        loggingEnabled = c.getBoolean("logging.enabled", true);
        logFile = c.getString("logging.file", "logs/auction.yml");
        logDateFormat = c.getString("logging.date-format", "{yyyy}/{MM}/{dd} {HH}:{mm}:{ss}");

        autosaveSeconds = Math.max(5, c.getInt("storage.autosave-seconds", 30));
        expireCheckSeconds = Math.max(5, c.getInt("tasks.expire-check-seconds", 30));
        joinNoticeDelayTicks = Math.max(1, c.getInt("tasks.join-notice-delay-ticks", 40));

        sounds.clear();
        ConfigurationSection s = c.getConfigurationSection("sounds");
        if (s != null) {
            for (String key : s.getKeys(false)) {
                ConfigurationSection e = s.getConfigurationSection(key);
                if (e == null) {
                    continue;
                }
                sounds.put(key, new SoundSpec(
                        e.getString("name", ""),
                        (float) e.getDouble("volume", 1.0),
                        (float) e.getDouble("pitch", 1.0)));
            }
        }
    }

    public void play(Player player, String key) {
        SoundSpec spec = sounds.get(key);
        if (spec == null || spec.name().isBlank()) {
            return;
        }
        player.playSound(player.getLocation(), spec.name(), spec.volume(), spec.pitch());
    }

    private static List<String> lower(List<String> input) {
        return input.stream().map(s -> s.toLowerCase(Locale.ROOT)).toList();
    }
}
