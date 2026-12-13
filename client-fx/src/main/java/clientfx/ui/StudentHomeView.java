package clientfx.ui;

import clientfx.api.ExamApi;
import clientfx.api.SessionInfo;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.Instant;
import java.util.function.Consumer;

/** The student picks an exam, then starts or resumes it. */
public class StudentHomeView {
    private final BorderPane root = new BorderPane();

    private record ExamOption(long id, String title, int minutes) {
        @Override
        public String toString() {
            return title + "  (" + minutes + " min, exam " + id + ")";
        }
    }

    public StudentHomeView(ExamApi api, Consumer<SessionInfo> onStarted, Runnable onSignOut) {
        ListView<ExamOption> exams = new ListView<>();
        exams.setPlaceholder(new Label("No exam is available yet."));
        Label status = new Label();
        status.setWrapText(true);

        Runnable load = () -> Async.run(api::listExams,
                nodes -> {
                    exams.getItems().clear();
                    Instant now = Instant.now();

                    for (JsonNode n : nodes) {
                        if ("PUBLISHED".equalsIgnoreCase(n.path("status").asText())) {

                            boolean isAvailable = true;
                            String startStr = n.path("startTime").asText("");
                            String endStr = n.path("endTime").asText("");

                            try {
                                if (!startStr.isEmpty()) {
                                    Instant start = Instant.parse(startStr);
                                    if (now.isBefore(start)) isAvailable = false;
                                }
                                if (!endStr.isEmpty()) {
                                    Instant end = Instant.parse(endStr);
                                    if (now.isAfter(end)) isAvailable = false;
                                }
                            } catch (Exception e) {
                                System.out.println("Date parsing error: " + e.getMessage());
                            }

                            if (isAvailable) {
                                exams.getItems().add(0, new ExamOption(n.path("id").asLong(),
                                        n.path("title").asText("Exam"), n.path("durationMinutes").asInt()));
                            }
                        }
                    }
                    if (exams.getItems().isEmpty()) {
                        status.setText("No exams are currently available for you.");
                    } else {
                        status.setText("");
                    }
                },
                err -> status.setText("Unable to load the exams. " + Async.describe(err)));

        Button start = new Button("Start or resume");
        start.disableProperty().bind(exams.getSelectionModel().selectedItemProperty().isNull());
        Button refresh = new Button("Refresh");
        refresh.getStyleClass().add("secondary");
        refresh.setOnAction(e -> load.run());
        start.setOnAction(e -> {
            ExamOption exam = exams.getSelectionModel().getSelectedItem();
            status.setText("Opening the exam...");
            long student = api.getUserId();
            Async.run(() -> api.startSession(exam.id(), student),
                    onStarted,
                    err -> status.setText("Unable to open this exam. " + Async.describe(err)));
        });

        exams.getStyleClass().add("exam-list");
        exams.setCellFactory(view -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(ExamOption exam, boolean empty) {
                super.updateItem(exam, empty);
                setText(null);
                if (empty || exam == null) {
                    setGraphic(null);
                    return;
                }
                Label name = new Label(exam.title());
                name.getStyleClass().add("question-title");
                Label info = new Label(exam.minutes() + " minutes  \u2022  Exam " + exam.id());
                info.getStyleClass().add("muted");
                javafx.scene.layout.Region gap = new javafx.scene.layout.Region();
                HBox.setHgrow(gap, javafx.scene.layout.Priority.ALWAYS);
                Button open = new Button("Start");
                open.setOnAction(e -> {
                    view.getSelectionModel().select(exam);
                    start.fire();
                });
                HBox row = new HBox(12, new VBox(4, name, info), gap, open);
                row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                row.getStyleClass().add("exam-card");
                setGraphic(row);
            }
        });

        Label heading = new Label("Available exams");
        heading.getStyleClass().add("title");
        VBox card = new VBox(16, heading, exams, new HBox(10, refresh), status);
        card.getStyleClass().add("card");
        card.setMaxWidth(720);
        VBox wrapper = new VBox(card);
        wrapper.setPadding(new Insets(20));

        root.getStyleClass().add("page");
        root.setTop(Header.of("Student space", api.getUserName(), api.getUserRole(), onSignOut));
        root.setCenter(wrapper);
        load.run();
    }

    public Parent root() {
        return root;
    }
}