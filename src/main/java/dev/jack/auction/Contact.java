package dev.jack.auction;

import dev.jack.algorithms.TextSearch;
import java.util.Optional;

/// A bidder's contact details. Only the name is required. Like LotDetails, the rules are in
/// findProblem, which the constructor also calls.
public record Contact(String name, String address, String phone, String email) {

    static final int MAX_NAME_LENGTH = 200;
    static final int MAX_ADDRESS_LENGTH = 500;
    static final int MAX_PHONE_LENGTH = 50;

    /// Coming from the RFC.
    static final int MAX_EMAIL_LENGTH = 254;

    public Contact {
        name = TypedText.clean(name);
        address = TypedText.clean(address);
        phone = TypedText.clean(phone);
        email = TypedText.clean(email);
        findProblem(name, address, phone, email).ifPresent(problem -> {
            throw new IllegalArgumentException(problem);
        });
    }

    public static Optional<String> findProblem(String name, String address, String phone, String email) {
        var cleanName = TypedText.clean(name);
        if (cleanName.isEmpty()) {
            return Optional.of("name must not be blank");
        }
        if (TypedText.length(cleanName) > MAX_NAME_LENGTH) {
            return Optional.of(
                    "name must be at most " + MAX_NAME_LENGTH + " characters, got " + TypedText.length(cleanName));
        }
        var cleanAddress = TypedText.clean(address);
        if (TypedText.length(cleanAddress) > MAX_ADDRESS_LENGTH) {
            return Optional.of("address must be at most " + MAX_ADDRESS_LENGTH + " characters, got "
                    + TypedText.length(cleanAddress));
        }
        var cleanPhone = TypedText.clean(phone);
        if (TypedText.length(cleanPhone) > MAX_PHONE_LENGTH) {
            return Optional.of("telephone must be at most " + MAX_PHONE_LENGTH + " characters, got "
                    + TypedText.length(cleanPhone));
        }
        var cleanEmail = TypedText.clean(email);
        if (TypedText.length(cleanEmail) > MAX_EMAIL_LENGTH) {
            return Optional.of(
                    "email must be at most " + MAX_EMAIL_LENGTH + " characters, got " + TypedText.length(cleanEmail));
        }
        if (!cleanEmail.isEmpty() && !TextSearch.contains(cleanEmail, "@")) {
            return Optional.of("email must contain an @, got " + cleanEmail);
        }

        return Optional.empty();
    }
}
