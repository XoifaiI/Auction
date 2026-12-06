package dev.jack.auction.app;

import dev.jack.auction.LotDetails;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;
import javafx.event.ActionEvent;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import org.jspecify.annotations.Nullable;

/// The form for adding or editing a lot. OK only closes it once LotDetails.findProblem finds
/// nothing wrong. Until then, the problem shows under the fields.
final class LotDialog {

    private final TextField title = new TextField();
    private final TextArea description = new TextArea();
    private final TextField type = new TextField();
    private final TextField year = new TextField();
    private final TextField guidePrice = new TextField();
    private final TextField image = new TextField();
    private final Label error = new Label();
    private final Dialog<LotDetails> dialog = new Dialog<>();

    private LotDialog(Window owner, String heading) {
        description.setPrefRowCount(5);
        description.setWrapText(true);
        year.setPromptText("e.g. 1860, or -200 for 200 BC");
        guidePrice.setPromptText("e.g. 250 or 1,250.50");
        image.setPromptText("https://… (optional)");
        error.getStyleClass().add("error");
        error.setWrapText(true);

        var grid = new GridPane(10, 8);
        grid.addRow(0, new Label("Title"), title);
        grid.addRow(1, new Label("Type"), type);
        grid.addRow(2, new Label("Year"), year);
        grid.addRow(3, new Label("Guide price"), guidePrice);
        grid.addRow(4, new Label("Image link"), image);
        grid.addRow(5, new Label("Description"), description);
        title.setPrefColumnCount(30);

        dialog.initOwner(owner);
        dialog.setTitle(heading);
        dialog.setHeaderText(heading);
        dialog.getDialogPane().setContent(new VBox(12, grid, error));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Theme.apply(dialog);

        dialog.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(ActionEvent.ACTION, event -> {
            if (read().isEmpty()) {
                event.consume();
            }
        });
        dialog.setResultConverter(button -> button == ButtonType.OK ? read().orElseThrow() : null);
    }

    static Optional<LotDetails> add(Window owner) {
        return new LotDialog(owner, "Add lot").dialog.showAndWait();
    }

    static Optional<LotDetails> edit(Window owner, LotDetails details) {
        var form = new LotDialog(owner, "Edit lot");
        form.title.setText(details.title());
        form.description.setText(details.description());
        form.type.setText(details.type());
        form.year.setText(Integer.toString(details.year()));
        form.guidePrice.setText(Formats.price(details.guidePence()));
        var link = details.image();
        form.image.setText(link == null ? "" : link.toString());
        return form.dialog.showAndWait();
    }

    /// The details the fields describe, or empty with the problem shown under the form.
    private Optional<LotDetails> read() {
        var yearNumber = Inputs.wholeNumber(year.getText());
        if (yearNumber.isEmpty()) {
            return fail("Year has to be a whole number, like 1860 or -200 for 200 BC.");
        }
        var pence = Inputs.pence(guidePrice.getText());
        if (pence.isEmpty()) {
            return fail("Guide price has to be an amount, like 250 or 1,250.50.");
        }
        @Nullable URI link = null;
        var linkText = image.getText().strip();
        if (!linkText.isEmpty()) {
            try {
                link = new URI(linkText);
            } catch (URISyntaxException _) {
                return fail("The image link isn't a valid address.");
            }
        }

        var problem = LotDetails.findProblem(
                title.getText(), description.getText(), type.getText(), yearNumber.getAsInt(), pence.getAsLong(), link);
        if (problem.isPresent()) {
            return fail(Formats.sentence(problem.orElseThrow()));
        }

        error.setText("");
        return Optional.of(new LotDetails(
                title.getText(),
                description.getText(),
                type.getText(),
                yearNumber.getAsInt(),
                pence.getAsLong(),
                link));
    }

    private Optional<LotDetails> fail(String problem) {
        error.setText(problem);
        return Optional.empty();
    }
}
