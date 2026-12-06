package dev.jack.auction;

/// A bidder's number. Numbers start at 1 and are never reused.
public record BidderId(int value) {

    public BidderId {
        if (value < 1) {
            throw new IllegalArgumentException("bidder id must be at least 1, got " + value);
        }
    }
}
