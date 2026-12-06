package dev.jack.auction;

/// A bid's number. Numbers start at 1 and are never reused.
public record BidId(int value) {

    public BidId {
        if (value < 1) {
            throw new IllegalArgumentException("bid id must be at least 1, got " + value);
        }
    }
}
