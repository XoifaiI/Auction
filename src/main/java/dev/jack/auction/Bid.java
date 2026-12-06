package dev.jack.auction;

import java.time.Instant;

/// A bid in pence. The lot and bidder are ids, which Auction looks up when needed.
public record Bid(BidId id, LotId lot, BidderId bidder, long pence, Instant at) {

    public static final long MIN_PENCE = 1;

    public Bid {
        if (pence < MIN_PENCE) {
            throw new IllegalArgumentException("a bid must be at least " + MIN_PENCE + " pence, got " + pence);
        }
    }
}
