package dev.jack.auction;

/// The result of loading the save file.
public sealed interface Loaded {

    record Found(Auction auction) implements Loaded {}

    record Missing() implements Loaded {}

    record Unreadable(String detail) implements Loaded {}
}
