package dev.NoCoPa.cAuctionHouse.model;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class Listing {

    public final int id;
    public UUID seller;
    public String sellerName;
    public final ItemStack item;
    public double price;
    public final long created;
    public long expires;
    public Status status = Status.ACTIVE;
    public Reason reason = Reason.EXPIRED;
    public final List<Offer> offers = new ArrayList<>();
    /** Base64 form of the item, computed once so autosaves stay cheap. */
    public transient String encoded;

    public Listing(int id, UUID seller, String sellerName, ItemStack item, double price, long created, long expires) {
        this.id = id;
        this.seller = seller;
        this.sellerName = sellerName;
        this.item = item;
        this.price = price;
        this.created = created;
        this.expires = expires;
    }
}
