package dev.jack.algorithms;

/// Text matching for the search filters, ignoring case. It tries every starting position. A blank
/// part matches everything.
public final class TextSearch {

    /// Parts shorter than this have to match exactly, or "oak" would match "oat", "ask" and half
    /// the descriptions.
    private static final int SHORTEST_WITH_ONE_TYPO = 4;

    private static final int SHORTEST_WITH_TWO_TYPOS = 8;

    private TextSearch() {}

    public static boolean contains(String text, String part) {
        return containsRange(text, part, 0, part.length());
    }

    /// Like contains, but allows one typo in 4 to 7 characters and two in anything longer.
    public static boolean containsRoughly(String text, String part) {
        return containsRangeRoughly(text, part, 0, part.length());
    }

    /// Every word in keywords has to appear somewhere in text, in any order.
    public static boolean containsAllWords(String text, String keywords) {
        return allWordsFound(text, keywords, false);
    }

    /// Like containsAllWords, but allows typos in each word as containsRoughly does.
    public static boolean containsAllWordsRoughly(String text, String keywords) {
        return allWordsFound(text, keywords, true);
    }

    /// The fewest edits (adding, removing or changing a character) that turn part into some stretch
    /// of text, ignoring case. 0 means an exact match.
    ///
    /// This is Levenshtein distance with Sellers' change (1980): the match can start and end
    /// anywhere in text, so the first row is all zeros and the answer is the smallest value in the
    /// last row. It's text length times part length, and keeps only one column.
    static int editsToFind(String text, String part) {
        return editsToFindRange(text, part, 0, part.length());
    }

    private static int editsToFindRange(String text, String part, int start, int end) {
        var length = end - start;

        // column[i] is the fewest edits to match the first i characters of part, ending at the text
        // character just read. Before any text, that's i.
        var column = new int[length + 1];
        for (int i = 0; i <= length; i++) {
            column[i] = i;
        }
        var best = length;

        for (int at = 0; at < text.length() && best > 0; at++) {
            var diagonal = column[0];
            column[0] = 0;
            for (int i = 1; i <= length; i++) {
                var before = column[i];
                var swapOrKeep = diagonal + (sameIgnoringCase(text.charAt(at), part.charAt(start + i - 1)) ? 0 : 1);
                var skipTextCharacter = before + 1;
                var skipPartCharacter = column[i - 1] + 1;
                column[i] = Math.min(swapOrKeep, Math.min(skipTextCharacter, skipPartCharacter));
                diagonal = before;
            }
            best = Math.min(best, column[length]);
        }

        return best;
    }

    private static boolean allWordsFound(String text, String keywords, boolean allowTypos) {
        var start = 0;
        while (start < keywords.length()) {
            if (Character.isWhitespace(keywords.charAt(start))) {
                start += 1;
                continue;
            }

            var end = start;
            while (end < keywords.length() && !Character.isWhitespace(keywords.charAt(end))) {
                end += 1;
            }
            var found = allowTypos
                    ? containsRangeRoughly(text, keywords, start, end)
                    : containsRange(text, keywords, start, end);
            if (!found) {
                return false;
            }
            start = end;
        }

        return true;
    }

    private static boolean containsRangeRoughly(String text, String part, int start, int end) {
        var length = end - start;
        if (length < SHORTEST_WITH_ONE_TYPO) {
            return containsRange(text, part, start, end);
        }

        var allowed = length < SHORTEST_WITH_TWO_TYPOS ? 1 : 2;
        return editsToFindRange(text, part, start, end) <= allowed;
    }

    /// Whether part[start, end) appears in text. Taking a range means keywords don't need copying
    /// into their own strings.
    private static boolean containsRange(String text, String part, int start, int end) {
        var length = end - start;
        for (int from = 0; from + length <= text.length(); from++) {
            if (matchesAt(text, from, part, start, length)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesAt(String text, int from, String part, int start, int length) {
        for (int i = 0; i < length; i++) {
            if (!sameIgnoringCase(text.charAt(from + i), part.charAt(start + i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean sameIgnoringCase(char left, char right) {
        if (left == right) {
            return true;
        }

        // Same approach as String.regionMatches: compare the upper case, then the lower case of
        // that.
        var upperLeft = Character.toUpperCase(left);
        var upperRight = Character.toUpperCase(right);
        if (upperLeft == upperRight) {
            return true;
        }

        // Some letters, like Georgian ones, only match at this second step.
        return Character.toLowerCase(upperLeft) == Character.toLowerCase(upperRight);
    }
}
