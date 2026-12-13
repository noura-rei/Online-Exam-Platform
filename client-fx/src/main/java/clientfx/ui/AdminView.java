package clientfx.ui;

import clientfx.api.ApiException;
import clientfx.api.ExamApi;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** The administrator creates the logins of students and teachers. */
public class AdminView {
    private final BorderPane root = new BorderPane();

    public AdminView(ExamApi api, Runnable onSignOut) {
        ComboBox<String> role = new ComboBox<>();
        role.getItems().addAll("Student", "Teacher");
        role.setValue("Student");
        TextField firstName = new TextField();
        TextField lastName = new TextField();
        TextField email = new TextField();
        TextField password = new TextField();
        password.setPromptText("At least 8 characters");

        GridPane form = new GridPane();
        form.setAlignment(Pos.CENTER);
        form.setHgap(14);
        form.setVgap(12);
        form.addRow(0, new Label("Role"), role);
        form.addRow(1, new Label("First name"), firstName);
        form.addRow(2, new Label("Last name"), lastName);
        form.addRow(3, new Label("Email"), email);
        form.addRow(4, new Label("Password"), password);
        email.setPrefWidth(320);

        TextArea created = new TextArea();
        created.setEditable(false);
        created.setPromptText("Login details of the accounts you create appear here. Copy them before signing out.");
        created.setPrefRowCount(8);

        Label status = new Label();
        status.setWrapText(true);
        Button create = new Button("Create account");
        create.setOnAction(e -> {
            String first = firstName.getText().trim();
            String last = lastName.getText().trim();
            String mail = email.getText().trim().toLowerCase();
            String secret = password.getText();
            String chosen = role.getValue();
            if (first.isEmpty() || last.isEmpty() || !mail.contains("@") || secret.length() < 8) {
                status.setText("Fill in all fields, with a valid email and a password of at least 8 characters.");
                return;
            }
            create.setDisable(true);
            Async.run(() -> {
                        api.createUser(first, last, mail, secret, chosen.toUpperCase());
                        return null;
                    },
                    ok -> {
                        create.setDisable(false);
                        status.setText(chosen + " account created.");
                        created.appendText(chosen + ": " + first + " " + last
                                + "  |  Email: " + mail + "  |  Password: " + secret + "\n");
                        firstName.clear();
                        lastName.clear();
                        email.clear();
                        password.clear();
                    },
                    err -> {
                        create.setDisable(false);
                        boolean taken = err instanceof ApiException a && a.status() == 409;
                        status.setText(taken ? "This email is already used." : Async.describe(err));
                    });
        });

        // 1. Declare the heading label
        Label heading = new Label("Create a student or teacher account");
        heading.getStyleClass().add("title");
        heading.setMaxWidth(Double.MAX_VALUE);
        heading.setAlignment(Pos.CENTER);

        // 2. Build the card
        VBox card = new VBox(16, heading, form, create, status, created);
        card.getStyleClass().add("card");
        card.setMaxWidth(560);

        // 3. Center the button inside the VBox
        create.setMaxWidth(Double.MAX_VALUE);

        // 4. Wrap the card in a StackPane and force it to the center
        StackPane wrapper = new StackPane(card);
        wrapper.setPadding(new Insets(40));
        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.setFitToWidth(true);

        root.getStyleClass().add("page");
        // Make sure your Header class has this 4-argument method!
        root.setTop(Header.of("Administration", api.getUserName(), api.getUserRole(), onSignOut));
        root.setCenter(scroll);
    }

    public Parent root() {
        return root;
    }
}