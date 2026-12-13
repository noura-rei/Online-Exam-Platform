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
import java.util.ArrayList;
import java.util.TreeSet;
import java.util.prefs.Preferences;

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
    private final Label saveStatus = new Label("Your answers are saved every 10 seconds");
    private final Label progress = new Label();
    private final Label info = new Label();
    private final Button submitButton = new Button("Submit exam");
    private final VBox questionBox = new VBox(16);
    private final List<QuestionItem> questions;
    private final List<VBox> pages = new ArrayList<>();
    private final Button previousButton = new Button("Previous");
    private final Button nextButton = new Button("Next");
    private final Button flagButton = new Button();
    private final Button nextFlaggedButton = new Button();
    private final Preferences preferences = Preferences.userNodeForPackage(ExamView.class);
    private final String flagKey;
    private int current = 0;
    private final javafx.scene.control.ProgressBar progressBar = new javafx.scene.control.ProgressBar(0);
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
        this.questions = questions;
        this.flagKey = "flags-" + session.sessionId() + "-" + session.studentId()
                + "-" + session.deadline().getEpochSecond();
        buffer.load(session.answers());
        session.answers().forEach((id, value) -> {
            if (value != null && !value.isBlank()) answered.add(id);
        });
        for (String id : preferences.get(flagKey, "").split(",")) {
            if (!id.isBlank()) flagged.add(Long.parseLong(id));
        }
        updateProgress();

        // ----- header -----
        Label title = new Label("Exam in progress");
        title.getStyleClass().add("header-title");
        Label timeLeft = new Label("Time left");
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
        Label navLabel = new Label("Questions:");
        navLabel.getStyleClass().add("section-title");
        navBar.getChildren().add(navLabel);

        for (int i = 0; i < questions.size(); i++) {
            int index = i;
            Button pill = new Button(String.valueOf(i + 1));
            pill.getStyleClass().add("nav-pill");
            pill.setOnAction(e -> showPage(index));
            navButtons.put(questions.get(i).id(), pill);
            refreshNavButton(questions.get(i).id());
            navBar.getChildren().add(pill);
        }

        // ----- questions -----
        int number = 1;
        for (QuestionItem q : questions) {
            pages.add(questionBlock(number++, q));
        }
        questionBox.setPadding(new Insets(24));
        questionBox.setMaxWidth(880);
        StackPane centered = new StackPane(questionBox);
        centered.setAlignment(Pos.TOP_CENTER);
        ScrollPane scroll = new ScrollPane(centered);
        scroll.setFitToWidth(true);

        previousButton.getStyleClass().add("secondary");
        previousButton.setOnAction(e -> showPage(current - 1));
        nextButton.setOnAction(e -> showPage(current + 1));
        flagButton.getStyleClass().add("secondary");
        flagButton.setOnAction(e -> toggleFlag());
        nextFlaggedButton.getStyleClass().add("secondary");
        nextFlaggedButton.setOnAction(e -> goToNextFlagged());
        HBox pager = new HBox(10, previousButton, nextButton, flagButton, nextFlaggedButton);
        pager.setAlignment(Pos.CENTER);
        pager.setPadding(new Insets(10));

        progressBar.setMaxWidth(Double.MAX_VALUE);
        VBox centerContent = new VBox(progressBar, navBar, scroll, pager);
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

        showPage(0);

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
        Label text = new Label("Question " + number + " of " + totalQuestions + "\n\n" + q.text());
        text.setWrapText(true);
        text.getStyleClass().add("question-title");
        HBox.setHgrow(text, Priority.ALWAYS);

        HBox titleRow = new HBox(text);
        VBox box = new VBox(10, titleRow);

        if (q.choices().isEmpty()) {
            TextField numericInput = new TextField();
            numericInput.setPromptText("Type a number, for example 3.14");
            numericInput.setMaxWidth(280);
            String saved = session.answers().get(q.id());
            if (saved != null) {
                numericInput.setText(saved);
            }
            numericInput.textProperty().addListener((obs, oldVal, newVal) -> {
                String trimmed = newVal == null ? "" : newVal.trim();
                buffer.set(q.id(), trimmed);
                if (trimmed.isEmpty()) {
                    answered.remove(q.id());
                } else {
                    answered.add(q.id());
                }
                updateProgress();
                refreshNavButton(q.id());
            });
            box.getChildren().add(numericInput);
        } else {
            ToggleGroup group = new ToggleGroup();
            for (Choice c : q.choices()) {
                RadioButton radio = new RadioButton(c.label());
                radio.setUserData(c.value());
                radio.getStyleClass().add("choice");
                radio.setMaxWidth(Double.MAX_VALUE);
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

    private void showPage(int index) {
        if (index < 0 || index >= pages.size()) return;
        current = index;
        questionBox.getChildren().setAll(pages.get(index));
        questions.forEach(q -> refreshNavButton(q.id()));
        updatePager();
    }

    private void updatePager() {
        previousButton.setDisable(current == 0);
        nextButton.setDisable(current >= pages.size() - 1);
        flagButton.setText(flagged.contains(questions.get(current).id())
                ? "Remove review flag" : "Flag for review");
        nextFlaggedButton.setText("Next flagged (" + flagged.size() + ")");
        nextFlaggedButton.setDisable(flagged.isEmpty());
    }

    private void toggleFlag() {
        long id = questions.get(current).id();
        if (!flagged.remove(id)) flagged.add(id);
        preferences.put(flagKey, String.join(",",
                new TreeSet<>(flagged).stream().map(String::valueOf).toList()));
        refreshNavButton(id);
        updatePager();
    }

    private void goToNextFlagged() {
        for (int step = 1; step <= questions.size(); step++) {
            int index = (current + step) % questions.size();
            if (flagged.contains(questions.get(index).id())) {
                showPage(index);
                return;
            }
        }
    }

    private void refreshNavButton(long questionId) {
        Button pill = navButtons.get(questionId);
        if (pill == null) return;
        pill.getStyleClass().removeAll("answered", "flagged", "current");
        if (answered.contains(questionId)) {
            pill.getStyleClass().add("answered");
        }
        if (flagged.contains(questionId)) {
            pill.getStyleClass().add("flagged");
        }
        if (!pages.isEmpty() && questions.get(current).id() == questionId) {
            pill.getStyleClass().add("current");
        }
    }

    private void updateProgress() {
        progressBar.setProgress(totalQuestions == 0 ? 0 : (double) answered.size() / totalQuestions);
        progress.setText("Answered " + answered.size() + " / " + totalQuestions);
    }

    private void tick() {
        countdown.setText(timer.format());
        if (java.time.Duration.between(java.time.Instant.now(), session.deadline()).toSeconds() <= 300
                && !countdown.getStyleClass().contains("soon")) {
            countdown.getStyleClass().add("soon");
        }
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
                        saveStatus.setText("Last saved at " + LocalTime.now().format(TIME));
                    },
                    err -> saveStatus.setText("Not saved yet, trying again. " + Async.describe(err)));
        }
    }

    /** Before submitting, lists what is still unanswered or flagged and lets the student go back. */
    private void confirmAndSubmit() {
        List<Integer> missing = new ArrayList<>();
        List<Integer> review = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            long id = questions.get(i).id();
            if (!answered.contains(id)) missing.add(i + 1);
            if (flagged.contains(id)) review.add(i + 1);
        }
        String note = "Unanswered questions: " + describe(missing)
                + "\nFlagged for review: " + describe(review)
                + "\n\nYou cannot change your answers after submitting.";
        ButtonType send = new ButtonType("Submit");
        ButtonType goBack = new ButtonType("Go back and review");
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, note, send, goBack);
        alert.setTitle("Submit exam");
        alert.setHeaderText("Check before submitting");
        ButtonType choice = alert.showAndWait().orElse(goBack);
        if (choice == send) {
            submit(false);
        } else if (!review.isEmpty()) {
            showPage(review.get(0) - 1);
        } else if (!missing.isEmpty()) {
            showPage(missing.get(0) - 1);
        }
    }

    private static String describe(List<Integer> numbers) {
        return numbers.isEmpty() ? "none"
                : String.join(", ", numbers.stream().map(String::valueOf).toList());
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
                        } catch (RuntimeException failure) {
                            // Do not lose an answer silently while there is still time.
                            if (!automatic) throw failure;
                        }
                    }
                    api.submit(session.sessionId());
                    return null;
                },
                ok -> {
                    preferences.remove(flagKey);
                    onSubmitted.run();
                },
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