package dev.NoCoPa.cAuctionHouse.model;

import java.util.UUID;

public final class ViewState {

    public int page;
    public SortMode sort = SortMode.DATE_DOWN;
    public Category category = Category.ALL;
    public String query;
    /** When set, the main menu only shows the listings of this player (/ah view). */
    public UUID seller;
    public String sellerName;

    public void reset() {
        page = 0;
        query = null;
        seller = null;
        sellerName = null;
    }
}
