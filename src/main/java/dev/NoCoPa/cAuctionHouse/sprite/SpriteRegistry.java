package dev.NoCoPa.cAuctionHouse.sprite;

import dev.NoCoPa.cAuctionHouse.CAuctionHouse;
import dev.NoCoPa.cAuctionHouse.Settings;
import dev.NoCoPa.cAuctionHouse.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Knows every sprite of the vanilla atlases and maps every Material to the sprite that really exists.
 * Since Minecraft 1.21.11 item sprites live in the "items" atlas, block sprites in the "blocks" atlas.
 */
public final class SpriteRegistry {

    public enum Kind {
        ITEMS,
        BLOCKS,
        MATERIALS;

        public Kind next() {
            Kind[] all = values();
            return all[(ordinal() + 1) % all.length];
        }
    }

    public record Sprite(String atlas, String path) {

        public String tag() {
            return "<sprite:" + atlas + ":" + path + ">";
        }

        public String key() {
            return atlas + ":" + path;
        }
    }

    private static final Map<String, String> SPECIAL = new HashMap<>();

    static {
        SPECIAL.put("tripwire", "i:item/string");
        SPECIAL.put("light", "i:item/light_15");
        SPECIAL.put("fire", "b:block/fire_0");
        SPECIAL.put("soul_fire", "b:block/soul_fire_0");
        SPECIAL.put("suspicious_gravel", "b:block/suspicious_gravel_0");
        SPECIAL.put("suspicious_sand", "b:block/suspicious_sand_0");
        SPECIAL.put("grindstone", "b:block/grindstone_round");
        SPECIAL.put("crafter", "b:block/crafter_north");
        SPECIAL.put("torchflower_crop", "b:block/torchflower_crop_stage1");
        SPECIAL.put("frosted_ice", "b:block/frosted_ice_3");
        SPECIAL.put("trial_spawner", "b:block/trial_spawner_side_inactive");
        SPECIAL.put("vault", "b:block/vault_front_off");
        SPECIAL.put("cocoa", "i:item/cocoa_beans");
        SPECIAL.put("crossbow", "i:item/crossbow_standby");
        SPECIAL.put("chiseled_bookshelf", "b:block/chiseled_bookshelf_occupied");
        SPECIAL.put("calibrated_sculk_sensor", "b:block/calibrated_sculk_sensor_input_side");
        SPECIAL.put("heavy_weighted_pressure_plate", "b:block/iron_block");
        SPECIAL.put("light_weighted_pressure_plate", "b:block/gold_block");
        SPECIAL.put("potted_cactus", "b:block/cactus_side");
        SPECIAL.put("nether_brick_fence", "b:block/nether_bricks");
        SPECIAL.put("moss_carpet", "b:block/moss_block");
        SPECIAL.put("piston_head", "b:block/piston_top");
        SPECIAL.put("moving_piston", "b:block/piston_top");
        SPECIAL.put("sticky_piston", "b:block/piston_top_sticky");
        SPECIAL.put("petrified_oak_slab", "b:block/oak_planks");
        SPECIAL.put("debug_stick", "i:item/stick");
        SPECIAL.put("enchanted_golden_apple", "i:item/golden_apple");
        SPECIAL.put("tipped_arrow", "i:item/arrow");
        SPECIAL.put("bamboo_sapling", "b:block/bamboo_stage0");
        SPECIAL.put("dried_kelp_block", "b:block/dried_kelp_side");
        SPECIAL.put("lectern", "b:block/bookshelf");
        SPECIAL.put("lava_cauldron", "i:item/cauldron");
        SPECIAL.put("water_cauldron", "i:item/cauldron");
        SPECIAL.put("powder_snow_cauldron", "i:item/cauldron");
        SPECIAL.put("water", "b:block/water_still");
        SPECIAL.put("lava", "b:block/lava_still");
        SPECIAL.put("smooth_quartz", "b:block/quartz_block_bottom");
        SPECIAL.put("smooth_quartz_slab", "b:block/quartz_block_bottom");
        SPECIAL.put("smooth_quartz_stairs", "b:block/quartz_block_bottom");
        SPECIAL.put("smooth_sandstone", "b:block/sandstone_top");
        SPECIAL.put("smooth_sandstone_slab", "b:block/sandstone_top");
        SPECIAL.put("smooth_sandstone_stairs", "b:block/sandstone_top");
        SPECIAL.put("smooth_red_sandstone", "b:block/red_sandstone_top");
        SPECIAL.put("smooth_red_sandstone_slab", "b:block/red_sandstone_top");
        SPECIAL.put("smooth_red_sandstone_stairs", "b:block/red_sandstone_top");
    }

