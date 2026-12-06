package dev.jack.auction.app;

import dev.jack.auction.Auction;
import dev.jack.auction.Loaded;
import dev.jack.auction.SaveFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

/// The JavaFX application, where everything gets wired together. It loads the save file on startup
/// and saves when the window closes.
public final class AuctionApp extends Application {

    private static final Path SAVE_PATH = Path.of("auction.dat");
    private static final Path DAMAGED_PATH = Path.of("auction.dat.bad");

    @Override
    public void start(Stage stage) {
        var clock = Clock.systemUTC();
        var auction = load(clock);
        var window = new MainWindow(auction);

        var scene = new Scene(window.root(), 1200, 760);
        Theme.apply(scene);
        stage.setTitle("Auction");
        stage.setScene(scene);
        stage.setOnCloseRequest(event -> {
            if (!saveOrGiveUp(auction)) {
                event.consume();
            }
        });
        stage.show();
    }

    private static Auction load(Clock clock) {
        return switch (SaveFile.load(SAVE_PATH, clock)) {
            case Loaded.Found found -> found.auction();
            case Loaded.Missing _ -> new Auction(clock);
            case Loaded.Unreadable unreadable -> {
                // Move the damaged file aside first, or the next save would overwrite it.
                try {
                    Files.move(SAVE_PATH, DAMAGED_PATH, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) {
                    throw new UncheckedIOException(
                            "could not move the unreadable " + SAVE_PATH + " aside, so not starting", e);
                }
                var alert = new Alert(
                        Alert.AlertType.WARNING,
                        unreadable.detail() + "\n\nIt has been renamed to " + DAMAGED_PATH.toAbsolutePath()
                                + " and the app is starting empty.");
                alert.setHeaderText("The saved auction couldn't be loaded");
                Theme.apply(alert);
                alert.showAndWait();
                yield new Auction(clock);
            }
        };
    }

    /// True if it saved or "Close without saving" was picked. False keeps the window open.
    private static boolean saveOrGiveUp(Auction auction) {
        try {
            SaveFile.save(auction, SAVE_PATH);
            return true;
        } catch (UncheckedIOException e) {
            var keepOpen = new ButtonType("Keep the window open", ButtonBar.ButtonData.CANCEL_CLOSE);
            var closeAnyway = new ButtonType("Close without saving", ButtonBar.ButtonData.OK_DONE);
            var cause = e.getCause();
            var detail = e.getMessage() + (cause == null ? "" : ": " + cause.getMessage());
            var alert = new Alert(Alert.AlertType.ERROR, Formats.sentence(detail), keepOpen, closeAnyway);
            alert.setHeaderText("The auction couldn't be saved");
            Theme.apply(alert);
            return alert.showAndWait()
                    .map(choice -> choice.getButtonData() == ButtonBar.ButtonData.OK_DONE)
                    .orElse(false);
        }
    }
}
