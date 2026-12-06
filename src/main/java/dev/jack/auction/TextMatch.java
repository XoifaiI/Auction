package dev.jack.auction;

/// How a search compares typed text.
public enum TextMatch {
    EXACT,
    /// Allows a typo or two, depending on how much was typed. Years still match exactly.
    ALLOW_TYPOS
}
