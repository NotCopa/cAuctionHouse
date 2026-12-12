package dev.NoCoPa.cAuctionHouse.text;

import dev.NoCoPa.cAuctionHouse.hook.Papi;
import dev.NoCoPa.cAuctionHouse.sprite.SpriteRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Text {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Pattern X_HEX = Pattern.compile("(?i)[&\u00a7]x(?:[&\u00a7][0-9a-f]){6}");
    private static final Pattern AMP_HEX = Pattern.compile("(?i)[&\u00a7]#([0-9a-f]{6})");
    private static final Pattern CODE = Pattern.compile("(?i)[&\u00a7]([0-9a-fk-or])");
    private static final Pattern SPRITE = Pattern.compile("(?i)<sprite:[^<>]*>");
    private static final Pattern HEAD = Pattern.compile("(?i)<head:(?:[^<>]|<[^<>]*>)*>");
    private static final Map<Character, String> NAMES = new HashMap<>();
    private static final Map<String, String> LEGACY_CACHE = new ConcurrentHashMap<>();
    private static final int TITLE_CACHE_SIZE = 256;
    private static final Map<String, Component> TITLE_CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Component> eldest) {
            return size() > TITLE_CACHE_SIZE;
        }
    };

    public static volatile boolean stripSprites;
    public static volatile SpriteRegistry sprites;

    static {
        NAMES.put('0', "black");
        NAMES.put('1', "dark_blue");
        NAMES.put('2', "dark_green");
        NAMES.put('3', "dark_aqua");
        NAMES.put('4', "dark_red");
        NAMES.put('5', "dark_purple");
        NAMES.put('6', "gold");
        NAMES.put('7', "gray");
        NAMES.put('8', "dark_gray");
        NAMES.put('9', "blue");
        NAMES.put('a', "green");
        NAMES.put('b', "aqua");
        NAMES.put('c', "red");
        NAMES.put('d', "light_purple");
        NAMES.put('e', "yellow");
        NAMES.put('f', "white");
        NAMES.put('k', "obfuscated");
        NAMES.put('l', "bold");
        NAMES.put('m', "strikethrough");
        NAMES.put('n', "underlined");
        NAMES.put('o', "italic");
        NAMES.put('r', "reset");
    }

    private Text() {
    }

    public static void clearCache() {
        LEGACY_CACHE.clear();
        synchronized (TITLE_CACHE) {
            TITLE_CACHE.clear();
        }
    }

    /** Converts legacy colour codes to MiniMessage and repairs or strips sprite and head tags. */
    public static String legacy(String input) {
        if (input == null) {
            return "";
        }
        boolean tags = input.indexOf("<sprite:") >= 0 || input.indexOf("<head:") >= 0
                || input.indexOf("<SPRITE:") >= 0 || input.indexOf("<HEAD:") >= 0;
        boolean codes = input.indexOf('&') >= 0 || input.indexOf('\u00a7') >= 0;
        if (!tags && !codes) {
            return input;
        }
        String cached = LEGACY_CACHE.get(input);
        if (cached != null) {
            return cached;
        }
        String out = convert(input, tags, codes);
        if (LEGACY_CACHE.size() > 4096) {
            LEGACY_CACHE.clear();
        }
        LEGACY_CACHE.put(input, out);
        return out;
    }

    private static String convert(String input, boolean tags, boolean codes) {
        String s = input;
        if (tags) {
            if (stripSprites) {
                s = SPRITE.matcher(s).replaceAll("");
                s = HEAD.matcher(s).replaceAll("");
            } else {
                SpriteRegistry registry = sprites;
                if (registry != null) {
                    s = SPRITE.matcher(s).replaceAll(r -> Matcher.quoteReplacement(registry.normalize(r.group())));
                }
            }
        }
        if (!codes) {
            return s;
        }
        Matcher m = X_HEX.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String digits = m.group().replaceAll("(?i)[&\u00a7x]", "");
            m.appendReplacement(sb, Matcher.quoteReplacement("<#" + digits + ">"));
        }
        m.appendTail(sb);
        s = AMP_HEX.matcher(sb.toString()).replaceAll("<#$1>");
        m = CODE.matcher(s);
        sb = new StringBuilder();
        while (m.find()) {
            char ch = Character.toLowerCase(m.group(1).charAt(0));
            String name = NAMES.get(ch);
            String replacement;
            if (ch == 'r' || (ch >= 'k' && ch <= 'o')) {
                replacement = "<" + name + ">";
            } else {
                replacement = "<reset><" + name + ">";
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static String papi(Player viewer, String input) {
        if (viewer == null || input == null || input.indexOf('%') < 0) {
            return input;
        }
        return Papi.apply(viewer, input);
    }

    public static Component parse(Player viewer, String input, TagResolver resolver) {
        return MM.deserialize(legacy(papi(viewer, input)), resolver);
    }

    public static Component parse(String input, TagResolver resolver) {
        return MM.deserialize(legacy(input), resolver);
    }

    public static Component parse(String input) {
        return MM.deserialize(legacy(input));
    }

    public static Component parse(String input, Ph ph) {
        return MM.deserialize(legacy(input), ph.resolver());
    }

    public static Component parse(Player viewer, String input, Ph ph) {
        return MM.deserialize(legacy(papi(viewer, input)), ph.resolver());
    }

    /** Menu titles: the same template with the same values is parsed only once. */
    public static Component title(Player viewer, String template, Ph ph) {
        if (template.indexOf('%') >= 0) {
            return parse(viewer, template, ph);
        }
        String key = template + '\u0001' + ph.raw();
        synchronized (TITLE_CACHE) {
            Component cached = TITLE_CACHE.get(key);
            if (cached != null) {
                return cached;
            }
        }
        Component parsed = parse(template, ph);
        synchronized (TITLE_CACHE) {
            TITLE_CACHE.put(key, parsed);
        }
        return parsed;
    }

    public static Component noItalic(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static Component lore(Player viewer, String input, Ph ph) {
        return noItalic(parse(viewer, input, ph)).colorIfAbsent(NamedTextColor.WHITE);
    }

    public static Component lore(String input, Ph ph) {
        return lore(null, input, ph);
    }

    public static Component name(Player viewer, String input, Ph ph) {
        return noItalic(parse(viewer, input, ph));
    }

    public static Component name(String input, Ph ph) {
        return name(null, input, ph);
    }

    public static void addLines(Player viewer, List<Component> out, List<String> templates,
                                Map<String, List<Component>> multi, Ph ph) {
        for (String template : templates) {
            String trimmed = template.trim();
            boolean expanded = false;
            if (multi != null) {
                for (Map.Entry<String, List<Component>> entry : multi.entrySet()) {
                    if (trimmed.equals("<" + entry.getKey() + ">")) {
                        out.addAll(entry.getValue());
                        expanded = true;
                        break;
                    }
                }
            }
            if (!expanded) {
                out.add(lore(viewer, template, ph));
            }
        }
    }

    public static void addLines(List<Component> out, List<String> templates, Map<String, List<Component>> multi, Ph ph) {
        addLines(null, out, templates, multi, ph);
    }

    public static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }
}
