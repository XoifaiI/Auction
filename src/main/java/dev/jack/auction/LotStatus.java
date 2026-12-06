package dev.jack.auction;

import java.time.Instant;

/// A lot starts open and can be sold or withdrawn, after which it never changes. A sold lot's
/// bids are frozen, so the winning bid is always its highest one.
public sealed interface LotStatus {

    record Open() implements LotStatus {}

    record Sold(Instant at) implements LotStatus {}

    record Withdrawn() implements LotStatus {}
}
