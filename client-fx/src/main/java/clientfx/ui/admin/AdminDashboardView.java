package clientfx.ui.admin;

import clientfx.api.ExamApi;
import clientfx.ui.Header;
import clientfx.api.SessionInfo;
import clientfx.ui.Async;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class AdminDashboardView {
    private final BorderPane root = new BorderPane();
    private final Label statusLabel = new Label("Ready to provision accounts.");

    public AdminDashboardView(ExamApi api, SessionInfo adminSession, Runnable onLogout) {
        Button logoutBtn = new Button("Sign Out");
        logoutBtn.getStyleClass().add("secondary");
        logoutBtn.setOnAction(e -> onLogout.run());

        Label title = new Label("Administration Console");
        title.getStyleClass().add("header-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(16, title, spacer, logoutBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(14, 20, 14, 20));
        topBar.getStyleClass().add("header-bar");

        ComboBox<String> roleBox = new ComboBox<>(FXCollections.observableArrayList("STUDENT", "TEACHER"));
        roleBox.setValue("STUDENT");
        roleBox.setMaxWidth(Double.MAX_VALUE);

        TextField nameField = new TextField();
        nameField.setPromptText("Full name");

        TextField loginField = new TextField();
        loginField.setPromptText("Username or email");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");

        TextArea issuedCredentialsBox = new TextArea();
        issuedCredentialsBox.setEditable(false);
        issuedCredentialsBox.setPrefRowCount(5);
        issuedCredentialsBox.setPromptText("Created accounts and credentials will appear here.");

        Button createAccountBtn = new Button("Create Account");
        createAccountBtn.setOnAction(e -> {
            String fullName = nameField.getText().trim();
            String login = loginField.getText().trim();
            String password = passwordField.getText();
            String role = roleBox.getValue();

            if (fullName.isEmpty() || login.isEmpty() || password.isBlank()) {
                statusLabel.setText("Enter full name, login identifier, and password.");
                return;
            }

            createAccountBtn.setDisable(true);
            Async.run(
                    () -> {
                        api.createUserAccount(fullName, login, password, role);
                        return login;
                    },
                    created -> {
                        createAccountBtn.setDisable(false);
                        nameField.clear();
                        loginField.clear();
                        passwordField.clear();
                        issuedCredentialsBox.appendText(
                                "Role: " + role + " | Name: " + fullName + " | Login: " + login + " | Password: " + password + "\n"
                        );
                        statusLabel.setText("Created " + role.toLowerCase() + " account for " + fullName + ".");
                    },
                    err -> {
                        createAccountBtn.setDisable(false);
                        statusLabel.setText("Unable to create account: " + Async.describe(err));
                    }
            );
        });

        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(12);
        form.add(new Label("Account Role"), 0, 0);
        form.add(roleBox, 1, 0);
        form.add(new Label("Full Name"), 0, 1);
        form.add(nameField, 1, 1);
        form.add(new Label("Login / Email"), 0, 2);
        form.add(loginField, 1, 2);
        form.add(new Label("Password"), 0, 3);
        form.add(passwordField, 1, 3);

        VBox card = new VBox(16, form, createAccountBtn, new Label("Issued Credentials"), issuedCredentialsBox);
        card.setPadding(new Insets(24));
        card.setMaxWidth(860);
        card.getStyleClass().add("card");

        VBox center = new VBox(card);
        center.setPadding(new Insets(20));

        HBox footer = new HBox(statusLabel);
        footer.setPadding(new Insets(10, 20, 10, 20));
        footer.getStyleClass().add("footer-bar");

        root.getStyleClass().add("page");
        root.setTop(Header.of("Administration Console", api.getUserName(), api.getUserRole(), onLogout));
        root.setCenter(center);
        root.setBottom(footer);
    }

    public Parent root() {
        return root;
    }
}