package dev.jack.auction;

import java.net.URI;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/// A lot's details: title, description, type, year, guide price in pence, and an optional image.
///
/// The field rules are all in findProblem. A form calls it to show what's wrong, and the
/// constructor calls it so an invalid record can't be built.
public record LotDetails(
        String title,
        String description,
        String type,
        int year,
        long guidePence,
        @Nullable URI image) {

    public static final int MIN_YEAR = -9999;
    public static final int MAX_YEAR = 9999;
    static final int MAX_TITLE_LENGTH = 200;
    static final int MAX_TYPE_LENGTH = 100;
    static final int MAX_DESCRIPTION_LENGTH = 5000;

    /// Long enough for any real link, and well inside what the save file can hold for one string.
    static final int MAX_IMAGE_LINK_LENGTH = 2000;

    public LotDetails {
        title = TypedText.clean(title);
        description = TypedText.clean(description);
        type = TypedText.clean(type);
        findProblem(title, description, type, year, guidePence, image).ifPresent(problem -> {
            throw new IllegalArgumentException(problem);
        });
    }

    /// Returns the first thing wrong with these values, or empty if they're fine.
    public static Optional<String> findProblem(
            String title, String description, String type, int year, long guidePence, @Nullable URI image) {
        var cleanTitle = TypedText.clean(title);
        if (cleanTitle.isEmpty()) {
            return Optional.of("title must not be blank");
        }
        if (TypedText.length(cleanTitle) > MAX_TITLE_LENGTH) {
            return Optional.of(
                    "title must be at most " + MAX_TITLE_LENGTH + " characters, got " + TypedText.length(cleanTitle));
        }
        var cleanType = TypedText.clean(type);
        if (cleanType.isEmpty()) {
            return Optional.of("type must not be blank");
        }
        if (TypedText.length(cleanType) > MAX_TYPE_LENGTH) {
            return Optional.of(
                    "type must be at most " + MAX_TYPE_LENGTH + " characters, got " + TypedText.length(cleanType));
        }
        var cleanDescription = TypedText.clean(description);
        if (TypedText.length(cleanDescription) > MAX_DESCRIPTION_LENGTH) {
            return Optional.of("description must be at most " + MAX_DESCRIPTION_LENGTH + " characters, got "
                    + TypedText.length(cleanDescription));
        }
        if (year < MIN_YEAR || year > MAX_YEAR) {
            return Optional.of("year must be from " + MIN_YEAR + " to " + MAX_YEAR + ", got " + year);
        }
        if (guidePence < 0) {
            return Optional.of("guide price must not be below zero, got " + guidePence + " pence");
        }
        if (image != null && TypedText.length(image.toString()) > MAX_IMAGE_LINK_LENGTH) {
            return Optional.of("image link must be at most " + MAX_IMAGE_LINK_LENGTH + " characters, got "
                    + TypedText.length(image.toString()));
        }
        if (image != null && !hasWebOrFileScheme(image)) {
            return Optional.of("image link must start with http://, https:// or file:, got " + image);
        }

        return Optional.empty();
    }

    /// Without a scheme JavaFX looks for the image inside the app, so "www.site.com/a.jpg" would
    /// just show as broken.
    private static boolean hasWebOrFileScheme(URI image) {
        var scheme = image.getScheme();
        return scheme != null
                && (scheme.equalsIgnoreCase("http")
                        || scheme.equalsIgnoreCase("https")
                        || scheme.equalsIgnoreCase("file"));
    }
}