    private static final Set<String> TOP_FIRST = Set.of("lilac", "rose_bush", "peony", "tall_seagrass",
            "daylight_detector", "scaffolding", "cartography_table", "big_dripleaf", "small_dripleaf");

    private static final String[] BLOCK_SUFFIXES = {"", "_front", "_side", "_side0", "_stage3", "_top", "_bottom"};

    private final CAuctionHouse plugin;
    private final Set<String> items = new HashSet<>();
    private final Set<String> blocks = new HashSet<>();
    private final Set<String> decorations = new HashSet<>();
    private final List<String> itemList = new ArrayList<>();
    private final List<String> blockList = new ArrayList<>();
    private final Map<Material, Sprite> cache = new EnumMap<>(Material.class);
    private final Set<Material> missing = new HashSet<>();
    private final Map<String, Material> reverse = new HashMap<>();
    private final Map<String, Sprite> overrides = new HashMap<>();
    private boolean supported;
    private String itemAtlas = "items";
    private boolean reverseBuilt;

    public SpriteRegistry(CAuctionHouse plugin) {
        this.plugin = plugin;
        read("sprites/items.txt", items, itemList, "item/");
        read("sprites/blocks.txt", blocks, blockList, "block/");
        read("sprites/map_decorations.txt", decorations, null, null);
        Collections.sort(itemList);
        Collections.sort(blockList);
    }

    private void read(String resource, Set<String> set, List<String> list, String listPrefix) {
        try (InputStream in = plugin.getResource(resource)) {
            if (in == null) {
                plugin.getLogger().warning("Missing bundled resource " + resource);
                return;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                set.add(line);
                if (list != null && line.startsWith(listPrefix)) {
                    list.add(line);
                }
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("Could not read " + resource + ": " + ex.getMessage());
        }
    }

    public void load(Settings settings) {
        cache.clear();
        missing.clear();
        reverse.clear();
        reverseBuilt = false;
        overrides.clear();
        supported = settings.spriteEnabled && objectComponentsAvailable() && atLeast(1, 21, 9);
        String configured = settings.spriteItemAtlas == null ? "auto" : settings.spriteItemAtlas.toLowerCase(Locale.ROOT);
        if (configured.equals("items") || configured.equals("blocks")) {
            itemAtlas = configured;
        } else {
            itemAtlas = atLeast(1, 21, 11) ? "items" : "blocks";
        }
        for (Map.Entry<String, String> entry : settings.spriteOverrides.entrySet()) {
            Sprite sprite = parse(entry.getValue());
            if (sprite != null) {
                overrides.put(entry.getKey(), sprite);
            }
        }
        Text.sprites = this;
        Text.stripSprites = !supported;
        Text.clearCache();
        plugin.getLogger().info("Sprites " + (supported ? "enabled (item atlas: " + itemAtlas + ")" : "disabled"));
    }

    private static boolean objectComponentsAvailable() {
        try {
            Class.forName("net.kyori.adventure.text.object.ObjectContents");
            return true;
        } catch (ClassNotFoundException ex) {
            return false;
        }
    }

    private static boolean atLeast(int major, int minor, int patch) {
        try {
            String[] parts = Bukkit.getMinecraftVersion().split("[.\\-]");
            int a = Integer.parseInt(parts[0]);
            int b = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            int c = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
            if (a != major) {
                return a > major;
            }
            if (b != minor) {
                return b > minor;
            }
            return c >= patch;
        } catch (Exception ex) {
            return true;
        }
    }

    public boolean supported() {
        return supported;
    }

    public String itemAtlas() {
        return itemAtlas;
    }

    private Sprite itemSprite(String path) {
        return items.contains(path) ? new Sprite(itemAtlas, path) : null;
    }

    private Sprite blockSprite(String path) {
        return blocks.contains(path) ? new Sprite("blocks", path) : null;
    }

    /** Accepts "atlas:path", "minecraft:atlas:path" or just "path" and fixes the atlas for this server version. */
    public Sprite parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String[] parts = raw.trim().split(":");
        String atlas = null;
        String path;
        if (parts.length == 1) {
            path = parts[0];
        } else if (parts.length == 2) {
            if (parts[0].equals("minecraft")) {
                path = parts[1];
            } else {
                atlas = parts[0];
                path = parts[1];
            }
        } else if (parts.length == 3) {
            atlas = parts[1];
            path = parts[2];
        } else {
            return null;
        }
        return fix(atlas, path);
    }

