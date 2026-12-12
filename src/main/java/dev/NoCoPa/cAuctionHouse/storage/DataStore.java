package dev.NoCoPa.cAuctionHouse.storage;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.model.Listing;
import dev.NoCoPa.cAuctionHouse.model.Notice;
import dev.NoCoPa.cAuctionHouse.model.Offer;
import dev.NoCoPa.cAuctionHouse.model.Reason;
import dev.NoCoPa.cAuctionHouse.model.Status;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DataStore {

    private final CAuctionHouse plugin;
    private final File file;
    private final Map<Integer, Listing> listings = new ConcurrentHashMap<>();
    private final Map<UUID, List<Notice>> notices = new HashMap<>();
    private final Object ioLock = new Object();
    private int nextListing = 1;
    private int nextOffer = 1;
    private volatile boolean dirty;
    private volatile int revision;

    public DataStore(CAuctionHouse plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void load() {
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        nextListing = yaml.getInt("next-listing", 1);
        nextOffer = yaml.getInt("next-offer", 1);
        ConfigurationSection section = yaml.getConfigurationSection("listings");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                ConfigurationSection s = section.getConfigurationSection(key);
                if (s == null) {
                    continue;
                }
                try {
                    Listing l = new Listing(
                            Integer.parseInt(key),
                            UUID.fromString(s.getString("seller", "")),
                            s.getString("seller-name", "Unknown"),
                            decode(s.getString("item", "")),
                            s.getDouble("price"),
                            s.getLong("created"),
                            s.getLong("expires"));
                    l.status = Status.valueOf(s.getString("status", "ACTIVE"));
                    l.reason = Reason.valueOf(s.getString("reason", "EXPIRED"));
                    ConfigurationSection offers = s.getConfigurationSection("offers");
                    if (offers != null) {
                        for (String offerKey : offers.getKeys(false)) {
                            ConfigurationSection o = offers.getConfigurationSection(offerKey);
                            if (o == null) {
                                continue;
                            }
                            l.offers.add(new Offer(
                                    Integer.parseInt(offerKey),
                                    UUID.fromString(o.getString("bidder", "")),
                                    o.getString("name", "Unknown"),
                                    o.getDouble("price"),
                                    o.getLong("time")));
                        }
                    }
                    listings.put(l.id, l);
                    nextListing = Math.max(nextListing, l.id + 1);
                } catch (Exception ex) {
                    plugin.getLogger().warning("Skipped unreadable listing " + key + ": " + ex.getMessage());
                }
            }
        }
        ConfigurationSection noticeSection = yaml.getConfigurationSection("notices");
        if (noticeSection != null) {
            for (String key : noticeSection.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(key);
                    List<Notice> list = new ArrayList<>();
                    for (Map<?, ?> map : noticeSection.getMapList(key)) {
                        Object noticeKey = map.get("key");
                        if (noticeKey == null) {
                            continue;
                        }
                        Map<String, String> args = new LinkedHashMap<>();
                        Object rawArgs = map.get("args");
                        if (rawArgs instanceof Map<?, ?> argMap) {
                            for (Map.Entry<?, ?> entry : argMap.entrySet()) {
                                args.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                            }
                        }
                        list.add(new Notice(String.valueOf(noticeKey), args));
                    }
                    notices.put(id, list);
                } catch (IllegalArgumentException ignored) {
                    plugin.getLogger().warning("Skipped notices for " + key);
                }
            }
        }
    }

    public Collection<Listing> all() {
        return listings.values();
    }

    public Listing get(int id) {
        return listings.get(id);
    }

    public void add(Listing listing) {
        listings.put(listing.id, listing);
        touch();
    }

    public void remove(int id) {
        listings.remove(id);
        touch();
    }

    public int nextListingId() {
        touch();
        return nextListing++;
    }

    public int nextOfferId() {
        touch();
        return nextOffer++;
    }

    public void markDirty() {
        touch();
    }

    public void addNotice(UUID player, Notice notice) {
        notices.computeIfAbsent(player, k -> new ArrayList<>()).add(notice);
        touch();
    }

    public List<Notice> takeNotices(UUID player) {
        List<Notice> list = notices.remove(player);
        if (list != null) {
            touch();
            return list;
        }
        return List.of();
    }

    private void touch() {
        dirty = true;
        revision++;
    }

    /** Changes with every modification, lets callers cache anything derived from the listings. */
    public int revision() {
        return revision;
    }

    public void flush(boolean sync) {
        if (!dirty) {
            return;
        }
        dirty = false;
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("next-listing", nextListing);
        yaml.set("next-offer", nextOffer);
        for (Listing l : listings.values()) {
            String base = "listings." + l.id;
            yaml.set(base + ".seller", l.seller.toString());
            yaml.set(base + ".seller-name", l.sellerName);
            if (l.encoded == null) {
                l.encoded = encode(l.item);
            }
            yaml.set(base + ".item", l.encoded);
            yaml.set(base + ".price", l.price);
            yaml.set(base + ".created", l.created);
            yaml.set(base + ".expires", l.expires);
            yaml.set(base + ".status", l.status.name());
            yaml.set(base + ".reason", l.reason.name());
            for (Offer o : l.offers) {
                String ob = base + ".offers." + o.id;
                yaml.set(ob + ".bidder", o.bidder.toString());
                yaml.set(ob + ".name", o.bidderName);
                yaml.set(ob + ".price", o.price);
                yaml.set(ob + ".time", o.time);
            }
        }
        for (Map.Entry<UUID, List<Notice>> entry : notices.entrySet()) {
            List<Map<String, Object>> list = new ArrayList<>();
            for (Notice n : entry.getValue()) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("key", n.key());
                map.put("args", new LinkedHashMap<>(n.args()));
                list.add(map);
            }
            yaml.set("notices." + entry.getKey(), list);
        }
        String data = yaml.saveToString();
        if (sync) {
            write(data);
        } else {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(data));
        }
    }

    private void write(String data) {
        synchronized (ioLock) {
            try {
                File parent = file.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
                File tmp = new File(parent, file.getName() + ".tmp");
                Files.writeString(tmp.toPath(), data, StandardCharsets.UTF_8);
                try {
                    Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ex) {
                plugin.getLogger().severe("Could not save data: " + ex.getMessage());
            }
        }
    }

    private static String encode(ItemStack item) {
        return Base64.getEncoder().encodeToString(item.serializeAsBytes());
    }

    private static ItemStack decode(String data) {
        return ItemStack.deserializeBytes(Base64.getDecoder().decode(data));
    }
}
