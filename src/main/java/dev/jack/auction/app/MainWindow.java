package dev.jack.auction.app;

import dev.jack.auction.Auction;
import dev.jack.auction.BidderId;
import dev.jack.auction.LotId;
import dev.jack.structures.DynamicArray;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Window;
import org.jspecify.annotations.Nullable;

/// The main window: search tabs on the left, the open page in the middle, and a Back button at the
/// top.
///
/// The history only stores ids, so going back rebuilds the screen with current data. Each rebuild
/// looks the lot or bidder up in its hash table, which is the hashing the brief wants when viewing
/// details.
///
/// Keeping the built screens would be quicker, but then Back could show a lot as still open after
/// it's been sold.
final class MainWindow {

    /// How many steps of history the trail at the top shows.
    private static final int TRAIL_LENGTH = 4;

    /// Back can go this many steps. Past that the oldest step is dropped.
    private static final int HISTORY_LIMIT = 100;

    private final Auction auction;
    private final BorderPane root = new BorderPane();
    private final Button back = new Button("Back");
    private final Label trail = new Label();
    private final LotSearchPane lotSearch;
    private final BidderSearchPane bidderSearch;
    private final DynamicArray<Page> history = new DynamicArray<>();
    private @Nullable Page current;

    MainWindow(Auction auction) {
        this.auction = auction;
        this.lotSearch = new LotSearchPane(auction, this);
        this.bidderSearch = new BidderSearchPane(auction, this);

        back.setOnAction(_ -> back());
        var addLot = new Button("Add lot");
        addLot.setOnAction(_ -> addLot());
        var addBidder = new Button("Add bidder");
        addBidder.setOnAction(_ -> addBidder());
        trail.getStyleClass().add("muted");
        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        var topBar = new HBox(10, back, trail, spacer, addLot, addBidder);
        topBar.setPadding(new Insets(10));

        var tabs = new TabPane(new Tab("Lots", lotSearch.node()), new Tab("Bidders", bidderSearch.node()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setPrefWidth(420);

        root.setTop(topBar);
        root.setLeft(tabs);
        show();
    }

    Parent root() {
        return root;
    }

    Window owner() {
        return root.getScene().getWindow();
    }

    void openLot(LotId id) {
        open(new Page.ShowLot(id));
    }

    void openBidder(BidderId id) {
        open(new Page.ShowBidder(id));
    }

    /// Redraws the open page and reruns both searches after any change.
    void refresh() {
        show();
        lotSearch.refresh();
        bidderSearch.refresh();
    }

    boolean confirm(String question) {
        var alert = new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.YES, ButtonType.NO);
        alert.setHeaderText(null);
        alert.initOwner(owner());
        Theme.apply(alert);
        return alert.showAndWait()
                .map(choice -> choice.getButtonData() == ButtonType.YES.getButtonData())
                .orElse(false);
    }

    private void open(Page page) {
        var previous = current;
        if (previous != null && !previous.equals(page)) {
            history.add(previous);
            if (history.size() > HISTORY_LIMIT) {
                history.removeAt(0);
            }
        }
        current = page;
        show();
    }

    private void back() {
        if (history.isEmpty()) {
            return;
        }

        current = history.removeAt(history.size() - 1);
        show();
    }

    private void addLot() {
        LotDialog.add(owner()).ifPresent(details -> {
            var lot = auction.addLot(details);
            lotSearch.refresh();
            openLot(lot.id());
        });
    }

    private void addBidder() {
        BidderDialog.add(owner()).ifPresent(contact -> {
            var bidder = auction.addBidder(contact);
            bidderSearch.refresh();
            openBidder(bidder.id());
        });
    }

    private void show() {
        back.setDisable(history.isEmpty());
        trail.setText(trailText());

        var page = current;
        if (page == null) {
            var hint = new Label("Search on the left, then click a lot or bidder to see it here.");
            hint.getStyleClass().add("muted");
            hint.setPadding(new Insets(20));
            root.setCenter(hint);
            return;
        }

        Node screen = switch (page) {
            case Page.ShowLot showLot -> LotScreen.build(auction, auction.lot(showLot.id()), this);
            case Page.ShowBidder showBidder -> BidderScreen.build(auction, auction.bidder(showBidder.id()), this);
        };
        var scroll = new ScrollPane(screen);
        scroll.setFitToWidth(true);
        root.setCenter(scroll);
    }

    /// The last few pages, oldest first, like "Lot 3 › Bidder 2 › Lot 5".
    private String trailText() {
        var page = current;
        if (page == null) {
            return "";
        }

        var text = new StringBuilder();
        var first = Math.max(0, history.size() - (TRAIL_LENGTH - 1));
        for (int i = first; i < history.size(); i++) {
            text.append(name(history.get(i))).append("  ›  ");
        }
        return text.append(name(page)).toString();
    }

    private static String name(Page page) {
        return switch (page) {
            case Page.ShowLot showLot -> "Lot " + showLot.id().value();
            case Page.ShowBidder showBidder -> "Bidder " + showBidder.id().value();
        };
    }
}
