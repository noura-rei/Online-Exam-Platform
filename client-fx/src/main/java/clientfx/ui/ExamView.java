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
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.time.Clock;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ExamView {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ExamApi api;
    private final SessionInfo session;
    private final Runnable onSubmitted;
    private final ExamTimer timer;
    private final AnswerBuffer buffer = new AnswerBuffer();
    private final Set<Long> answered = new HashSet<>();
    private final Set<Long> flagged = new HashSet<>();
    private final Map<Long, Button> navButtons = new HashMap<>();
    private final int totalQuestions;

    private final Label countdown = new Label();
    private final Label saveStatus = new Label("Responses are synchronized automatically every 10 seconds");
    private final Label progress = new Label();
    private final Label info = new Label();
    private final Button submitButton = new Button("Submit Examination");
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
        this.totalQuestions = questions.size();
        buffer.load(session.answers());
        answered.addAll(session.answers().keySet());
        updateProgress();

        // ----- header -----
        Label title = new Label("Examination #" + session.examId() + "  \u2022  Candidate #" + session.studentId());
        title.getStyleClass().add("header-title");
        Label timeLeft = new Label("Remaining Time");
        timeLeft.getStyleClass().add("header-label");
        countdown.getStyleClass().add("countdown");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(14, title, spacer, timeLeft, countdown);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 20, 14, 20));
        header.getStyleClass().add("header-bar");

        // ----- question index bar -----
        FlowPane navBar = new FlowPane(8, 8);
        navBar.setPadding(new Insets(10, 20, 10, 20));
        navBar.getStyleClass().add("subcard");
        Label navLabel = new Label("Items:");
        navLabel.getStyleClass().add("section-title");
        navBar.getChildren().add(navLabel);

        int idx = 1;
        for (QuestionItem q : questions) {
            Button pill = new Button("Q" + idx++);
            pill.getStyleClass().add("nav-pill");
            navButtons.put(q.id(), pill);
            refreshNavButton(q.id());
            navBar.getChildren().add(pill);
        }

        // ----- questions -----
        int number = 1;
        for (QuestionItem q : questions) {
            questionBox.getChildren().add(questionBlock(number++, q));
        }
        questionBox.setPadding(new Insets(24));
        questionBox.setMaxWidth(880);
        StackPane centered = new StackPane(questionBox);
        centered.setAlignment(Pos.TOP_CENTER);
        ScrollPane scroll = new ScrollPane(centered);
        scroll.setFitToWidth(true);

        VBox centerContent = new VBox(navBar, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        // ----- footer -----
        saveStatus.getStyleClass().add("muted");
        progress.getStyleClass().add("section-title");
        submitButton.setOnAction(e -> confirmAndSubmit());
        Region spacer2 = new Region();
        HBox.setHgrow(spacer2, Priority.ALWAYS);
        HBox footer = new HBox(16, saveStatus, spacer2, progress, info, submitButton);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setPadding(new Insets(12, 20, 12, 20));
        footer.getStyleClass().add("footer-bar");

        root.getStyleClass().add("page");
        root.setTop(header);
        root.setCenter(centerContent);
        root.setBottom(footer);

        // ----- timers -----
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

    public void stop() {
        clockLine.stop();
        autosaveLine.stop();
        for (Map.Entry<Long, String> entry : buffer.pending().entrySet()) {
            try {
                api.saveAnswer(session.sessionId(), entry.getKey(), entry.getValue());
                buffer.markSaved(entry.getKey(), entry.getValue());
            } catch (RuntimeException ignored) {
            }
        }
    }

    private VBox questionBlock(int number, QuestionItem q) {
        Label text = new Label(number + ". " + q.text());
        text.setWrapText(true);
        text.getStyleClass().add("question-title");
        HBox.setHgrow(text, Priority.ALWAYS);

        CheckBox flagBox = new CheckBox("Flag for review");
        flagBox.setOnAction(e -> {
            if (flagBox.isSelected()) {
                flagged.add(q.id());
            } else {
                flagged.remove(q.id());
            }
            refreshNavButton(q.id());
        });

        HBox titleRow = new HBox(12, text, flagBox);
        titleRow.setAlignment(Pos.TOP_LEFT);
        VBox box = new VBox(10, titleRow);

        if (q.choices().isEmpty()) {
            TextField numericInput = new TextField();
            numericInput.setPromptText("Enter numeric response (e.g., 3.14)");
            numericInput.setMaxWidth(280);
            String saved = session.answers().get(q.id());
            if (saved != null) {
                numericInput.setText(saved);
                answered.add(q.id());
            }
            numericInput.textProperty().addListener((obs, oldVal, newVal) -> {
                String trimmed = newVal == null ? "" : newVal.trim();
                if (!trimmed.isEmpty()) {
                    buffer.set(q.id(), trimmed);
                    answered.add(q.id());
                    updateProgress();
                    refreshNavButton(q.id());
                }
            });
            box.getChildren().add(numericInput);
        } else {
            ToggleGroup group = new ToggleGroup();
            for (Choice c : q.choices()) {
                RadioButton radio = new RadioButton(c.label());
                radio.setUserData(c.value());
                radio.setToggleGroup(group);
                if (c.value().equals(session.answers().get(q.id()))) {
                    radio.setSelected(true);
                }
                box.getChildren().add(radio);
            }
            group.selectedToggleProperty().addListener((obs, oldToggle, selected) -> {
                if (selected != null) {
                    buffer.set(q.id(), (String) selected.getUserData());
                    answered.add(q.id());
                    updateProgress();
                    refreshNavButton(q.id());
                }
            });
        }

        box.setPadding(new Insets(18));
        box.getStyleClass().add("question-card");
        return box;
    }

    private void refreshNavButton(long questionId) {
        Button pill = navButtons.get(questionId);
        if (pill == null) return;
        pill.getStyleClass().removeAll("answered", "flagged");
        if (answered.contains(questionId)) {
            pill.getStyleClass().add("answered");
        }
        if (flagged.contains(questionId)) {
            pill.getStyleClass().add("flagged");
        }
    }

    private void updateProgress() {
        progress.setText("Completed " + answered.size() + " / " + totalQuestions);
    }

    private void tick() {
        countdown.setText(timer.format());
        if (timer.isLastMinute() && !countdown.getStyleClass().contains("warning")) {
            countdown.getStyleClass().add("warning");
        }
        if (timer.isExpired() && !submitting) {
            submit(true);
        }
    }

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
                        saveStatus.setText("Last synchronized at " + LocalTime.now().format(TIME));
                    },
                    err -> saveStatus.setText("Synchronization pending (retrying): " + Async.describe(err)));
        }
    }

    private void confirmAndSubmit() {
        String note = flagged.isEmpty()
                ? "Submit your examination now? Responses cannot be modified after submission."
                : "You have " + flagged.size() + " flagged item(s). Submit your examination now?";
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, note, ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("Confirm Submission");
        alert.setHeaderText("Finalize Examination Attempt");
        alert.showAndWait().filter(button -> button == ButtonType.OK).ifPresent(button -> submit(false));
    }

    private void submit(boolean automatic) {
        if (submitting) return;
        submitting = true;
        clockLine.stop();
        autosaveLine.stop();
        submitButton.setDisable(true);
        questionBox.setDisable(true);
        info.setText(automatic ? "Time expired: submitting..." : "Submitting...");

        Async.run(() -> {
                    for (Map.Entry<Long, String> entry : buffer.pending().entrySet()) {
                        try {
                            api.saveAnswer(session.sessionId(), entry.getKey(), entry.getValue());
                            buffer.markSaved(entry.getKey(), entry.getValue());
                        } catch (RuntimeException ignored) {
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
                    info.setText("Submission failed: " + Async.describe(err));
                    clockLine.play();
                    autosaveLine.play();
                });
    }
}