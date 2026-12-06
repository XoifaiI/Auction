package dev.jack.auction.app;

import dev.jack.auction.Bid;
import dev.jack.auction.Lot;
import dev.jack.auction.LotStatus;
import dev.jack.auction.Refusal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/// How prices, times, years and statuses show up on screen.
final class Formats {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.UK).withZone(ZoneId.systemDefault());

    private Formats() {}

    static String price(long pence) {
        return String.format(Locale.UK, "£%,d.%02d", pence / 100, pence % 100);
    }

    static String time(Instant instant) {
        return TIME.format(instant);
    }

    /// Negative years are BC.
    static String year(int year) {
        if (year < 0) {
            return -year + " BC";
        }
        return Integer.toString(year);
    }

    static String status(Lot lot) {
        return switch (lot.status()) {
            case LotStatus.Open _ -> "Available";
            case LotStatus.Sold sold ->
                "Sold for " + price(lot.winningBid().orElseThrow().pence()) + " on " + time(sold.at());
            case LotStatus.Withdrawn _ -> "Withdrawn";
        };
    }

    /// The core's messages start in lower case, so this capitalises them and adds a full stop.
    static String sentence(String message) {
        if (message.isEmpty()) {
            return message;
        }
        return Character.toUpperCase(message.charAt(0)) + message.substring(1) + ".";
    }

    static String refusal(Refusal reason, Lot lot) {
        return switch (reason) {
            case LOT_SOLD -> "This lot has already been sold.";
            case LOT_WITHDRAWN -> "This lot has been withdrawn.";
            case BID_BELOW_MINIMUM -> "A bid has to be at least " + price(Bid.MIN_PENCE) + ".";
            case BID_NOT_ABOVE_HIGHEST ->
                "A bid has to beat the current highest, "
                        + lot.highestBid().map(bid -> price(bid.pence())).orElse("which is none")
                        + ".";
            case NO_BIDS -> "There are no bids to accept yet.";
        };
    }
}
