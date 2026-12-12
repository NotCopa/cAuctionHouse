package dev.NoCoPa.cAuctionHouse.text;

import dev.NoCoPa.cAuctionHouse.Settings;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.TextStyle;
import java.util.Locale;

public final class Formats {

    private final Settings settings;

    public Formats(Settings settings) {
        this.settings = settings;
    }

    private DecimalFormat priceFormat;
    private String priceFormatPattern;

    public synchronized String price(double value) {
        if (priceFormat == null || !settings.pricePattern.equals(priceFormatPattern)) {
            priceFormat = new DecimalFormat(settings.pricePattern, DecimalFormatSymbols.getInstance(Locale.US));
            priceFormatPattern = settings.pricePattern;
        }
        return settings.pricePrefix + priceFormat.format(value) + settings.priceSuffix;
    }

    public String date(long epoch) {
        return date(epoch, settings.dateFormat);
    }

    public String date(long epoch, String pattern) {
        ZonedDateTime z = Instant.ofEpochMilli(epoch).atZone(settings.zone);
        int year = z.getYear();
        int month = z.getMonthValue();
        int day = z.getDayOfMonth();
        String monthName = z.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        if (settings.jalali) {
            int[] j = Jalali.fromGregorian(year, month, day);
            year = j[0];
            month = j[1];
            day = j[2];
            monthName = Jalali.MONTHS[month - 1];
        }
        return pattern
                .replace("{yyyy}", String.valueOf(year))
                .replace("{MM}", two(month))
                .replace("{dd}", two(day))
                .replace("{HH}", two(z.getHour()))
                .replace("{mm}", two(z.getMinute()))
                .replace("{ss}", two(z.getSecond()))
                .replace("{month}", monthName);
    }

    public String duration(long millis) {
        if (millis <= 0) {
            return settings.expiredText;
        }
        long total = millis / 1000L;
        long days = total / 86400L;
        long hours = (total % 86400L) / 3600L;
        long minutes = (total % 3600L) / 60L;
        long seconds = total % 60L;
        return settings.durationFormat
                .replace("{d}", String.valueOf(days))
                .replace("{h}", String.valueOf(hours))
                .replace("{m}", String.valueOf(minutes))
                .replace("{s}", String.valueOf(seconds));
    }

    public long hoursSince(long epoch) {
        return Math.max(0L, (System.currentTimeMillis() - epoch) / 3600000L);
    }

    private static String two(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    public static Double parsePrice(String input) {
        if (input == null) {
            return null;
        }
        String s = input.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("_", "").replace("$", "");
        if (s.isEmpty()) {
            return null;
        }
        double multiplier = 1.0;
        char last = s.charAt(s.length() - 1);
        switch (last) {
            case 'k' -> multiplier = 1_000.0;
            case 'm' -> multiplier = 1_000_000.0;
            case 'b' -> multiplier = 1_000_000_000.0;
            case 't' -> multiplier = 1_000_000_000_000.0;
            default -> {
            }
        }
        if (multiplier != 1.0) {
            s = s.substring(0, s.length() - 1);
        }
        try {
            double value = Double.parseDouble(s) * multiplier;
            if (Double.isNaN(value) || Double.isInfinite(value) || value <= 0) {
                return null;
            }
            return Math.round(value * 100.0) / 100.0;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
