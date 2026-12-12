package dev.NoCoPa.cAuctionHouse.model;

import java.util.UUID;

public final class Offer {

    public final int id;
    public final UUID bidder;
    public final String bidderName;
    public double price;
    public long time;

    public Offer(int id, UUID bidder, String bidderName, double price, long time) {
        this.id = id;
        this.bidder = bidder;
        this.bidderName = bidderName;
        this.price = price;
        this.time = time;
    }
}
