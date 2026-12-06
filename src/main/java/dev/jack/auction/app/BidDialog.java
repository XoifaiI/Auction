package dev.jack.auction.app;

import dev.jack.auction.Auction;
import dev.jack.auction.Bidder;
import dev.jack.auction.BidderOrder;
import dev.jack.auction.BidderQuery;
import dev.jack.auction.Lot;
import dev.jack.auction.Outcome;
import dev.jack.auction.TextMatch;
import java.util.Optional;
import javafx.event.ActionEvent;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/// Places a bid on one lot. Typing part of a name finds the bidder. If the auction refuses the bid,
/// the dialog stays open and says why.
final class BidDialog {

    private BidDialog() {}

    static void show(Window owner, Auction auction, Lot lot) {
        var highest = new Label("Highest bid so far: "
                + lot.highestBid().map(bid -> Formats.price(bid.pence())).orElse("none"));
        highest.getStyleClass().add("muted");

        var search = new TextField();
        search.setPromptText("Bidder's name contains");
        var bidders = new ListView<Bidder>();
        bidders.setPrefHeight(180);
        bidders.setCellFactory(_ -> new BidderCell());
        search.textProperty().addListener((_, _, text) -> showMatches(auction, bidders, text));
        showMatches(auction, bidders, "");

        var amount = new TextField();
        amount.setPromptText("Amount, e.g. 250 or 1,250.50");
        var error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);

        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(owner);
        dialog.setTitle("Place bid");
        dialog.setHeaderText("Bid on \"" + lot.details().title() + "\"");
        dialog.getDialogPane()
                .setContent(
                        new VBox(8, highest, new Label("Bidder"), search, bidders, new Label("Amount"), amount, error));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Theme.apply(dialog);

        dialog.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(ActionEvent.ACTION, event -> {
            var bidder = bidders.getSelectionModel().getSelectedItem();
            var problem = bidder == null
                    ? Optional.of("Pick the bidder from the list.")
                    : place(auction, lot, bidder, amount.getText());
            if (problem.isPresent()) {
                error.setText(problem.orElseThrow());
                event.consume();
            }
        });
        search.requestFocus();
        dialog.showAndWait();
    }

    /// What went wrong, or empty if the bid went through.
    private static Optional<String> place(Auction auction, Lot lot, Bidder bidder, String amountText) {
        var pence = Inputs.pence(amountText);
        if (pence.isEmpty()) {
            return Optional.of("The amount has to be a number, like 250 or 1,250.50.");
        }
        return switch (auction.placeBid(lot.id(), bidder.id(), pence.getAsLong())) {
            case Outcome.Applied _ -> Optional.empty();
            case Outcome.Refused refused -> Optional.of(Formats.refusal(refused.reason(), lot));
        };
    }

    /// Selects the bidder when there's only one match, so typing a full name is enough.
    private static void showMatches(Auction auction, ListView<Bidder> bidders, String text) {
        var matches = auction.searchBidders(new BidderQuery(text, "", TextMatch.EXACT), BidderOrder.NAME);
        bidders.getItems().setAll(matches);
        if (matches.length == 1) {
            bidders.getSelectionModel().select(0);
        }
    }

    private static final class BidderCell extends ListCell<Bidder> {

        @Override
        protected void updateItem(Bidder bidder, boolean empty) {
            super.updateItem(bidder, empty);
            if (empty || bidder == null) {
                setText(null);
                return;
            }
            var contact = bidder.contact();
            setText(contact.name() + (contact.address().isEmpty() ? "" : "   ·   " + contact.address()));
        }
    }
}
