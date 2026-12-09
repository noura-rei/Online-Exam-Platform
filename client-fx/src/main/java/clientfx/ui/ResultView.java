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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.Locale;

public class ResultView {
    private static final int MAX_ATTEMPTS = 30;               // 30 checks every 2 seconds = 1 minute

    private final ExamApi api;
    private final SessionInfo session;
    private final VBox root = new VBox(16);
    private final Label status = new Label("Your exam has been submitted. Grading in progress...");
    private final ProgressIndicator spinner = new ProgressIndicator();
    private final Button checkAgain = new Button("Check again");
    private final VBox details = new VBox(6);
    private final Timeline poll = new Timeline();
    private int attempts = 0;
    private boolean inFlight = false;

    public ResultView(ExamApi api, SessionInfo session, Runnable onBack) {
        this.api = api;
        this.session = session;

        Label title = new Label("Exam #" + session.examId() + "  -  student #" + session.studentId());
        title.getStyleClass().add("title");        spinner.setPrefSize(26, 26);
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
            status.setText("Grading in progress...");
            poll.play();
            check();
        });

        Button back = new Button("Back to start");
        back.getStyleClass().add("secondary");
        back.setOnAction(e -> {
            poll.stop();
            onBack.run();
        });

        VBox card = new VBox(16, title, statusRow, details, new HBox(10, checkAgain, back));
        card.getStyleClass().add("card");
        card.setMaxWidth(520);
        root.getStyleClass().add("page");
        root.setAlignment(Pos.TOP_CENTER);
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

    /** The grading service answers 404 until the exam is graded, so we simply ask again. */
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
                    status.setText("Cannot read the result yet: " + Async.describe(err));
                });
    }

    private void showResult(ResultInfo result) {
        poll.stop();
        spinner.setVisible(false);
        spinner.setManaged(false);
        status.setText("Your exam has been graded.");

        Label score = new Label(String.format(Locale.ROOT, "%.1f / %.1f", result.totalScore(), result.maxScore()));
        score.getStyleClass().add("score");
        long percent = result.maxScore() > 0 ? Math.round(100 * result.totalScore() / result.maxScore()) : 0;
        details.getChildren().clear();
        details.getChildren().addAll(score, new Label(percent + " %"));
        for (QuestionScore q : result.questions()) {
            Label row = new Label(String.format(Locale.ROOT,
                    "Question %d: %.1f / %.1f", q.questionId(), q.earnedPoints(), q.maxPoints()));
            row.getStyleClass().add(q.earnedPoints() >= q.maxPoints() ? "status-ok"
                    : q.earnedPoints() <= 0 ? "status-error" : "status-partial");
            details.getChildren().add(row);
        }
    }

    private void giveUp() {
        poll.stop();
        spinner.setVisible(false);
        spinner.setManaged(false);
        status.setText("Grading takes longer than expected.");
        checkAgain.setVisible(true);
        checkAgain.setManaged(true);
    }
}
