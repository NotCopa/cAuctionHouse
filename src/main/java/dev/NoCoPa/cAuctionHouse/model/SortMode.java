package dev.NoCoPa.cAuctionHouse.model;

import java.util.Comparator;

public enum SortMode {
    DATE_DOWN(Comparator.comparingLong((Listing l) -> l.created).reversed()),
    DATE_UP(Comparator.comparingLong((Listing l) -> l.created)),
    PRICE_DOWN(Comparator.comparingDouble((Listing l) -> l.price).reversed()),
    PRICE_UP(Comparator.comparingDouble((Listing l) -> l.price));

    private final Comparator<Listing> comparator;

    SortMode(Comparator<Listing> comparator) {
        this.comparator = comparator;
    }

    public Comparator<Listing> comparator() {
        return comparator;
    }

    public SortMode next() {
        SortMode[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public SortMode previous() {
        SortMode[] all = values();
        return all[(ordinal() + all.length - 1) % all.length];
    }
}
