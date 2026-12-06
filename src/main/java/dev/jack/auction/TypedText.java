package dev.jack.auction;

import java.text.Normalizer;

/// Trims typed text and normalises it to NFC, so an accented letter typed two different ways still
/// compares equal.
final class TypedText {

    private TypedText() {}

    static String clean(String text) {
        return Normalizer.normalize(text.strip(), Normalizer.Form.NFC);
    }

    /// Counts code points, so an emoji is one character rather than the two chars Java stores.
    static int length(String text) {
        return text.codePointCount(0, text.length());
    }
}
