package clientfx.ui;

import clientfx.api.ApiException;
import clientfx.api.ExamApi;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** First screen: nothing else is reachable before signing in. */
public class LoginView {
    private final StackPane root = new StackPane();

    public LoginView(ExamApi api, Runnable onSignedIn) {
        Label title = new Label("Online Exam Platform");
        title.getStyleClass().add("title");
        Label subtitle = new Label("Sign in with the account given by your administrator.");
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);

        TextField email = new TextField();
        email.setPromptText("Email");
        PasswordField password = new PasswordField();
        password.setPromptText("Password");
        Button signIn = new Button("Sign in");
        signIn.setDefaultButton(true);
        signIn.setMaxWidth(Double.MAX_VALUE);
        Label status = new Label();
        status.setWrapText(true);
        status.getStyleClass().add("status-error");

        signIn.setOnAction(e -> {
            if (email.getText().isBlank() || password.getText().isEmpty()) {
                status.setText("Enter your email and password.");
                return;
            }
            signIn.setDisable(true);
            status.setText("");
            String mail = email.getText();
            String secret = password.getText();
            Async.run(() -> api.login(mail, secret),
                    role -> onSignedIn.run(),
                    err -> {
                        signIn.setDisable(false);
                        boolean wrong = err instanceof ApiException a && a.status() == 401;
                        status.setText(wrong ? "Wrong email or password." : Async.describe(err));
                    });
        });

        VBox card = new VBox(14, title, subtitle, email, password, signIn, status);
        card.getStyleClass().add("card");
        card.setMaxWidth(400);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        root.getStyleClass().add("page");
        Label brand = new Label("Online Exam Platform");
        brand.getStyleClass().add("hero-title");
        brand.setWrapText(true);
        Label intro = new Label("Create exams, take them on time and get your results automatically.");
        intro.getStyleClass().add("hero-text");
        intro.setWrapText(true);
        VBox hero = new VBox(16, brand, intro);
        for (String feature : new String[]{"Timed exams", "Answers saved automatically", "Automatic grading"}) {
            Label line = new Label("\u2713  " + feature);
            line.getStyleClass().add("hero-feature");
            hero.getChildren().add(line);
        }
        hero.getStyleClass().add("hero");
        hero.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        hero.setPadding(new Insets(48));
        hero.setPrefWidth(420);
        hero.setMinWidth(360);
        title.setText("Welcome");
        StackPane form = new StackPane(card);
        form.setPadding(new Insets(40));
        javafx.scene.layout.HBox.setHgrow(form, javafx.scene.layout.Priority.ALWAYS);
        root.getChildren().add(new javafx.scene.layout.HBox(hero, form));
    }

    public Parent root() {
        return root;
    }
}
