package dev.jack.auction;

import dev.jack.algorithms.InsertionSort;
import dev.jack.structures.DynamicArray;
import java.time.Instant;
import java.util.Comparator;
import java.util.Optional;

/// An auction lot and its bids.
///
/// A bid has to beat the current highest, so the amounts only go up and the highest bid is the last
/// one. The lot decides whether it can be sold, withdrawn or bid on. Bids are added and removed
/// through Auction, because the bidder's list has to change at the same time.
public final class Lot {

    private static final Comparator<Bid> HIGHEST_FIRST =
            Comparator.comparingLong(Bid::pence).reversed().thenComparing(Bid::at);

    private final LotId id;
    private LotDetails details;
    private LotStatus status = new LotStatus.Open();
    private final DynamicArray<Bid> bids = new DynamicArray<>();

    Lot(LotId id, LotDetails details) {
        this.id = id;
        this.details = details;
    }

    public LotId id() {
        return id;
    }

    public LotDetails details() {
        return details;
    }

    public LotStatus status() {
        return status;
    }

    public boolean isOpen() {
        return status instanceof LotStatus.Open;
    }

    public Optional<Bid> highestBid() {
        if (bids.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(bids.last());
    }

    /// The highest bid once the lot is sold.
    public Optional<Bid> winningBid() {
        return status instanceof LotStatus.Sold ? highestBid() : Optional.empty();
    }

    public boolean isWinning(Bid bid) {
        return winningBid().map(winning -> winning.id().equals(bid.id())).orElse(false);
    }

    public Bid[] bidsHighestFirst() {
        // Copying from the end already puts the highest first, so the sort has nothing to do right
        // now. It's there in case placeBid ever lets a lower bid through.
        var copy = new Bid[bids.size()];
        for (int i = 0; i < copy.length; i++) {
            copy[i] = bids.get(bids.size() - 1 - i);
        }
        InsertionSort.sort(copy, HIGHEST_FIRST);
        return copy;
    }

    /// Why the lot can't change, or empty while it's open.
    Optional<Refusal> refusalWhileClosed() {
        return switch (status) {
            case LotStatus.Open _ -> Optional.empty();
            case LotStatus.Sold _ -> Optional.of(Refusal.LOT_SOLD);
            case LotStatus.Withdrawn _ -> Optional.of(Refusal.LOT_WITHDRAWN);
        };
    }

    /// Why a bid of this amount would be refused, or empty if it can go on.
    Optional<Refusal> refusalForBid(long pence) {
        var closed = refusalWhileClosed();
        if (closed.isPresent()) {
            return closed;
        }
        if (pence < Bid.MIN_PENCE) {
            return Optional.of(Refusal.BID_BELOW_MINIMUM);
        }
        if (!bids.isEmpty() && pence <= bids.last().pence()) {
            return Optional.of(Refusal.BID_NOT_ABOVE_HIGHEST);
        }
        return Optional.empty();
    }

    /// Bids are saved in this order, so a reload rebuilds the same list.
    Iterable<Bid> bidsInAcceptedOrder() {
        return bids;
    }

    void edit(LotDetails details) {
        this.details = details;
    }

    void addBid(Bid bid) {
        bids.add(bid);
    }

    /// Returns false if this lot has no bid with that id.
    boolean removeBid(BidId bid) {
        for (int i = 0; i < bids.size(); i++) {
            if (bids.get(i).id().equals(bid)) {
                bids.removeAt(i);
                return true;
            }
        }
        return false;
    }

    /// Sells to the highest bid.
    Optional<Refusal> sell(Instant at) {
        var closed = refusalWhileClosed();
        if (closed.isPresent()) {
            return closed;
        }
        if (bids.isEmpty()) {
            return Optional.of(Refusal.NO_BIDS);
        }

        status = new LotStatus.Sold(at);
        return Optional.empty();
    }

    Optional<Refusal> withdraw() {
        var closed = refusalWhileClosed();
        if (closed.isPresent()) {
            return closed;
        }

        status = new LotStatus.Withdrawn();
        return Optional.empty();
    }
}
