package dev.jack.auction;

import java.util.Comparator;

/// How bidder results can be sorted.
public enum BidderOrder {
    NAME,
    ADDRESS;

    private static final Comparator<Bidder> BY_ID =
            Comparator.comparingInt(bidder -> bidder.id().value());

    Comparator<Bidder> comparator() {
        return switch (this) {
            case NAME ->
                Comparator.comparing((Bidder bidder) -> bidder.contact().name(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(BY_ID);
            case ADDRESS ->
                Comparator.comparing((Bidder bidder) -> bidder.contact().address(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(BY_ID);
        };
    }
}
