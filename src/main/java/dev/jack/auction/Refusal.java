package dev.jack.auction;

/// Why a change was refused.
public enum Refusal {
    LOT_SOLD,
    LOT_WITHDRAWN,
    BID_BELOW_MINIMUM,
    BID_NOT_ABOVE_HIGHEST,
    NO_BIDS
}