    private Sprite fix(String atlas, String path) {
        if (path.startsWith("minecraft:")) {
            path = path.substring("minecraft:".length());
        }
        if (atlas != null && atlas.startsWith("minecraft:")) {
            atlas = atlas.substring("minecraft:".length());
        }
        if (path.startsWith("item/") && (atlas == null || atlas.equals("blocks") || atlas.equals("items"))) {
            atlas = itemAtlas;
        } else if (path.startsWith("block/") && (atlas == null || atlas.equals("items"))) {
            atlas = "blocks";
        } else if (atlas == null) {
            atlas = "blocks";
        }
        return new Sprite(atlas, path);
    }

    /** Rewrites an old or wrong sprite tag such as {@code <sprite:item/paper>} into a working one. */
    public String normalize(String tag) {
        if (!tag.regionMatches(true, 0, "<sprite:", 0, 8) || !tag.endsWith(">")) {
            return tag;
        }
        String inner = tag.substring(8, tag.length() - 1);
        Sprite sprite = parse(inner);
        return sprite == null ? tag : sprite.tag();
    }

    public Sprite resolve(Material material) {
        if (material == null || material.isAir()) {
            return null;
        }
        Sprite cached = cache.get(material);
        if (cached != null) {
            return cached;
        }
        if (missing.contains(material)) {
            return null;
        }
        String key = material.getKey().getKey();
        Sprite sprite = overrides.get(key);
        if (sprite == null) {
            sprite = compute(key);
        }
        if (sprite == null) {
            missing.add(material);
            return null;
        }
        cache.put(material, sprite);
        return sprite;
    }

    public String tag(Material material) {
        if (!supported) {
            return "";
        }
        Sprite sprite = resolve(material);
        return sprite == null ? "" : sprite.tag();
    }

    private Sprite compute(String key) {
        String special = SPECIAL.get(key);
        if (special != null) {
            Sprite s = special.startsWith("i:") ? itemSprite(special.substring(2)) : blockSprite(special.substring(2));
            if (s != null) {
                return s;
            }
        }
        if (TOP_FIRST.contains(key) || key.endsWith("anvil")) {
            Sprite s = blockSprite("block/" + key + "_top");
            if (s != null) {
                return s;
            }
        }
        Sprite banner = banner(key);
        if (banner != null) {
            return banner;
        }
        for (String variant : variants(key)) {
            Sprite s = direct(variant);
            if (s != null) {
                return s;
            }
        }
        for (String derived : derived(key)) {
            Sprite s = direct(derived);
            if (s != null) {
                return s;
            }
        }
        return null;
    }

    private Sprite direct(String name) {
        Sprite s = itemSprite("item/" + name);
        if (s == null) {
            s = itemSprite("item/" + name + "_00");
        }
        if (s != null) {
            return s;
        }
        for (String suffix : BLOCK_SUFFIXES) {
            s = blockSprite("block/" + name + suffix);
            if (s != null) {
                return s;
            }
        }
        return null;
    }

