package clientfx.ui;

import clientfx.api.ApiException;
import clientfx.api.ExamApi;
import clientfx.api.SessionInfo;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class StartView {
    private final HBox root = new HBox();

    public StartView(ExamApi api, Consumer<SessionInfo> onStarted) {
        this(api, onStarted, () -> {});
    }

    public StartView(ExamApi api, Consumer<SessionInfo> onStarted, Runnable onOpenTeacher) {
        root.getChildren().addAll(buildHero(), buildFormPanel(api, onStarted, onOpenTeacher));
    }

    public Parent root() {
        return root;
    }

    private VBox buildHero() {
        Label kicker = new Label("INSTITUTIONAL ASSESSMENT PORTAL");
        kicker.getStyleClass().add("hero-kicker");

        Label brand = new Label("Academic Examination System");
        brand.getStyleClass().add("hero-title");
        brand.setWrapText(true);

        Label tagline = new Label("Secure digital examination delivery with server-authoritative timing, continuous response persistence, and automated evaluation.");
        tagline.getStyleClass().add("hero-text");
        tagline.setWrapText(true);

        VBox features = new VBox(10,
                feature("Server-enforced examination deadlines"),
                feature("Automatic response synchronization every 10 seconds"),
                feature("Session recovery following disconnection or restart"),
                feature("Asynchronous grading and structured score reports"));

        VBox hero = new VBox(20, kicker, brand, tagline, features);
        hero.getStyleClass().add("hero");
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setPadding(new Insets(56));
        hero.prefWidthProperty().bind(root.widthProperty().multiply(0.42));
        return hero;
    }

    private static Label feature(String text) {
        Label label = new Label("\u2713  " + text);
        label.getStyleClass().add("hero-feature");
        label.setWrapText(true);
        return label;
    }

    private StackPane buildFormPanel(ExamApi api, Consumer<SessionInfo> onStarted, Runnable onOpenTeacher) {
        Label title = new Label("Candidate & Faculty Access");
        title.getStyleClass().add("title");
        Label subtitle = new Label("Sign in with your institutional account to begin an assessment or access the faculty console.");
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);

        TextField email = new TextField();
        email.setPromptText("name@university.edu");
        PasswordField password = new PasswordField();
        password.setPromptText("Password");
        Button signIn = new Button("Sign In");
        signIn.setDefaultButton(true);

        TextField studentId = new TextField();
        studentId.setPromptText("Filled automatically after sign-in");
        studentId.setEditable(false);

        ComboBox<ExamOption> examPicker = new ComboBox<>();
        examPicker.setPromptText("Select an examination");
        examPicker.setPrefWidth(245);

        Button refreshExamsBtn = new Button("Refresh");
        refreshExamsBtn.getStyleClass().add("secondary");

        email.setPrefWidth(320);
        password.setPrefWidth(320);
        studentId.setPrefWidth(320);

        Label status = new Label();
        status.setWrapText(true);
        setStatus(status, "", "muted");

        Runnable loadAvailableExams = () -> Async.run(
                api::listExams,
                nodes -> {
                    ExamOption previous = examPicker.getValue();
                    List<ExamOption> options = new ArrayList<>();
                    for (JsonNode n : nodes) {
                        long id = n.path("id").asLong();
                        String examTitle = n.path("title").asText("Examination #" + id);
                        String examStatus = n.path("status").asText("OPEN");
                        int duration = n.path("durationMinutes").asInt(30);
                        if (examStatus.isBlank()
                                || "PUBLISHED".equalsIgnoreCase(examStatus)
                                || "OPEN".equalsIgnoreCase(examStatus)) {
                            options.add(new ExamOption(id, examTitle, examStatus, duration));
                        }
                    }
                    examPicker.setItems(FXCollections.observableArrayList(options));
                    if (previous != null) {
                        options.stream()
                                .filter(o -> o.id() == previous.id())
                                .findFirst()
                                .ifPresent(examPicker::setValue);
                    } else if (!options.isEmpty()) {
                        examPicker.setValue(options.get(0));
                    }
                },
                err -> setStatus(status, "Could not load exams: " + Async.describe(err), "status-error")
        );

        refreshExamsBtn.setOnAction(e -> loadAvailableExams.run());

        HBox examRow = new HBox(8, examPicker, refreshExamsBtn);
        examRow.setAlignment(Pos.CENTER_LEFT);

        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(12);
        form.addRow(0, new Label("Email"), email);
        form.addRow(1, new Label("Password"), password);
        form.addRow(2, new Label("Candidate ID"), studentId);
        form.addRow(3, new Label("Examination"), examRow);

        Button start = new Button("Begin / Resume Examination");
        start.setDisable(true);
        Button openTeacher = new Button("Faculty Workspace");
        openTeacher.getStyleClass().add("secondary");
        openTeacher.setDisable(true);
        HBox actionRow = new HBox(10, signIn, start, openTeacher);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        // ---- Sign in ----
        signIn.setOnAction(e -> {
            if (email.getText().isBlank() || password.getText().isEmpty()) {
                setStatus(status, "Enter your email and password.", "status-error");
                return;
            }
            signIn.setDisable(true);
            setStatus(status, "Signing in...", "muted");
            Async.run(() -> api.login(email.getText(), password.getText()),
                    role -> {
                        signIn.setDisable(false);
                        password.clear();
                        if (api.getUserId() != null) {
                            studentId.setText(String.valueOf(api.getUserId()));
                        }
                        boolean teacher = "TEACHER".equals(role) || "ADMIN".equals(role);
                        start.setDisable(teacher);          // candidates only
                        openTeacher.setDisable(!teacher);   // faculty only
                        setStatus(status, "Signed in as " + role + ".", "status-ok");
                        loadAvailableExams.run();
                    },
                    err -> {
                        signIn.setDisable(false);
                        boolean bad = err instanceof ApiException a && a.status() == 401;
                        setStatus(status, bad ? "Invalid email or password." : Async.describe(err), "status-error");
                    });
        });

        openTeacher.setOnAction(e -> onOpenTeacher.run());

        // ---- Start exam ----
        start.setOnAction(e -> {
            ExamOption selected = examPicker.getValue();
            if (api.getUserId() == null || selected == null) {
                setStatus(status, "Sign in first and select an examination.", "status-error");
                return;
            }
            long s = api.getUserId();
            long x = selected.id();
            start.setDisable(true);
            setStatus(status, "Contacting the examination service...", "muted");
            Async.run(() -> api.startSession(x, s),
                    session -> {
                        start.setDisable(false);
                        onStarted.accept(session);
                    },
                    err -> {
                        start.setDisable(false);
                        boolean missing = err instanceof ApiException a && a.status() == 404;
                        setStatus(status, missing
                                ? "Examination not found. Refresh and pick another examination."
                                : Async.describe(err), "status-error");
                    });
        });

        // ---- Custom exam create & publish ----
        Label helper = new Label("Faculty Assessment Setup");
        helper.getStyleClass().add("section-title");
        Label helperDesc = new Label("Configure and publish an examination with your chosen title, duration, and question IDs (leave IDs blank to include all existing questions).");
        helperDesc.getStyleClass().add("muted");
        helperDesc.setWrapText(true);

        TextField examTitleField = new TextField();
        examTitleField.setPromptText("Exam title (e.g. Midterm Exam)");

        TextField questionIdsField = new TextField();
        questionIdsField.setPromptText("Question IDs (e.g. 1 or 1, 2)");

        GridPane customGrid = new GridPane();
        customGrid.setHgap(10);
        customGrid.setVgap(8);
        customGrid.addRow(0, new Label("Title"), examTitleField);
        customGrid.addRow(1, new Label("Question IDs"), questionIdsField);
        GridPane.setHgrow(examTitleField, Priority.ALWAYS);
        GridPane.setHgrow(questionIdsField, Priority.ALWAYS);

        Spinner<Integer> minutes = new Spinner<>(1, 180, 30);
        minutes.setEditable(true);
        minutes.setPrefWidth(100);
        Button create = new Button("Create & Publish");
        create.getStyleClass().add("secondary");
        create.setMinWidth(Region.USE_PREF_SIZE);
        create.disableProperty().bind(openTeacher.disableProperty()); // faculty only
        create.setOnAction(e -> {
            List<Long> parsedIds;
            try {
                parsedIds = parseIdList(questionIdsField.getText());
            } catch (IllegalArgumentException ex) {
                setStatus(status, ex.getMessage(), "status-error");
                return;
            }
            String customTitle = examTitleField.getText();
            int duration = minutes.getValue();

            create.disableProperty().unbind();
            create.setDisable(true);
            setStatus(status, "Creating and publishing examination...", "muted");
            Async.run(() -> api.createAndPublishExam(customTitle, duration, parsedIds),
                    id -> {
                        create.disableProperty().bind(openTeacher.disableProperty());
                        setStatus(status, "Examination #" + id + " published (" + duration + " min).", "status-ok");
                        loadAvailableExams.run();
                    },
                    err -> {
                        create.disableProperty().bind(openTeacher.disableProperty());
                        setStatus(status, Async.describe(err), "status-error");
                    });
        });
        HBox helperRow = new HBox(10, new Label("Duration (min)"), minutes, create);
        helperRow.setAlignment(Pos.CENTER_LEFT);
        VBox setupBox = new VBox(8, helper, helperDesc, customGrid, helperRow);
        setupBox.getStyleClass().add("subcard");

        VBox card = new VBox(16, title, subtitle, form, actionRow, new Separator(), setupBox, status);
        card.getStyleClass().add("card");
        card.setMaxWidth(540);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        StackPane panel = new StackPane(card);
        panel.getStyleClass().add("page");
        panel.setPadding(new Insets(40));
        HBox.setHgrow(panel, Priority.ALWAYS);
        return panel;
    }

    private static List<Long> parseIdList(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        String[] parts = raw.split(",");
        List<Long> ids = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                long value = Long.parseLong(trimmed);
                if (value <= 0) {
                    throw new IllegalArgumentException("Question IDs must be positive numbers.");
                }
                ids.add(value);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Invalid question ID: \"" + trimmed + "\". Use comma-separated numbers.");
            }
        }
        return ids;
    }

    private static void setStatus(Label label, String text, String styleClass) {
        label.getStyleClass().removeAll("muted", "status-ok", "status-error");
        label.getStyleClass().add(styleClass);
        label.setText(text);
    }

    private record ExamOption(long id, String title, String status, int durationMinutes) {
        private String formattedStatus() {
            if (status == null || status.isBlank()) {
                return "Open";
            }
            return switch (status.trim().toUpperCase(java.util.Locale.ROOT)) {
                case "PUBLISHED" -> "Published";
                case "OPEN" -> "Open";
                default -> status.trim().substring(0, 1).toUpperCase(java.util.Locale.ROOT)
                        + status.trim().substring(1).toLowerCase(java.util.Locale.ROOT);
            };
        }

        @Override
        public String toString() {
            return title + " — " + formattedStatus() + " · " + durationMinutes + " min";
        }
    }
}