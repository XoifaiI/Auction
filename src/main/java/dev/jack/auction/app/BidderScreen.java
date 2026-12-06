package dev.jack.auction.app;

import dev.jack.auction.Auction;
import dev.jack.auction.Bid;
import dev.jack.auction.Bidder;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;

/// Shows a bidder's contact details and every bid they've made, oldest first, with winning bids
/// highlighted. Clicking a bid opens its lot.
final class BidderScreen {

    private static final PseudoClass WINNING = PseudoClass.getPseudoClass("winning");

    private BidderScreen() {}

    static Node build(Auction auction, Bidder bidder, MainWindow window) {
        var contact = bidder.contact();

        var name = new Label(contact.name());
        name.getStyleClass().add("heading");
        name.setWrapText(true);
        var facts = new FactGrid()
                .add("Bidder", Integer.toString(bidder.id().value()))
                .add("Address", orNone(contact.address()))
                .add("Telephone", orNone(contact.phone()))
                .add("Email", orNone(contact.email()));

        var edit = new Button("Edit…");
        edit.setOnAction(_ -> BidderDialog.edit(window.owner(), contact).ifPresent(changed -> {
            auction.editBidder(bidder.id(), changed);
            window.refresh();
        }));

        var bids = bidder.bidsOldestFirst();
        var bidsHeading = new Label("Bids (" + bids.length + "), oldest first");
        bidsHeading.getStyleClass().add("section");
        var hint = new Label("Click a bid to see its lot.");
        hint.getStyleClass().add("muted");
        var bidList = new ListView<Bid>();
        bidList.getItems().setAll(bids);
        bidList.setPrefHeight(320);
        bidList.setCellFactory(_ -> new BidCell(auction, window));

        var page = new VBox(12, name, facts.node(), edit, bidsHeading, hint, bidList);
        page.setPadding(new Insets(20));
        return page;
    }

    private static String orNone(String text) {
        return text.isEmpty() ? "None given" : text;
    }

    /// Shows a bid's time, amount and lot, highlighted if it won.
    private static final class BidCell extends ListCell<Bid> {

        private final Auction auction;

        BidCell(Auction auction, MainWindow window) {
            this.auction = auction;
            setOnMouseClicked(event -> {
                var bid = getItem();
                if (bid != null && !isEmpty() && event.getButton() == MouseButton.PRIMARY) {
                    window.openLot(bid.lot());
                }
            });
        }

        @Override
        protected void updateItem(Bid bid, boolean empty) {
            super.updateItem(bid, empty);
            if (empty || bid == null) {
                setText(null);
                pseudoClassStateChanged(WINNING, false);
                return;
            }

            var lot = auction.lot(bid.lot());
            var winning = lot.isWinning(bid);
            setText(Formats.time(bid.at()) + "   ·   " + Formats.price(bid.pence()) + "   ·   Lot "
                    + lot.id().value() + ": " + lot.details().title() + (winning ? "   ·   Winning" : ""));
            pseudoClassStateChanged(WINNING, winning);
        }
    }
}
