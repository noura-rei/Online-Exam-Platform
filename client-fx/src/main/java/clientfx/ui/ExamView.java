package clientfx.ui;

import clientfx.api.ExamApi;
import clientfx.api.SessionInfo;
import clientfx.logic.AnswerBuffer;
import clientfx.logic.ExamTimer;
import clientfx.model.Choice;
import clientfx.model.QuestionItem;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.time.Clock;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class ExamView {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String COUNTDOWN_STYLE =
            "-fx-text-fill: white; -fx-font-size: 28px; -fx-font-weight: bold; -fx-font-family: 'Consolas', monospace;";
    private static final String COUNTDOWN_WARNING =
            "-fx-text-fill: #FFD166; -fx-font-size: 28px; -fx-font-weight: bold; -fx-font-family: 'Consolas', monospace;";

    private final ExamApi api;
    private final SessionInfo session;
    private final Runnable onSubmitted;
    private final ExamTimer timer;
    private final AnswerBuffer buffer = new AnswerBuffer();

    private final Label countdown = new Label();
    private final Label saveStatus = new Label("Answers are saved automatically every 10 seconds");
    private final Label info = new Label();
    private final Button submitButton = new Button("Submit exam");
    private final VBox questionBox = new VBox(16);
    private final BorderPane root = new BorderPane();

    private final Timeline clockLine = new Timeline();
    private final Timeline autosaveLine = new Timeline();
    private boolean submitting = false;

    public ExamView(ExamApi api, SessionInfo session, List<QuestionItem> questions, Runnable onSubmitted) {
        this.api = api;
        this.session = session;
        this.onSubmitted = onSubmitted;
        this.timer = new ExamTimer(session.deadline(), Clock.systemUTC());
        buffer.load(session.answers());                       // answers already saved (resume)

        // ----- header: title and countdown -----
        Label title = new Label("Exam #" + session.examId() + "  -  student #" + session.studentId());
        title.setStyle("-fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold;");
        Label timeLeft = new Label("Time left");
        timeLeft.setStyle("-fx-text-fill: white;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(14, title, spacer, timeLeft, countdown);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14));
        header.setStyle("-fx-background-color: #1F4E79;");

        // ----- questions -----
        int number = 1;
        for (QuestionItem q : questions) {
            questionBox.getChildren().add(questionBlock(number++, q));
        }
        questionBox.setPadding(new Insets(16));
        ScrollPane scroll = new ScrollPane(questionBox);
        scroll.setFitToWidth(true);

        // ----- footer: save status and submit -----
        submitButton.setOnAction(e -> confirmAndSubmit());
        Region spacer2 = new Region();
        HBox.setHgrow(spacer2, Priority.ALWAYS);
        HBox footer = new HBox(14, saveStatus, spacer2, info, submitButton);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setPadding(new Insets(12));

        root.setTop(header);
        root.setCenter(scroll);
        root.setBottom(footer);

        // ----- timers (they run on the JavaFX thread) -----
        clockLine.getKeyFrames().add(new KeyFrame(Duration.seconds(1), e -> tick()));
        clockLine.setCycleCount(Animation.INDEFINITE);
        autosaveLine.getKeyFrames().add(new KeyFrame(Duration.seconds(10), e -> flush()));
        autosaveLine.setCycleCount(Animation.INDEFINITE);
        tick();
        clockLine.play();
        autosaveLine.play();
    }

    public Parent root() {
        return root;
    }

    private VBox questionBlock(int number, QuestionItem q) {
        Label text = new Label(number + ". " + q.text());
        text.setWrapText(true);
        text.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        VBox box = new VBox(6, text);

        ToggleGroup group = new ToggleGroup();
        for (Choice c : q.choices()) {
            RadioButton radio = new RadioButton(c.label());
            radio.setUserData(c.value());
            radio.setToggleGroup(group);
            if (c.value().equals(session.answers().get(q.id()))) {
                radio.setSelected(true);                       // restore the saved answer
            }
            box.getChildren().add(radio);
        }
        group.selectedToggleProperty().addListener((obs, oldToggle, selected) -> {
            if (selected != null) {
                buffer.set(q.id(), (String) selected.getUserData());
            }
        });

        box.setPadding(new Insets(10));
        box.setStyle("-fx-background-color: #F6F8FA; -fx-background-radius: 6;");
        return box;
    }

    /** Every second: refresh the countdown, and submit automatically when the time is over. */
    private void tick() {
        countdown.setText(timer.format());
        countdown.setStyle(timer.isLastMinute() ? COUNTDOWN_WARNING : COUNTDOWN_STYLE);
        if (timer.isExpired() && !submitting) {
            submit(true);
        }
    }

    /** Every 10 seconds: send the answers that changed. A failed send stays pending and is retried. */
    private void flush() {
        if (submitting) return;
        Map<Long, String> pending = buffer.pending();
        for (Map.Entry<Long, String> entry : pending.entrySet()) {
            long questionId = entry.getKey();
            String value = entry.getValue();
            Async.run(() -> {
                        api.saveAnswer(session.sessionId(), questionId, value);
                        return null;
                    },
                    ok -> {
                        buffer.markSaved(questionId, value);
                        saveStatus.setText("Saved at " + LocalTime.now().format(TIME));
                    },
                    err -> saveStatus.setText("Save failed, will retry: " + Async.describe(err)));
        }
    }

    private void confirmAndSubmit() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Submit your exam now? You will not be able to change your answers.",
                ButtonType.OK, ButtonType.CANCEL);
        alert.setHeaderText(null);
        alert.showAndWait().filter(button -> button == ButtonType.OK).ifPresent(button -> submit(false));
    }

    private void submit(boolean automatic) {
        if (submitting) return;
        submitting = true;
        clockLine.stop();
        autosaveLine.stop();
        submitButton.setDisable(true);
        questionBox.setDisable(true);
        info.setText(automatic ? "Time is over: submitting..." : "Submitting...");

        Async.run(() -> {
                    // last flush; after the deadline the server refuses new answers, which is fine
                    for (Map.Entry<Long, String> entry : buffer.pending().entrySet()) {
                        try {
                            api.saveAnswer(session.sessionId(), entry.getKey(), entry.getValue());
                            buffer.markSaved(entry.getKey(), entry.getValue());
                        } catch (RuntimeException ignored) {
                            // keep going: the exam must be submitted anyway
                        }
                    }
                    api.submit(session.sessionId());
                    return null;
                },
                ok -> onSubmitted.run(),
                err -> {
                    submitting = false;
                    submitButton.setDisable(false);
                    questionBox.setDisable(false);
                    info.setText("Submit failed: " + Async.describe(err));
                    clockLine.play();                       // if time is over, the next tick retries
                    autosaveLine.play();
                });
    }
}
