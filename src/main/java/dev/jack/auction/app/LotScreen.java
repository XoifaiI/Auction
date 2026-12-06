package dev.jack.auction.app;

import dev.jack.auction.Auction;
import dev.jack.auction.Bid;
import dev.jack.auction.Lot;
import dev.jack.auction.Outcome;
import java.net.URI;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.jspecify.annotations.Nullable;

/// Shows a lot's picture, details, status and actions, and its bids highest first with the winning
/// one highlighted. Clicking a bid opens its bidder, and a right click on one can withdraw it.
final class LotScreen {

    private static final PseudoClass WINNING = PseudoClass.getPseudoClass("winning");

    private LotScreen() {}

    static Node build(Auction auction, Lot lot, MainWindow window) {
        var details = lot.details();

        var title = new Label(details.title());
        title.getStyleClass().add("heading");
        title.setWrapText(true);
        var status = new Label(Formats.status(lot));
        status.getStyleClass().add("section");

        var facts = new FactGrid()
                .add("Lot", Integer.toString(lot.id().value()))
                .add("Type", details.type())
                .add("Year", Formats.year(details.year()))
                .add("Guide price", Formats.price(details.guidePence()))
                .add(
                        "Highest bid",
                        lot.highestBid().map(bid -> Formats.price(bid.pence())).orElse("No bids yet"))
                .add("Description", details.description().isEmpty() ? "None" : details.description());

        var message = new Label();
        message.getStyleClass().add("error");
        message.setWrapText(true);

        var placeBid = new Button("Place bid…");
        placeBid.setOnAction(_ -> {
            BidDialog.show(window.owner(), auction, lot);
            window.refresh();
        });
        var sell = new Button("Sell to highest bid");
        sell.setOnAction(_ -> sell(auction, lot, window, message));
        var withdraw = new Button("Withdraw lot");
        withdraw.setOnAction(_ -> {
            if (window.confirm("Withdraw \"" + details.title() + "\"? It will stay listed but can't take bids.")) {
                report(auction.withdrawLot(lot.id()), lot, window, message);
            }
        });
        var edit = new Button("Edit…");
        edit.setOnAction(_ -> LotDialog.edit(window.owner(), details).ifPresent(changed -> {
            auction.editLot(lot.id(), changed);
            window.refresh();
        }));
        for (var button : new Button[] {placeBid, sell, withdraw}) {
            button.setDisable(!lot.isOpen());
        }
        var actions = new HBox(8, placeBid, sell, withdraw, edit);

        var bids = lot.bidsHighestFirst();
        var bidsHeading = new Label("Bids (" + bids.length + "), highest first");
        bidsHeading.getStyleClass().add("section");
        var hint = new Label(
                lot.isOpen()
                        ? "Click a bid to see the bidder. Right-click it to withdraw it."
                        : "Click a bid to see the bidder.");
        hint.getStyleClass().add("muted");
        var bidList = new ListView<Bid>();
        bidList.getItems().setAll(bids);
        bidList.setPrefHeight(260);
        bidList.setCellFactory(_ -> new BidCell(auction, lot, window, message));

        var page = new VBox(12, title, status, picture(details.image()), facts.node(), actions, message);
        page.getChildren().addAll(bidsHeading, hint, bidList);
        page.setPadding(new Insets(20));
        return page;
    }

    private static void sell(Auction auction, Lot lot, MainWindow window, Label message) {
        var highest = lot.highestBid();
        if (highest.isPresent()) {
            var bid = highest.orElseThrow();
            var bidder = auction.bidder(bid.bidder()).contact().name();
            var question =
                    "Sell \"" + lot.details().title() + "\" to " + bidder + " for " + Formats.price(bid.pence()) + "?";
            if (!window.confirm(question)) {
                return;
            }
        }

        // With no bids there's nothing to confirm, and sell refuses and says why.
        report(auction.sell(lot.id()), lot, window, message);
    }

    private static void report(Outcome outcome, Lot lot, MainWindow window, Label message) {
        switch (outcome) {
            case Outcome.Applied _ -> window.refresh();
            case Outcome.Refused refused -> message.setText(Formats.refusal(refused.reason(), lot));
        }
    }

    /// Loads the image in the background, and shows a note instead if the link doesn't work.
    private static Node picture(@Nullable URI link) {
        var holder = new StackPane();
        holder.setMaxWidth(360);
        holder.setAlignment(Pos.CENTER_LEFT);
        if (link == null) {
            return holder;
        }

        var image = new Image(link.toString(), 360, 270, true, true, true);
        var broken = new Label("The image at " + link + " couldn't be loaded.");
        broken.getStyleClass().add("muted");
        broken.setWrapText(true);
        if (image.isError()) {
            holder.getChildren().setAll(broken);
            return holder;
        }

        holder.getChildren().setAll(new ImageView(image));
        image.errorProperty().addListener((_, _, failed) -> {
            if (failed) {
                holder.getChildren().setAll(broken);
            }
        });
        return holder;
    }

    /// Shows a bid's amount, time and bidder, highlighted if it won.
    private static final class BidCell extends ListCell<Bid> {

        private final Auction auction;
        private final Lot lot;

        BidCell(Auction auction, Lot lot, MainWindow window, Label message) {
            this.auction = auction;
            this.lot = lot;

            setOnMouseClicked(event -> {
                var bid = getItem();
                if (bid != null && !isEmpty() && event.getButton() == MouseButton.PRIMARY) {
                    window.openBidder(bid.bidder());
                }
            });
            if (lot.isOpen()) {
                var withdraw = new MenuItem("Withdraw this bid");
                withdraw.setOnAction(_ -> {
                    var bid = getItem();
                    if (bid != null && window.confirm("Withdraw the bid of " + Formats.price(bid.pence()) + "?")) {
                        report(auction.withdrawBid(bid.id()), lot, window, message);
                    }
                });
                setContextMenu(new ContextMenu(withdraw));
            }
        }

        @Override
        protected void updateItem(Bid bid, boolean empty) {
            super.updateItem(bid, empty);
            if (empty || bid == null) {
                setText(null);
                pseudoClassStateChanged(WINNING, false);
                return;
            }

            var winning = lot.isWinning(bid);
            var bidder = auction.bidder(bid.bidder()).contact().name();
            setText(Formats.price(bid.pence()) + "   ·   " + Formats.time(bid.at()) + "   ·   " + bidder
                    + (winning ? "   ·   Winning" : ""));
            pseudoClassStateChanged(WINNING, winning);
        }
    }
}
