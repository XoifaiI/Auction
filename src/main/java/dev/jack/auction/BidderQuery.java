package dev.jack.auction;

import dev.jack.algorithms.TextSearch;

/// The filters for a bidder search: part of the name, the address, or both.
public record BidderQuery(String namePart, String addressPart, TextMatch match) {

    public BidderQuery {
        namePart = TypedText.clean(namePart);
        addressPart = TypedText.clean(addressPart);
    }

    public boolean matches(Contact contact) {
        return contains(contact.name(), namePart) && contains(contact.address(), addressPart);
    }

    public BidderOrder suggestedOrder() {
        if (namePart.isEmpty() && !addressPart.isEmpty()) {
            return BidderOrder.ADDRESS;
        }

        return BidderOrder.NAME;
    }

    private boolean contains(String text, String part) {
        return switch (match) {
            case EXACT -> TextSearch.contains(text, part);
            case ALLOW_TYPOS -> TextSearch.containsRoughly(text, part);
        };
    }
}
