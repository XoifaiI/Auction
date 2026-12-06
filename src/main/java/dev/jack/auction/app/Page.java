package dev.jack.auction.app;

import dev.jack.auction.BidderId;
import dev.jack.auction.LotId;

/// A page the main window can show. The Back history is a list of these.
sealed interface Page {

    record ShowLot(LotId id) implements Page {}

    record ShowBidder(BidderId id) implements Page {}
}
