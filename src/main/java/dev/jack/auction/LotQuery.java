package dev.jack.auction;

import dev.jack.algorithms.TextSearch;

/// The filters for a lot search. Text matching ignores case. Blank fields and the full year range
/// match everything, so an empty query lists every lot.
public record LotQuery(String titlePart, String typePart, String keywords, int fromYear, int toYear, TextMatch match) {

    public LotQuery {
        titlePart = TypedText.clean(titlePart);
        typePart = TypedText.clean(typePart);
        keywords = TypedText.clean(keywords);
    }

    public static LotQuery everything() {
        return new LotQuery("", "", "", LotDetails.MIN_YEAR, LotDetails.MAX_YEAR, TextMatch.EXACT);
    }

    public boolean matches(LotDetails details) {
        return details.year() >= fromYear
                && details.year() <= toYear
                && contains(details.title(), titlePart)
                && contains(details.type(), typePart)
                && containsAllWords(details.description(), keywords);
    }

    /// The default sort. The brief wants results sorted to suit the search.
    public LotOrder suggestedOrder() {
        if (fromYear != LotDetails.MIN_YEAR || toYear != LotDetails.MAX_YEAR) {
            return LotOrder.YEAR_OLDEST_FIRST;
        }
        if (!typePart.isEmpty()) {
            return LotOrder.TYPE;
        }

        return LotOrder.TITLE;
    }

    private boolean contains(String text, String part) {
        return switch (match) {
            case EXACT -> TextSearch.contains(text, part);
            case ALLOW_TYPOS -> TextSearch.containsRoughly(text, part);
        };
    }

    private boolean containsAllWords(String text, String words) {
        return switch (match) {
            case EXACT -> TextSearch.containsAllWords(text, words);
            case ALLOW_TYPOS -> TextSearch.containsAllWordsRoughly(text, words);
        };
    }
}
