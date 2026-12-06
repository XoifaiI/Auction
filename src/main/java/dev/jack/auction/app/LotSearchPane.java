package dev.jack.auction.app;

import dev.jack.auction.Auction;
import dev.jack.auction.Lot;
import dev.jack.auction.LotDetails;
import dev.jack.auction.LotOrder;
import dev.jack.auction.LotQuery;
import dev.jack.auction.TextMatch;
import java.util.OptionalInt;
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

/// The lot search tab. It searches as you type, and Auction.searchLots does the filtering and
/// sorting.
final class LotSearchPane {

    private final Auction auction;
    private final TextField title = field("Title contains");
    private final TextField type = field("Type contains");
    private final TextField keywords = field("Description keywords");
    private final TextField fromYear = field("From year");
    private final TextField toYear = field("To year");
    private final ComboBox<LotOrder> order = new ComboBox<>();
    private final CheckBox allowTypos = new CheckBox("Allow typos");
    private final Label summary = new Label();
    private final ListView<Lot> results = new ListView<>();
    private final VBox node;

    LotSearchPane(Auction auction, MainWindow window) {
        this.auction = auction;

        order.getItems().setAll(LotOrder.values());
        order.setButtonCell(new OrderCell());
        order.setCellFactory(_ -> new OrderCell());
        order.setMaxWidth(Double.MAX_VALUE);
        // With nothing selected, the combo box shows its prompt instead of the button cell's text.
        order.setPromptText("Sort: to suit the search");
        var clear = new Button("Clear");
        clear.setOnAction(_ -> clear());
        var sortRow = new HBox(8, order, clear);
        HBox.setHgrow(order, Priority.ALWAYS);

        // Open on click or Enter rather than on selection, so arrowing through the list doesn't
        // fill the history. The cell takes the click, so a click below the last result opens
        // nothing.
        results.setCellFactory(_ -> new LotCell(window));
        results.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                openSelected(window);
            }
        });
        VBox.setVgrow(results, Priority.ALWAYS);

        for (var input : new TextField[] {title, type, keywords, fromYear, toYear}) {
            input.textProperty().addListener((_, _, _) -> refresh());
        }
        order.valueProperty().addListener((_, _, _) -> refresh());
        allowTypos.selectedProperty().addListener((_, _, _) -> refresh());

        var years = new HBox(8, fromYear, toYear);
        node = new VBox(8, title, type, keywords, years, allowTypos, sortRow, summary, results);
        node.setPadding(new Insets(10));
        refresh();
    }

    Node node() {
        return node;
    }

    void refresh() {
        var from = year(fromYear, LotDetails.MIN_YEAR);
        var to = year(toYear, LotDetails.MAX_YEAR);
        if (from.isEmpty() || to.isEmpty()) {
            summary.setText("Years have to be whole numbers, like 1860 or -200 for 200 BC.");
            summary.getStyleClass().setAll("error");
            results.getItems().clear();
            return;
        }

        var query = new LotQuery(
                title.getText(), type.getText(), keywords.getText(), from.getAsInt(), to.getAsInt(), textMatch());
        var chosen = order.getValue();
        var found = auction.searchLots(query, chosen == null ? query.suggestedOrder() : chosen);
        summary.setText(found.length == 1 ? "1 lot" : found.length + " lots");
        summary.getStyleClass().setAll("muted");
        results.getItems().setAll(found);
    }

    /// A blank field means no limit, which is the year passed in.
    private static OptionalInt year(TextField field, int whenBlank) {
        return field.getText().isBlank() ? OptionalInt.of(whenBlank) : Inputs.wholeNumber(field.getText());
    }

    private TextMatch textMatch() {
        return allowTypos.isSelected() ? TextMatch.ALLOW_TYPOS : TextMatch.EXACT;
    }

    private void clear() {
        for (var input : new TextField[] {title, type, keywords, fromYear, toYear}) {
            input.clear();
        }
        order.setValue(null);
        allowTypos.setSelected(false);
    }

    private void openSelected(MainWindow window) {
        var lot = results.getSelectionModel().getSelectedItem();
        if (lot != null) {
            window.openLot(lot.id());
        }
    }

    private static String describe(Lot lot) {
        var details = lot.details();
        return details.title() + "\n" + details.type() + "  ·  " + Formats.year(details.year()) + "  ·  "
                + Formats.status(lot);
    }

    private static TextField field(String prompt) {
        var field = new TextField();
        field.setPromptText(prompt);
        return field;
    }

    /// Labels for the sort dropdown. Nothing picked means sort to suit the search.
    private static final class OrderCell extends ListCell<LotOrder> {

        @Override
        protected void updateItem(LotOrder order, boolean empty) {
            super.updateItem(order, empty);
            if (empty || order == null) {
                setText("Sort: to suit the search");
                return;
            }

            setText(
                    switch (order) {
                        case TITLE -> "Sort: title";
                        case TYPE -> "Sort: type, then title";
                        case YEAR_OLDEST_FIRST -> "Sort: year, oldest first";
                        case YEAR_NEWEST_FIRST -> "Sort: year, newest first";
                        case GUIDE_PRICE_LOWEST_FIRST -> "Sort: guide price, lowest first";
                        case GUIDE_PRICE_HIGHEST_FIRST -> "Sort: guide price, highest first";
                    });
        }
    }

    /// A lot in the results. A left click opens it.
    private static final class LotCell extends ListCell<Lot> {

        LotCell(MainWindow window) {
            setOnMouseClicked(event -> {
                var lot = getItem();
                if (lot != null && !isEmpty() && event.getButton() == MouseButton.PRIMARY) {
                    window.openLot(lot.id());
                }
            });
        }

        @Override
        protected void updateItem(Lot lot, boolean empty) {
            super.updateItem(lot, empty);
            setText(empty || lot == null ? null : describe(lot));
        }
    }
}
