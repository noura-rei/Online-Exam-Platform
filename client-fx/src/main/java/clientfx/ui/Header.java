package clientfx.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Top bar shared by the signed-in screens. */
public final class Header {
    private Header() {}

    public static HBox of(String title, Runnable onSignOut) {
        return of(title, null, null, onSignOut);
    }

    /** title + optional signed-in identity (name + role) + sign-out button. */
    public static HBox of(String title, String userName, String role, Runnable onSignOut) {
        Label label = new Label(title);
        label.getStyleClass().add("header-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button signOut = new Button("Sign out");
        signOut.getStyleClass().add("secondary");
        signOut.setOnAction(e -> onSignOut.run());

        HBox bar = new HBox(16, label, spacer);
        if (userName != null && !userName.isBlank()) {
            Label who = new Label(userName);
            who.getStyleClass().add("user-name");
            Label badge = new Label((role == null ? "" : role) + " · signed in");
            badge.getStyleClass().add("user-role");
            VBox identity = new VBox(2, who, badge);
            identity.setAlignment(Pos.CENTER_RIGHT);
            bar.getChildren().add(identity);
        }
        bar.getChildren().add(signOut);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(14, 20, 14, 20));
        bar.getStyleClass().add("header-bar");
        return bar;
    }
}