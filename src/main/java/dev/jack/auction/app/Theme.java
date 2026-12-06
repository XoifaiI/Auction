package dev.jack.auction.app;

import javafx.scene.Scene;
import javafx.scene.control.Dialog;

/// Applies dark.css. Each dialog has its own scene, so it needs the stylesheet too or it opens in
/// the light theme.
final class Theme {

    private Theme() {}

    static void apply(Scene scene) {
        scene.getStylesheets().add(stylesheet());
    }

    static void apply(Dialog<?> dialog) {
        dialog.getDialogPane().getStylesheets().add(stylesheet());
    }

    private static String stylesheet() {
        var url = Theme.class.getResource("dark.css");
        if (url == null) {
            throw new IllegalStateException("dark.css is missing from the build, next to Theme.class");
        }
        return url.toExternalForm();
    }
}
