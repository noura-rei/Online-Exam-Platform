package clientfx.ui;

import clientfx.api.ExamApi;
import clientfx.api.QuestionScore;
import clientfx.api.ResultInfo;
import clientfx.api.SessionInfo;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.Locale;

public class ResultView {
    private static final int MAX_ATTEMPTS = 30;

    private final ExamApi api;
    private final SessionInfo session;
    private final VBox root = new VBox(16);
    private final Label status = new Label("Exam submitted. Grading is in progress...");
    private final ProgressIndicator spinner = new ProgressIndicator();
    private final Button checkAgain = new Button("Check again");
    private final VBox details = new VBox(8);
    private final Timeline poll = new Timeline();
    private int attempts = 0;
    private boolean inFlight = false;

    public ResultView(ExamApi api, SessionInfo session, Runnable onBack) {
        this.api = api;
        this.session = session;

        Label title = new Label("Your result");
        title.getStyleClass().add("title");
        spinner.setPrefSize(24, 24);
        HBox statusRow = new HBox(10, spinner, status);
        statusRow.setAlignment(Pos.CENTER_LEFT);

        checkAgain.setVisible(false);
        checkAgain.setManaged(false);
        checkAgain.setOnAction(e -> {
            attempts = 0;
            spinner.setVisible(true);
            spinner.setManaged(true);
            checkAgain.setVisible(false);
            checkAgain.setManaged(false);
            status.setText("Checking the grading...");
            poll.play();
            check();
        });

        Button back = new Button("Back to exams");
        back.getStyleClass().add("secondary");
        back.setOnAction(e -> {
            poll.stop();
            onBack.run();
        });

        VBox card = new VBox(16, title, new Separator(), statusRow, details, new HBox(10, checkAgain, back));
        card.getStyleClass().add("card");
        card.setMaxWidth(640);
        root.getStyleClass().add("page");
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30));
        root.getChildren().add(card);

        poll.getKeyFrames().add(new KeyFrame(Duration.seconds(2), e -> check()));
        poll.setCycleCount(Animation.INDEFINITE);
        poll.play();
        check();
    }

    public Parent root() {
        return root;
    }

    private void check() {
        if (inFlight) return;
        inFlight = true;
        Async.run(() -> api.fetchResult(session.sessionId()),
                result -> {
                    inFlight = false;
                    if (result.isPresent()) {
                        showResult(result.get());
                    } else if (++attempts >= MAX_ATTEMPTS) {
                        giveUp();
                    }
                },
                err -> {
                    inFlight = false;
                    status.setText("Unable to load your result. " + Async.describe(err));
                });
    }

    private void showResult(ResultInfo result) {
        poll.stop();
        spinner.setVisible(false);
        spinner.setManaged(false);
        status.setText("Grading complete.");

        Label score = new Label(String.format(Locale.ROOT, "%.1f / %.1f", result.totalScore(), result.maxScore()));
        score.getStyleClass().add("score");
        long percent = result.maxScore() > 0 ? Math.round(100 * result.totalScore() / result.maxScore()) : 0;
        Label pctLabel = new Label("Score: " + percent + "%");
        pctLabel.getStyleClass().add("section-title");

        details.getChildren().clear();
        javafx.scene.control.ProgressBar bar = new javafx.scene.control.ProgressBar(percent / 100.0);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.getStyleClass().add(percent >= 70 ? "good" : percent >= 50 ? "medium" : "low");
        score.setStyle("-fx-font-size: 48px;");
        details.getChildren().addAll(score, pctLabel, bar, new Separator());
        int number = 1;
        for (QuestionScore q : result.questions()) {
            Label row = new Label(String.format(Locale.ROOT,
                    "%s  Question %d: %.1f / %.1f points",
                    q.earnedPoints() >= q.maxPoints() ? "\u2714" : q.earnedPoints() <= 0 ? "\u2718" : "\u25D0", number++, q.earnedPoints(), q.maxPoints()));
            row.getStyleClass().add(q.earnedPoints() >= q.maxPoints() ? "status-ok"
                    : q.earnedPoints() <= 0 ? "status-error" : "status-partial");
            details.getChildren().add(row);
        }
    }

    private void giveUp() {
        poll.stop();
        spinner.setVisible(false);
        spinner.setManaged(false);
        status.setText("Grading is taking longer than usual. Check again in a moment.");
        checkAgain.setVisible(true);
        checkAgain.setManaged(true);
    }
}