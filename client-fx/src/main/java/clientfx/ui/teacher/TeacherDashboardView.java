package clientfx.ui.teacher;

import clientfx.api.ExamApi;
import clientfx.api.QuestionScore;
import clientfx.api.ResultInfo;
import clientfx.ui.Async;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class TeacherDashboardView {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final ExamApi api;
    private final Runnable onBack;
    private final BorderPane root = new BorderPane();
    private final Label statusLabel = new Label("Ready");

    public TeacherDashboardView(ExamApi api, Runnable onBack) {
        this.api = api;
        this.onBack = onBack;

        Button backBtn = new Button("Return to Portal");
        backBtn.getStyleClass().add("secondary");
        backBtn.setOnAction(e -> onBack.run());

        Label headerTitle = new Label("Faculty Assessment Console");
        headerTitle.getStyleClass().add("header-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox topBar = new HBox(16, headerTitle, spacer, backBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(14, 20, 14, 20));
        topBar.getStyleClass().add("header-bar");

        TabPane tabs = new TabPane(
                new Tab("Item Bank Authoring", buildQuestionEditorTab()),
                new Tab("Examination Builder & Schedule", buildExamBuilderTab()),
                new Tab("Cohort Results & CSV Export", buildResultsTab())
        );
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        statusLabel.getStyleClass().add("muted");
        HBox bottomBar = new HBox(statusLabel);
        bottomBar.setPadding(new Insets(10, 20, 10, 20));
        bottomBar.getStyleClass().add("footer-bar");

        root.getStyleClass().add("page");
        root.setTop(topBar);
        root.setCenter(tabs);
        root.setBottom(bottomBar);
    }

    public Parent root() {
        return root;
    }

    private VBox buildQuestionEditorTab() {
        ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList(
                "MCQ", "TRUE_FALSE", "SHORT_NUMERIC"));
        typeBox.setValue("MCQ");

        ComboBox<String> difficultyBox = new ComboBox<>(FXCollections.observableArrayList(
                "EASY", "MEDIUM", "HARD"));
        difficultyBox.setValue("MEDIUM");

        TextField tagField = new TextField("general");
        TextField promptField = new TextField();
        promptField.setPromptText("Enter formal question statement...");
        TextField choicesField = new TextField("A:Option 1|B:Option 2|C:Option 3");
        TextField correctField = new TextField("A");
        TextField toleranceField = new TextField("0.01");

        Button saveBtn = new Button("Save Item to Bank");
        saveBtn.setOnAction(e -> {
            ObjectNode payload = MAPPER.createObjectNode();
            payload.put("type", typeBox.getValue());
            payload.put("difficulty", difficultyBox.getValue());
            payload.put("tag", tagField.getText().trim());
            payload.put("prompt", promptField.getText().trim());
            payload.put("correctAnswer", correctField.getText().trim());
            if ("SHORT_NUMERIC".equals(typeBox.getValue())) {
                try {
                    payload.put("tolerance", Double.parseDouble(toleranceField.getText().trim()));
                } catch (NumberFormatException ignored) {
                    payload.put("tolerance", 0.0);
                }
            }
            ArrayNode choiceArr = payload.putArray("choices");
            for (String part : choicesField.getText().split("\\|")) {
                if (!part.isBlank()) {
                    choiceArr.add(part.trim());
                }
            }

            saveBtn.setDisable(true);
            Async.run(() -> api.createQuestion(payload),
                    id -> {
                        saveBtn.setDisable(false);
                        statusLabel.setText("Saved question item #" + id + " to the bank.");
                    },
                    err -> {
                        saveBtn.setDisable(false);
                        statusLabel.setText("Unable to save item: " + Async.describe(err));
                    });
        });

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.addRow(0, new Label("Item Type"), typeBox, new Label("Difficulty"), difficultyBox);
        grid.addRow(1, new Label("Topic Tag"), tagField, new Label("Correct Answer"), correctField);
        grid.addRow(2, new Label("Prompt"), promptField);
        grid.addRow(3, new Label("Choices (a|b)"), choicesField, new Label("Numeric Tolerance"), toleranceField);

        VBox box = new VBox(16, grid, saveBtn);
        box.setPadding(new Insets(24));
        box.getStyleClass().add("card");
        VBox wrapper = new VBox(box);
        wrapper.setPadding(new Insets(20));
        return wrapper;
    }

    private VBox buildExamBuilderTab() {
        TextField titleField = new TextField("Midterm Examination");
        TextField tagFilterField = new TextField("general");
        TextField seedField = new TextField("42");
        Spinner<Integer> durationSpinner = new Spinner<>(5, 240, 45);
        Spinner<Integer> easySpinner = new Spinner<>(0, 50, 2);
        Spinner<Integer> mediumSpinner = new Spinner<>(0, 50, 2);
        Spinner<Integer> hardSpinner = new Spinner<>(0, 50, 1);

        Button createBtn = new Button("Create & Publish Assessment");
        createBtn.setOnAction(e -> {
            long seed;
            try {
                seed = Long.parseLong(seedField.getText().trim());
            } catch (NumberFormatException ex) {
                statusLabel.setText("Random seed must be a valid integer.");
                return;
            }
            Map<String, Integer> quotas = new LinkedHashMap<>();
            quotas.put("EASY", easySpinner.getValue());
            quotas.put("MEDIUM", mediumSpinner.getValue());
            quotas.put("HARD", hardSpinner.getValue());

            Instant start = Instant.now().minus(5, ChronoUnit.MINUTES);
            Instant end = Instant.now().plus(7, ChronoUnit.DAYS);
            String title = titleField.getText().trim();
            String tag = tagFilterField.getText().trim();
            int duration = durationSpinner.getValue();

            createBtn.setDisable(true);
            Async.run(() -> api.createRandomExam(title, start, end, duration, tag, quotas, seed, List.of()),
                    examId -> {
                        createBtn.setDisable(false);
                        statusLabel.setText("Published examination #" + examId + " (seed " + seed + ").");
                    },
                    err -> {
                        createBtn.setDisable(false);
                        statusLabel.setText("Unable to publish examination: " + Async.describe(err));
                    });
        });

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.addRow(0, new Label("Title"), titleField, new Label("Duration (min)"), durationSpinner);
        grid.addRow(1, new Label("Topic Tag"), tagFilterField, new Label("Selection Seed"), seedField);
        grid.addRow(2, new Label("Easy Quota"), easySpinner, new Label("Medium Quota"), mediumSpinner);
        grid.addRow(3, new Label("Hard Quota"), hardSpinner);

        VBox box = new VBox(16, grid, createBtn);
        box.setPadding(new Insets(24));
        box.getStyleClass().add("card");
        VBox wrapper = new VBox(box);
        wrapper.setPadding(new Insets(20));
        return wrapper;
    }

    private VBox buildResultsTab() {
        TextField examIdField = new TextField("1");
        Button loadBtn = new Button("Load Results & Analytics");
        Button exportCsvBtn = new Button("Export CSV");
        exportCsvBtn.getStyleClass().add("secondary");

        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Score Range");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Candidates");
        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle("Cohort Score Distribution");
        chart.setLegendVisible(false);
        chart.setPrefHeight(260);

        TextArea statsArea = new TextArea();
        statsArea.setEditable(false);
        statsArea.setPrefRowCount(8);

        loadBtn.setOnAction(e -> {
            long examId;
            try {
                examId = Long.parseLong(examIdField.getText().trim());
            } catch (NumberFormatException ex) {
                statusLabel.setText("Examination ID must be numeric.");
                return;
            }
            loadBtn.setDisable(true);
            Async.run(() -> api.fetchExamResults(examId),
                    results -> {
                        loadBtn.setDisable(false);
                        renderDistribution(chart, statsArea, results);
                        statusLabel.setText("Loaded " + results.size() + " graded record(s) for examination #" + examId + ".");
                    },
                    err -> {
                        loadBtn.setDisable(false);
                        statusLabel.setText("Unable to load results: " + Async.describe(err));
                    });
        });

        exportCsvBtn.setOnAction(e -> {
            long examId;
            try {
                examId = Long.parseLong(examIdField.getText().trim());
            } catch (NumberFormatException ex) {
                statusLabel.setText("Examination ID must be numeric.");
                return;
            }
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Export Examination Results (CSV)");
            chooser.setInitialFileName("exam-" + examId + "-results.csv");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
            File target = chooser.showSaveDialog(root.getScene() == null ? null : root.getScene().getWindow());
            if (target == null) return;

            exportCsvBtn.setDisable(true);
            Async.run(() -> {
                        try {
                            String csv = api.downloadExamResultsCsv(examId);
                            Files.writeString(target.toPath(), csv, StandardCharsets.UTF_8);
                            return target.getAbsolutePath();
                        } catch (IOException ex) {
                            throw new java.io.UncheckedIOException(ex);
                        }
                    },
                    path -> {
                        exportCsvBtn.setDisable(false);
                        statusLabel.setText("Exported CSV report to " + path);
                    },
                    err -> {
                        exportCsvBtn.setDisable(false);
                        statusLabel.setText("CSV export failed: " + Async.describe(err));
                    });
        });

        HBox controls = new HBox(10, new Label("Examination ID"), examIdField, loadBtn, exportCsvBtn);
        controls.setAlignment(Pos.CENTER_LEFT);
        VBox box = new VBox(16, controls, chart, statsArea);
        box.setPadding(new Insets(24));
        return box;
    }

    private void renderDistribution(BarChart<String, Number> chart, TextArea statsArea, List<ResultInfo> results) {
        Map<String, Integer> buckets = new LinkedHashMap<>();
        buckets.put("0-20%", 0);
        buckets.put("21-40%", 0);
        buckets.put("41-60%", 0);
        buckets.put("61-80%", 0);
        buckets.put("81-100%", 0);

        Map<Long, Double> earnedByQ = new TreeMap<>();
        Map<Long, Double> maxByQ = new TreeMap<>();
        Map<Long, Integer> countByQ = new TreeMap<>();

        for (ResultInfo r : results) {
            double pct = r.maxScore() > 0 ? (100.0 * r.totalScore() / r.maxScore()) : 0.0;
            String bucket;
            if (pct <= 20.0) bucket = "0-20%";
            else if (pct <= 40.0) bucket = "21-40%";
            else if (pct <= 60.0) bucket = "41-60%";
            else if (pct <= 80.0) bucket = "61-80%";
            else bucket = "81-100%";
            buckets.merge(bucket, 1, Integer::sum);

            for (QuestionScore qs : r.questions()) {
                earnedByQ.merge(qs.questionId(), qs.earnedPoints(), Double::sum);
                maxByQ.merge(qs.questionId(), qs.maxPoints(), Double::sum);
                countByQ.merge(qs.questionId(), 1, Integer::sum);
            }
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        buckets.forEach((label, count) -> series.getData().add(new XYChart.Data<>(label, count)));
        chart.getData().setAll(series);

        StringBuilder sb = new StringBuilder();
        sb.append("Graded submissions: ").append(results.size()).append("\nPer-item average:\n");
        for (Long qId : earnedByQ.keySet()) {
            int n = Math.max(1, countByQ.getOrDefault(qId, 1));
            double avgEarned = earnedByQ.get(qId) / n;
            double avgMax = maxByQ.getOrDefault(qId, 0.0) / n;
            sb.append(String.format(Locale.ROOT, "  Item #%d: %.2f / %.2f%n", qId, avgEarned, avgMax));
        }
        statsArea.setText(sb.toString());
    }
}