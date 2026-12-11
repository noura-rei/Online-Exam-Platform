package clientfx.ui;

import clientfx.api.ApiException;
import clientfx.api.ExamApi;
import clientfx.api.SessionInfo;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.OptionalLong;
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
        Label brand = new Label("Online Exam Platform");
        brand.getStyleClass().add("hero-title");
        brand.setWrapText(true);
        Label tagline = new Label("Timed exams, automatic saving and instant grading.");
        tagline.getStyleClass().add("hero-text");
        tagline.setWrapText(true);
        VBox features = new VBox(12,
                feature("Countdown driven by the server"),
                feature("Answers saved every 10 seconds"),
                feature("Resume after closing the client"),
                feature("Grading in a separate service, through RabbitMQ"));

        VBox hero = new VBox(26, brand, tagline, features);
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
        Label title = new Label("Welcome");
        title.getStyleClass().add("title");
        Label subtitle = new Label("Enter your identifiers to start, or to resume an exam in progress.");
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);

        TextField studentId = new TextField("7");
        TextField examId = new TextField("1");
        studentId.setPrefWidth(280);
        examId.setPrefWidth(280);
        GridPane form = new GridPane();
        form.setHgap(14);
        form.setVgap(12);
        form.addRow(0, new Label("Student id"), studentId);
        form.addRow(1, new Label("Exam id"), examId);

        Button start = new Button("Start / resume exam");
        start.setDefaultButton(true);
        Button openTeacher = new Button("Open Teacher Workspace");
        openTeacher.getStyleClass().add("secondary");
        openTeacher.setOnAction(e -> onOpenTeacher.run());
        HBox actionRow = new HBox(10, start, openTeacher);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        Label status = new Label();
        status.setWrapText(true);
        setStatus(status, "", "muted");

        start.setOnAction(e -> {
            OptionalLong student = parse(studentId.getText());
            OptionalLong exam = parse(examId.getText());
            if (student.isEmpty() || exam.isEmpty()) {
                setStatus(status, "Student id and exam id must be numbers.", "status-error");
                return;
            }
            long s = student.getAsLong();
            long x = exam.getAsLong();
            start.setDisable(true);
            setStatus(status, "Contacting the exam service...", "muted");
            Async.run(() -> api.startSession(x, s),
                    session -> {
                        start.setDisable(false);
                        onStarted.accept(session);
                    },
                    err -> {
                        start.setDisable(false);
                        boolean missing = err instanceof ApiException a && a.status() == 404;
                        setStatus(status, missing
                                ? "This exam does not exist: the services keep data in memory and lose it on restart. Create a demo exam below."
                                : Async.describe(err), "status-error");
                    });
        });

        Label helper = new Label("Teacher helper: create a demo exam (questions 1 and 2)");
        helper.getStyleClass().add("section-title");
        helper.setWrapText(true);
        Spinner<Integer> minutes = new Spinner<>(1, 180, 10);
        minutes.setEditable(true);
        minutes.setPrefWidth(110);
        Button create = new Button("Create and publish");
        create.getStyleClass().add("secondary");
        create.setMinWidth(Region.USE_PREF_SIZE);
        create.setOnAction(e -> {
            int duration = minutes.getValue();
            create.setDisable(true);
            setStatus(status, "Creating the demo exam...", "muted");
            Async.run(() -> api.createDemoExam(duration),
                    id -> {
                        create.setDisable(false);
                        examId.setText(String.valueOf(id));
                        setStatus(status, "Demo exam #" + id + " created (" + duration + " min). Click Start.", "status-ok");
                    },
                    err -> {
                        create.setDisable(false);
                        setStatus(status, Async.describe(err), "status-error");
                    });
        });
        HBox helperRow = new HBox(10, new Label("Duration (min)"), minutes, create);
        helperRow.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(16, title, subtitle, form, actionRow, new Separator(), helper, helperRow, status);
        card.getStyleClass().add("card");
        card.setMaxWidth(520);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        StackPane panel = new StackPane(card);
        panel.getStyleClass().add("page");
        panel.setPadding(new Insets(40));
        HBox.setHgrow(panel, Priority.ALWAYS);
        return panel;
    }

    private static void setStatus(Label label, String text, String styleClass) {
        label.getStyleClass().removeAll("muted", "status-ok", "status-error");
        label.getStyleClass().add(styleClass);
        label.setText(text);
    }

    private static OptionalLong parse(String text) {
        try {
            return OptionalLong.of(Long.parseLong(text.trim()));
        } catch (NumberFormatException e) {
            return OptionalLong.empty();
        }
    }
}
