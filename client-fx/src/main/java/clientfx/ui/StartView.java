package clientfx.ui;

import javafx.geometry.Pos;
import clientfx.api.ExamApi;
import clientfx.api.SessionInfo;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.OptionalLong;
import java.util.function.Consumer;

public class StartView {
    private final VBox root = new VBox(14);

    public StartView(ExamApi api, Consumer<SessionInfo> onStarted) {
        Label title = new Label("Online Exam Platform");
        title.getStyleClass().add("title");
        Label subtitle = new Label("Enter your identifiers to start, or to resume an exam in progress.");
        subtitle.getStyleClass().add("muted");

        TextField studentId = new TextField("7");
        TextField examId = new TextField("1");
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("Student id"), studentId);
        form.addRow(1, new Label("Exam id"), examId);

        Button start = new Button("Start / resume exam");
        start.setDefaultButton(true);
        Label status = new Label();
        status.setWrapText(true);
        status.getStyleClass().add("secondary");

        start.setOnAction(e -> {
            OptionalLong student = parse(studentId.getText());
            OptionalLong exam = parse(examId.getText());
            if (student.isEmpty() || exam.isEmpty()) {
                status.setText("Student id and exam id must be numbers.");
                return;
            }
            long s = student.getAsLong();
            long x = exam.getAsLong();
            start.setDisable(true);
            status.setText("Contacting the exam service...");
            Async.run(() -> api.startSession(x, s),
                    session -> {
                        start.setDisable(false);
                        onStarted.accept(session);
                    },
                    err -> {
                        start.setDisable(false);
                        status.setText(Async.describe(err));
                    });
        });

        Label helper = new Label("Teacher helper: create a demo exam (questions 1 and 2)");
        helper.getStyleClass().add("section-title");
        Spinner<Integer> minutes = new Spinner<>(1, 180, 10);
        minutes.setEditable(true);
        Button create = new Button("Create and publish");
        create.getStyleClass().add("secondary");
        create.setOnAction(e -> {
            int duration = minutes.getValue();
            create.setDisable(true);
            status.setText("Creating the demo exam...");
            Async.run(() -> api.createDemoExam(duration),
                    id -> {
                        create.setDisable(false);
                        examId.setText(String.valueOf(id));
                        status.setText("Demo exam #" + id + " created (" + duration + " min). Click Start.");
                    },
                    err -> {
                        create.setDisable(false);
                        status.setText(Async.describe(err));
                    });
        });
        HBox helperRow = new HBox(10, new Label("Duration (minutes)"), minutes, create);

        VBox card = new VBox(14, title, subtitle, form, start, new Separator(), helper, helperRow, status);
        card.getStyleClass().add("card");
        card.setMaxWidth(520);
        root.getStyleClass().add("page");
        root.setAlignment(Pos.TOP_CENTER);
        root.setPadding(new Insets(30));
        root.getChildren().add(card);
    }

    public Parent root() {
        return root;
    }

    private static OptionalLong parse(String text) {
        try {
            return OptionalLong.of(Long.parseLong(text.trim()));
        } catch (NumberFormatException e) {
            return OptionalLong.empty();
        }
    }
}
