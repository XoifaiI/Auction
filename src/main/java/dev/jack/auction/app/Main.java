package dev.jack.auction.app;

import javafx.application.Application;

/// Starts the app. JavaFX won't launch an Application subclass directly from the classpath, so this
/// class does it.
public final class Main {

    private Main() {}

    public static void main(String[] args) {
        Application.launch(AuctionApp.class, args);
    }
}
