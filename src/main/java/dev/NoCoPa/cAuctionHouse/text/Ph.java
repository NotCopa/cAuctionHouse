package dev.NoCoPa.cAuctionHouse.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Ph {

    private final List<TagResolver> list = new ArrayList<>();
    private final Map<String, String> raw = new LinkedHashMap<>();

    private Ph() {
    }

    public static Ph of() {
        return new Ph();
    }

    public static Ph fromRaw(Map<String, String> values) {
        Ph ph = new Ph();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String value = entry.getValue();
            if (entry.getKey().equals("id") || value.matches("\\d+")) {
                ph.parsed(entry.getKey(), value);
            } else {
                ph.text(entry.getKey(), value);
            }
        }
        return ph;
    }

    public Ph text(String key, Object value) {
        if (!raw.containsKey(key)) {
            String v = String.valueOf(value);
            list.add(Placeholder.unparsed(key, v));
            raw.put(key, v);
        }
        return this;
    }

    public Ph parsed(String key, Object value) {
        if (!raw.containsKey(key)) {
            String v = String.valueOf(value);
            list.add(Placeholder.parsed(key, Text.legacy(v)));
            raw.put(key, v);
        }
        return this;
    }

    public Ph component(String key, Component value) {
        if (!raw.containsKey(key)) {
            list.add(Placeholder.component(key, value));
            raw.put(key, Text.plain(value));
        }
        return this;
    }

    public Ph merge(Ph other) {
        for (Map.Entry<String, String> entry : other.raw.entrySet()) {
            if (!raw.containsKey(entry.getKey())) {
                raw.put(entry.getKey(), entry.getValue());
            }
        }
        for (TagResolver resolver : other.list) {
            list.add(resolver);
        }
        return this;
    }

    public TagResolver resolver() {
        return TagResolver.resolver(list);
    }

    public Map<String, String> raw() {
        return raw;
    }
}
