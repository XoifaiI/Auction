package dev.jack.auction.app;

import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

/// Two columns of labels and values, for the details on the lot and bidder screens.
final class FactGrid {

    private final GridPane grid = new GridPane(16, 6);
    private int rows;

    FactGrid add(String label, String value) {
        var name = new Label(label);
        name.getStyleClass().add("muted");
        var text = new Label(value);
        text.setWrapText(true);
        grid.addRow(rows, name, text);
        rows += 1;
        return this;
    }

    Node node() {
        return grid;
    }
}
