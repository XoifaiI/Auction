package dev.jack.auction.app;

import dev.jack.auction.Contact;
import java.util.Optional;
import javafx.event.ActionEvent;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/// The form for adding or editing a bidder. Only the name is required.
final class BidderDialog {

    private final TextField name = new TextField();
    private final TextField address = new TextField();
    private final TextField phone = new TextField();
    private final TextField email = new TextField();
    private final Label error = new Label();
    private final Dialog<Contact> dialog = new Dialog<>();

    private BidderDialog(Window owner, String heading) {
        name.setPrefColumnCount(30);
        address.setPromptText("optional");
        phone.setPromptText("optional");
        email.setPromptText("optional");
        error.getStyleClass().add("error");
        error.setWrapText(true);

        var grid = new GridPane(10, 8);
        grid.addRow(0, new Label("Name"), name);
        grid.addRow(1, new Label("Address"), address);
        grid.addRow(2, new Label("Telephone"), phone);
        grid.addRow(3, new Label("Email"), email);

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

    static Optional<Contact> add(Window owner) {
        return new BidderDialog(owner, "Add bidder").dialog.showAndWait();
    }

    static Optional<Contact> edit(Window owner, Contact contact) {
        var form = new BidderDialog(owner, "Edit bidder");
        form.name.setText(contact.name());
        form.address.setText(contact.address());
        form.phone.setText(contact.phone());
        form.email.setText(contact.email());
        return form.dialog.showAndWait();
    }

    /// The contact the fields describe, or empty with the problem shown under the form.
    private Optional<Contact> read() {
        var problem = Contact.findProblem(name.getText(), address.getText(), phone.getText(), email.getText());
        if (problem.isPresent()) {
            error.setText(Formats.sentence(problem.orElseThrow()));
            return Optional.empty();
        }
        error.setText("");
        return Optional.of(new Contact(name.getText(), address.getText(), phone.getText(), email.getText()));
    }
}
