package dev.jack.auction;

import java.util.Comparator;

/// How lot results can be sorted. Ties fall back to id order, so the list doesn't reshuffle between
/// searches.
public enum LotOrder {
    TITLE,
    TYPE,
    YEAR_OLDEST_FIRST,
    YEAR_NEWEST_FIRST,
    GUIDE_PRICE_LOWEST_FIRST,
    GUIDE_PRICE_HIGHEST_FIRST;

    private static final Comparator<Lot> BY_ID =
            Comparator.comparingInt(lot -> lot.id().value());
    private static final Comparator<Lot> BY_TITLE =
            Comparator.comparing(lot -> lot.details().title(), String.CASE_INSENSITIVE_ORDER);

    Comparator<Lot> comparator() {
        return switch (this) {
            case TITLE -> BY_TITLE.thenComparing(BY_ID);
            case TYPE ->
                Comparator.comparing((Lot lot) -> lot.details().type(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(BY_TITLE)
                        .thenComparing(BY_ID);
            case YEAR_OLDEST_FIRST ->
                Comparator.comparingInt((Lot lot) -> lot.details().year()).thenComparing(BY_ID);
            case YEAR_NEWEST_FIRST ->
                Comparator.comparingInt((Lot lot) -> lot.details().year())
                        .reversed()
                        .thenComparing(BY_ID);
            case GUIDE_PRICE_LOWEST_FIRST ->
                Comparator.comparingLong((Lot lot) -> lot.details().guidePence())
                        .thenComparing(BY_ID);
            case GUIDE_PRICE_HIGHEST_FIRST ->
                Comparator.comparingLong((Lot lot) -> lot.details().guidePence())
                        .reversed()
                        .thenComparing(BY_ID);
        };
    }
}
