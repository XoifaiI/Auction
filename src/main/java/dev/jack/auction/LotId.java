package dev.jack.auction;

/// A lot's number. Numbers start at 1 and are never reused.
public record LotId(int value) {

    public LotId {
        if (value < 1) {
            throw new IllegalArgumentException("lot id must be at least 1, got " + value);
        }
    }
}
