package dev.jack.auction;

import dev.jack.algorithms.InsertionSort;
import dev.jack.structures.DynamicArray;
import java.util.Comparator;

/// A bidder and all their bids. After a reload the bids come back grouped by lot, so they're sorted
/// by time whenever they're shown.
public final class Bidder {

    private static final Comparator<Bid> OLDEST_FIRST =
            Comparator.comparing(Bid::at).thenComparingInt(bid -> bid.id().value());

    private final BidderId id;
    private Contact contact;
    private final DynamicArray<Bid> bids = new DynamicArray<>();

    Bidder(BidderId id, Contact contact) {
        this.id = id;
        this.contact = contact;
    }

    public BidderId id() {
        return id;
    }

    public Contact contact() {
        return contact;
    }

    public Bid[] bidsOldestFirst() {
        var copy = bids.toArray(Bid[]::new);
        InsertionSort.sort(copy, OLDEST_FIRST);
        return copy;
    }

    void edit(Contact contact) {
        this.contact = contact;
    }

    void addBid(Bid bid) {
        bids.add(bid);
    }

    boolean removeBid(BidId bid) {
        for (int i = 0; i < bids.size(); i++) {
            if (bids.get(i).id().equals(bid)) {
                bids.removeAt(i);
                return true;
            }
        }
        return false;
    }
}