    private Sprite banner(String key) {
        if (!key.endsWith("_banner")) {
            return null;
        }
        String name = key.replace("_wall_banner", "_banner");
        return decorations.contains(name) ? new Sprite("map_decorations", name) : null;
    }

    private static List<String> variants(String key) {
        List<String> out = new ArrayList<>();
        out.add(key);
        for (String prefix : new String[]{"waxed_", "potted_", "infested_"}) {
            if (key.startsWith(prefix)) {
                out.add(key.substring(prefix.length()));
            }
        }
        return out;
    }

    private static List<String> derived(String key) {
        List<String> out = new ArrayList<>();
        for (String variant : variants(key)) {
            suffix(out, variant, "_block", "");
            if (variant.endsWith("_wall")) {
                String base = cut(variant, "_wall");
                out.add(base + "s");
                out.add(base);
            }
            if (variant.endsWith("_slab") || variant.endsWith("_stairs")) {
                String base = variant.endsWith("_slab") ? cut(variant, "_slab") : cut(variant, "_stairs");
                out.add(base + "_planks");
                out.add(base + "_block");
                out.add(base + "_block_side");
                out.add(base + "s");
                out.add(base);
                out.add(base + "_bricks");
                out.add(base + "_tiles");
            }
            for (String s : new String[]{"_pressure_plate", "_button", "_fence_gate", "_fence", "_shelf", "_sign"}) {
                if (variant.endsWith(s)) {
                    String base = cut(variant, s);
                    out.add(base + "_planks");
                    out.add(base);
                }
            }
            suffix(out, variant, "_wood", "_log");
            suffix(out, variant, "_hyphae", "_stem");
            suffix(out, variant, "_carpet", "_wool");
            suffix(out, variant, "_bed", "_wool");
            suffix(out, variant, "_pane", "");
            if (variant.endsWith("wall_torch")) {
                out.add("torch");
                out.add(variant.replace("wall_torch", "torch"));
            }
            if (variant.endsWith("_wall_sign")) {
                out.add(cut(variant, "_wall_sign") + "_sign");
            }
            if (variant.endsWith("_wall_hanging_sign")) {
                out.add(cut(variant, "_wall_hanging_sign") + "_hanging_sign");
            }
            if (variant.endsWith("_wall_fan")) {
                out.add(cut(variant, "_wall_fan") + "_fan");
            }
        }
        return out;
    }

    private static void suffix(List<String> out, String variant, String suffix, String replacement) {
        if (variant.endsWith(suffix)) {
            out.add(cut(variant, suffix) + replacement);
        }
    }

    private static String cut(String value, String suffix) {
        return value.substring(0, value.length() - suffix.length());
    }

    public List<Sprite> list(Kind kind) {
        List<Sprite> out = new ArrayList<>();
        switch (kind) {
            case ITEMS -> {
                for (String path : itemList) {
                    out.add(new Sprite(itemAtlas, path));
                }
            }
            case BLOCKS -> {
                for (String path : blockList) {
                    out.add(new Sprite("blocks", path));
                }
            }
            default -> {
            }
        }
        return out;
    }

    public List<Material> materials() {
        List<Material> out = new ArrayList<>();
        for (Material material : Material.values()) {
            if (material.isLegacy() || material.isAir() || !material.isItem()) {
                continue;
            }
            out.add(material);
        }
        out.sort((a, b) -> a.getKey().getKey().compareTo(b.getKey().getKey()));
        return out;
    }

    /** The material that best represents a sprite, used as the icon in the sprite browser. */
    public Material materialOf(Sprite sprite) {
        if (!reverseBuilt) {
            for (Material material : materials()) {
                Sprite s = resolve(material);
                if (s == null) {
                    continue;
                }
                String id = s.key();
                Material old = reverse.get(id);
                String name = material.getKey().getKey();
                if (old == null || s.path().endsWith("/" + name)) {
                    reverse.put(id, material);
                }
            }
            reverseBuilt = true;
        }
        return reverse.get(sprite.key());
    }

    public int resolvedCount() {
        int count = 0;
        for (Material material : materials()) {
            if (resolve(material) != null) {
                count++;
            }
        }
        return count;
    }
}
