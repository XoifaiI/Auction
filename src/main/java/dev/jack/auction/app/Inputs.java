package dev.jack.auction.app;

import java.math.BigDecimal;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.regex.Pattern;

/// Turns form text into numbers. Empty means it couldn't be read, and the form says which field was
/// wrong.
final class Inputs {

    /// "250", "250.5", "1,250.50" or "£1,250.50". Commas have to be in the right places.
    private static final Pattern AMOUNT = Pattern.compile("£?(\\d+|\\d{1,3}(,\\d{3})+)(\\.\\d{1,2})?");

    /// A billion pounds, which is far more than any lot needs.
    private static final BigDecimal MAX_POUNDS = BigDecimal.valueOf(1_000_000_000);

    private Inputs() {}

    /// BigDecimal rather than a double, since 0.1 + 0.2 is 0.30000000000000004 as a double.
    static OptionalLong pence(String text) {
        var trimmed = text.strip();
        if (!AMOUNT.matcher(trimmed).matches()) {
            return OptionalLong.empty();
        }

        var pounds = new BigDecimal(trimmed.replace("£", "").replace(",", ""));
        if (pounds.compareTo(MAX_POUNDS) > 0) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(pounds.movePointRight(2).longValueExact());
    }

    static OptionalInt wholeNumber(String text) {
        try {
            return OptionalInt.of(Integer.parseInt(text.strip()));
        } catch (NumberFormatException _) {
            return OptionalInt.empty();
        }
    }
}
