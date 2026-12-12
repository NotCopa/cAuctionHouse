package dev.NoCoPa.cAuctionHouse.gui;

import java.util.ArrayList;
import java.util.List;

public final class Slots {

    private Slots() {
    }

    public static List<Integer> parse(List<?> raw) {
        List<Integer> out = new ArrayList<>();
        if (raw == null) {
            return out;
        }
        for (Object entry : raw) {
            String text = String.valueOf(entry).trim();
            try {
                int dash = text.indexOf('-', 1);
                if (dash > 0) {
                    int a = Integer.parseInt(text.substring(0, dash).trim());
                    int b = Integer.parseInt(text.substring(dash + 1).trim());
                    for (int i = Math.min(a, b); i <= Math.max(a, b); i++) {
                        out.add(i);
                    }
                } else {
                    out.add(Integer.parseInt(text));
                }
            } catch (NumberFormatException ignored) {
                continue;
            }
        }
        return out;
    }
}
