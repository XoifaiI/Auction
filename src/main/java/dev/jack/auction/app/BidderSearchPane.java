package dev.jack.auction.app;

import dev.jack.auction.Auction;
import dev.jack.auction.Bidder;
import dev.jack.auction.BidderOrder;
import dev.jack.auction.BidderQuery;
import dev.jack.auction.TextMatch;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/// The bidder search tab. Like the lot tab, it searches as you type and leaves the filtering and
/// sorting to Auction.
final class BidderSearchPane {

    private final Auction auction;
    private final TextField name = new TextField();
    private final TextField address = new TextField();
    private final ComboBox<BidderOrder> order = new ComboBox<>();
    private final CheckBox allowTypos = new CheckBox("Allow typos");
    private final Label summary = new Label();
    private final ListView<Bidder> results = new ListView<>();
    private final VBox node;

    BidderSearchPane(Auction auction, MainWindow window) {
        this.auction = auction;

        name.setPromptText("Name contains");
        address.setPromptText("Address contains");
        order.getItems().setAll(BidderOrder.values());
        order.setButtonCell(new OrderCell());
        order.setCellFactory(_ -> new OrderCell());
        order.setMaxWidth(Double.MAX_VALUE);
        // With nothing selected, the combo box shows its prompt instead of the button cell's text.
        order.setPromptText("Sort: to suit the search");
        var clear = new Button("Clear");
        clear.setOnAction(_ -> {
            name.clear();
            address.clear();
            order.setValue(null);
            allowTypos.setSelected(false);
        });
        var sortRow = new HBox(8, order, clear);
        HBox.setHgrow(order, Priority.ALWAYS);

        // As on the lot tab, the cell takes the click, so a click below the last result opens
        // nothing.
        results.setCellFactory(_ -> new BidderCell(window));
        results.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                openSelected(window);
            }
        });
        VBox.setVgrow(results, Priority.ALWAYS);

        name.textProperty().addListener((_, _, _) -> refresh());
        address.textProperty().addListener((_, _, _) -> refresh());
        order.valueProperty().addListener((_, _, _) -> refresh());
        allowTypos.selectedProperty().addListener((_, _, _) -> refresh());

        summary.getStyleClass().add("muted");
        node = new VBox(8, name, address, allowTypos, sortRow, summary, results);
        node.setPadding(new Insets(10));
        refresh();
    }

    Node node() {
        return node;
    }

    void refresh() {
        var query = new BidderQuery(name.getText(), address.getText(), textMatch());
        var chosen = order.getValue();
        var found = auction.searchBidders(query, chosen == null ? query.suggestedOrder() : chosen);
        summary.setText(found.length == 1 ? "1 bidder" : found.length + " bidders");
        results.getItems().setAll(found);
    }

    private TextMatch textMatch() {
        return allowTypos.isSelected() ? TextMatch.ALLOW_TYPOS : TextMatch.EXACT;
    }

    private void openSelected(MainWindow window) {
        var bidder = results.getSelectionModel().getSelectedItem();
        if (bidder != null) {
            window.openBidder(bidder.id());
        }
    }

    private static String describe(Bidder bidder) {
        var contact = bidder.contact();
        if (contact.address().isEmpty()) {
            return contact.name();
        }
        return contact.name() + "\n" + contact.address();
    }

    private static final class OrderCell extends ListCell<BidderOrder> {

        @Override
        protected void updateItem(BidderOrder order, boolean empty) {
            super.updateItem(order, empty);
            if (empty || order == null) {
                setText("Sort: to suit the search");
                return;
            }

            setText(
                    switch (order) {
                        case NAME -> "Sort: name";
                        case ADDRESS -> "Sort: address";
                    });
        }
    }

    /// A bidder in the results. A left click opens them.
    private static final class BidderCell extends ListCell<Bidder> {

        BidderCell(MainWindow window) {
            setOnMouseClicked(event -> {
                var bidder = getItem();
                if (bidder != null && !isEmpty() && event.getButton() == MouseButton.PRIMARY) {
                    window.openBidder(bidder.id());
                }
            });
        }

        @Override
        protected void updateItem(Bidder bidder, boolean empty) {
            super.updateItem(bidder, empty);
            setText(empty || bidder == null ? null : describe(bidder));
        }
    }
}
