package clientfx.ui.teacher;

import clientfx.api.ExamApi;
import clientfx.api.QuestionScore;
import clientfx.api.ResultInfo;
import clientfx.ui.Async;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.application.Platform;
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
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Spinner;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class TeacherDashboardView {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final ExamApi api;
    private final Runnable onBack;
    private final BorderPane root = new BorderPane();
    private final Label statusLabel = new Label("Ready");
    private final ListView<String> examsListView = new ListView<>();
    private final List<JsonNode> loadedExams = new ArrayList<>();

    private record BankQuestionItem(long id, String type, String difficulty, String tag, String content) {
        @Override
        public String toString() {
            String shortPrompt = content.length() > 75 ? content.substring(0, 72) + "..." : content;
            return type + " · " + difficulty + " · " + tag + " — " + shortPrompt;
        }
    }

    public TeacherDashboardView(ExamApi api, Runnable onBack) {
        this.api = api;
        this.onBack = onBack;

        Button backBtn = new Button("Return to Portal");
        backBtn.getStyleClass().add("secondary");
        backBtn.setMinWidth(Region.USE_PREF_SIZE);
        backBtn.setOnAction(e -> this.onBack.run());

        Label headerTitle = new Label("Faculty Assessment Console");
        headerTitle.getStyleClass().add("header-title");
        headerTitle.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topBar = new HBox(16, headerTitle, spacer, backBtn);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(14, 20, 14, 20));
        topBar.getStyleClass().add("header-bar");

        TabPane tabs = new TabPane(
                new Tab("Item Bank Authoring", wrapInScroll(buildQuestionEditorTab())),
                new Tab("Examination Builder & Schedule", wrapInScroll(buildExamBuilderTab())),
                new Tab("Cohort Results & CSV Export", wrapInScroll(buildResultsTab()))
        );
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        statusLabel.getStyleClass().add("muted");
        statusLabel.setWrapText(true);
        HBox bottomBar = new HBox(statusLabel);
        bottomBar.setPadding(new Insets(10, 20, 10, 20));
        bottomBar.getStyleClass().add("footer-bar");

        root.getStyleClass().add("page");
        root.setTop(topBar);
        root.setCenter(tabs);
        root.setBottom(bottomBar);

        refreshExamsList();
    }

    public Parent root() {
        return root;
    }

    private static ScrollPane wrapInScroll(Parent content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return scroll;
    }

    private static String formatStatusLabel(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return "Scheduled";
        }
        String status = rawStatus.trim();
        return status.substring(0, 1).toUpperCase(Locale.ROOT)
                + status.substring(1).toLowerCase(Locale.ROOT);
    }

    private static List<JsonNode> toQuestionList(JsonNode arrayNode) {
        List<JsonNode> list = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode item : arrayNode) {
                if (item != null) {
                    list.add(item);
                }
            }
        }
        return list;
    }

    private void refreshExamsList() {
        Async.run(
                api::listExams,
                exams -> {
                    loadedExams.clear();
                    loadedExams.addAll(exams);
                    List<String> labels = new ArrayList<>();
                    for (JsonNode ex : exams) {
                        String title = ex.path("title").asText("Untitled Examination").trim();
                        String statusText = formatStatusLabel(ex.path("status").asText(""));
                        int dur = ex.path("durationMinutes").asInt();
                        labels.add(title + " — " + statusText + " · " + dur + " min");
                    }
                    examsListView.setItems(FXCollections.observableArrayList(labels));
                },
                err -> statusLabel.setText("Unable to load examinations: " + Async.describe(err))
        );
    }

    private VBox buildQuestionEditorTab() {
        ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList(
                "MCQ", "TRUE_FALSE", "SHORT_NUMERIC"));
        typeBox.setValue("MCQ");
        typeBox.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> difficultyBox = new ComboBox<>(FXCollections.observableArrayList(
                "EASY", "MEDIUM", "HARD"));
        difficultyBox.setValue("MEDIUM");
        difficultyBox.setMaxWidth(Double.MAX_VALUE);

        TextField tagField = new TextField("general");
        TextField promptField = new TextField();
        promptField.setPromptText("Enter formal question statement...");
        TextField choicesField = new TextField("A:Option 1|B:Option 2|C:Option 3");
        TextField correctField = new TextField("A");
        TextField toleranceField = new TextField("0.01");

        Runnable syncTypeState = () -> {
            String type = typeBox.getValue();
            String current = correctField.getText().trim();
            boolean isBoolean = "TRUE".equalsIgnoreCase(current) || "FALSE".equalsIgnoreCase(current);
            if ("TRUE_FALSE".equals(type)) {
                choicesField.setText("True / False");
                choicesField.setDisable(true);
                toleranceField.setDisable(true);
                if (!isBoolean) {
                    correctField.setText("TRUE");
                }
            } else if ("SHORT_NUMERIC".equals(type)) {
                choicesField.clear();
                choicesField.setDisable(true);
                toleranceField.setDisable(false);
                if ("A".equalsIgnoreCase(current) || isBoolean) {
                    correctField.setText("0");
                }
            } else {
                choicesField.setDisable(false);
                toleranceField.setDisable(true);
                if (choicesField.getText().isBlank() || "True / False".equals(choicesField.getText())) {
                    choicesField.setText("A:Option 1|B:Option 2|C:Option 3");
                }
                if (isBoolean || "0".equals(current)) {
                    correctField.setText("A");
                }
            }
        };
        typeBox.valueProperty().addListener((obs, oldV, newV) -> syncTypeState.run());
        syncTypeState.run();

        Button saveBtn = new Button("Save Item to Bank");
        saveBtn.setOnAction(e -> {
            String prompt = promptField.getText().trim();
            String correct = correctField.getText().trim();
            String type = typeBox.getValue();
            String tag = tagField.getText().trim().isEmpty() ? "general" : tagField.getText().trim();
            if (prompt.isEmpty() || correct.isEmpty()) {
                statusLabel.setText("Provide both a question prompt and a valid answer key.");
                return;
            }

            ObjectNode payload = MAPPER.createObjectNode();
            payload.put("content", prompt);
            payload.put("type", "SHORT_NUMERIC".equals(type) ? "SHORT_ANSWER" : type);
            payload.put("difficulty", difficultyBox.getValue());
            payload.put("tag", tag);
            payload.put("points", 1);
            ArrayNode options = payload.putArray("options");

            if ("SHORT_NUMERIC".equals(type)) {
                payload.put("expectedAnswer", correct);
                try {
                    payload.put("tolerance", Double.parseDouble(toleranceField.getText().trim()));
                } catch (NumberFormatException ignored) {
                    payload.put("tolerance", 0.0);
                }
            } else {
                String[] parts = "TRUE_FALSE".equals(type)
                        ? new String[]{"true:true", "false:false"}
                        : choicesField.getText().split("\\|");
                int correctCount = 0;
                for (String part : parts) {
                    String[] choice = part.split(":", 2);
                    if (choice.length < 2 || choice[1].isBlank()) {
                        continue;
                    }
                    boolean isCorrect = choice[0].trim().equalsIgnoreCase(correct);
                    if (isCorrect) {
                        correctCount++;
                    }
                    options.addObject()
                            .put("content", choice[1].trim())
                            .put("correct", isCorrect);
                }
                if (options.size() < 2 || correctCount != 1) {
                    statusLabel.setText("Use choices like A:Red|B:Green and one matching correct answer.");
                    return;
                }
            }

            saveBtn.setDisable(true);
            Async.run(() -> api.createQuestion(payload),
                    id -> {
                        saveBtn.setDisable(false);
                        promptField.clear();
                        statusLabel.setText("Saved " + type + " item (" + difficultyBox.getValue() + ") to the bank.");
                    },
                    err -> {
                        saveBtn.setDisable(false);
                        statusLabel.setText("Unable to save item: " + Async.describe(err));
                    });
        });

        GridPane grid = formGrid();
        grid.add(new Label("Item Type"), 0, 0);
        grid.add(typeBox, 1, 0);
        grid.add(new Label("Difficulty"), 2, 0);
        grid.add(difficultyBox, 3, 0);

        grid.add(new Label("Topic Tag"), 0, 1);
        grid.add(tagField, 1, 1);
        grid.add(new Label("Correct Answer"), 2, 1);
        grid.add(correctField, 3, 1);

        grid.add(new Label("Prompt"), 0, 2);
        grid.add(promptField, 1, 2, 3, 1);

        grid.add(new Label("Choices"), 0, 3);
        grid.add(choicesField, 1, 3);
        grid.add(new Label("Numeric Tolerance"), 2, 3);
        grid.add(toleranceField, 3, 3);

        VBox box = new VBox(16, grid, saveBtn);
        box.setPadding(new Insets(24));
        box.setMaxWidth(920);
        box.getStyleClass().add("card");

        VBox wrapper = new VBox(box);
        wrapper.setPadding(new Insets(20));
        return wrapper;
    }

    private static GridPane formGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);
        ColumnConstraints c0 = new ColumnConstraints();
        c0.setMinWidth(120);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        c1.setMinWidth(150);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setMinWidth(125);
        ColumnConstraints c3 = new ColumnConstraints();
        c3.setHgrow(Priority.ALWAYS);
        c3.setMinWidth(150);
        grid.getColumnConstraints().addAll(c0, c1, c2, c3);
        return grid;
    }

    private VBox buildExamBuilderTab() {
        TextField titleField = new TextField("Midterm Examination");
        TextField tagFilterField = new TextField("general");
        TextField seedField = new TextField("42");

        ComboBox<String> questionTypeFilter = new ComboBox<>(FXCollections.observableArrayList(
                "ALL", "MCQ", "TRUE_FALSE", "SHORT_NUMERIC"));
        questionTypeFilter.setValue("ALL");
        questionTypeFilter.setMaxWidth(Double.MAX_VALUE);

        Spinner<Integer> durationSpinner = spinner(5, 240, 45);
        Spinner<Integer> easySpinner = spinner(0, 50, 2);
        Spinner<Integer> mediumSpinner = spinner(0, 50, 2);
        Spinner<Integer> hardSpinner = spinner(0, 50, 1);

        ListView<BankQuestionItem> bankListView = new ListView<>();
        bankListView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        bankListView.setPrefHeight(165);
        bankListView.setFixedCellSize(28);

        Label bankHint = new Label(
                "Click Load Bank Questions to browse items from your bank. Select specific questions to hand-pick them, or leave selection empty to sample by difficulty quotas and seed.");
        bankHint.getStyleClass().add("muted");
        bankHint.setWrapText(true);

        Button loadBankBtn = new Button("Load Bank Questions");
        loadBankBtn.getStyleClass().add("secondary");

        Button clearSelectionBtn = new Button("Clear Selection");
        clearSelectionBtn.getStyleClass().add("secondary");
        clearSelectionBtn.setOnAction(e -> bankListView.getSelectionModel().clearSelection());

        Runnable reloadBankQuestions = () -> {
            String tag = tagFilterField.getText().trim();
            String selectedType = questionTypeFilter.getValue();
            loadBankBtn.setDisable(true);
            Async.run(
                    () -> filterQuestions(toQuestionList(api.fetchQuestions()), tag, selectedType),
                    matches -> {
                        loadBankBtn.setDisable(false);
                        List<BankQuestionItem> items = new ArrayList<>();
                        for (JsonNode q : matches) {
                            long qId = q.path("id").asLong();
                            String rawType = q.path("type").asText("MCQ").trim().toUpperCase(Locale.ROOT);
                            String uiType = "SHORT_ANSWER".equals(rawType) ? "SHORT_NUMERIC" : rawType;
                            String diff = q.path("difficulty").asText("MEDIUM").trim().toUpperCase(Locale.ROOT);
                            String qTag = q.path("tag").asText("general").trim();
                            if (qTag.isBlank()) {
                                qTag = "general";
                            }
                            String content = q.path("content").asText(q.path("prompt").asText("Untitled item")).trim();
                            items.add(new BankQuestionItem(qId, uiType, diff, qTag, content));
                        }
                        bankListView.setItems(FXCollections.observableArrayList(items));
                        statusLabel.setText("Loaded " + items.size() + " matching bank question(s).");
                    },
                    err -> {
                        loadBankBtn.setDisable(false);
                        statusLabel.setText("Unable to load bank questions: " + Async.describe(err));
                    }
            );
        };

        loadBankBtn.setOnAction(e -> reloadBankQuestions.run());

        Button createBtn = new Button("Create & Publish Assessment");
        createBtn.setOnAction(e -> {
            long seed;
            try {
                seed = Long.parseLong(seedField.getText().trim());
            } catch (NumberFormatException ex) {
                statusLabel.setText("Selection seed must be a valid integer.");
                return;
            }
            Map<String, Integer> quotas = new LinkedHashMap<>();
            quotas.put("EASY", easySpinner.getValue());
            quotas.put("MEDIUM", mediumSpinner.getValue());
            quotas.put("HARD", hardSpinner.getValue());

            Instant start = Instant.now().minus(5, ChronoUnit.MINUTES);
            Instant end = Instant.now().plus(7, ChronoUnit.DAYS);
            String title = titleField.getText().trim().isEmpty() ? "Examination" : titleField.getText().trim();
            String tag = tagFilterField.getText().trim();
            String selectedType = questionTypeFilter.getValue();
            int duration = durationSpinner.getValue();

            List<BankQuestionItem> pickedItems = new ArrayList<>(bankListView.getSelectionModel().getSelectedItems());

            createBtn.setDisable(true);
            Async.run(() -> {
                        JsonNode allFetched = api.fetchQuestions();
                        List<JsonNode> allList = toQuestionList(allFetched);
                        if (!pickedItems.isEmpty()) {
                            Set<Long> selectedIds = new LinkedHashSet<>();
                            for (BankQuestionItem item : pickedItems) {
                                selectedIds.add(item.id());
                            }
                            List<JsonNode> explicitCandidates = new ArrayList<>();
                            for (JsonNode q : allList) {
                                if (q.hasNonNull("id") && selectedIds.contains(q.get("id").asLong())) {
                                    explicitCandidates.add(q);
                                }
                            }
                            if (explicitCandidates.isEmpty()) {
                                throw new IllegalStateException("Selected bank questions are no longer available.");
                            }
                            Map<String, Integer> exactQuotas = new LinkedHashMap<>();
                            exactQuotas.put("EASY", explicitCandidates.size());
                            exactQuotas.put("MEDIUM", explicitCandidates.size());
                            exactQuotas.put("HARD", explicitCandidates.size());
                            return api.createRandomExam(title, start, end, duration, "", exactQuotas, seed, explicitCandidates);
                        }

                        List<JsonNode> candidates = filterQuestions(allList, tag, selectedType);
                        if (candidates.isEmpty()) {
                            throw new IllegalStateException("No question matches these filters.");
                        }
                        return api.createRandomExam(title, start, end, duration, tag, quotas, seed, candidates);
                    },
                    examId -> {
                        createBtn.setDisable(false);
                        statusLabel.setText("Published \"" + title + "\" (" + duration + " min).");
                        refreshExamsList();
                    },
                    err -> {
                        createBtn.setDisable(false);
                        statusLabel.setText("Unable to publish examination: " + Async.describe(err));
                    });
        });

        Button refreshExamsBtn = new Button("Refresh Exams");
        refreshExamsBtn.getStyleClass().add("secondary");
        refreshExamsBtn.setOnAction(e -> refreshExamsList());

        examsListView.setPrefHeight(165);
        examsListView.setFixedCellSize(30);

        GridPane grid = formGrid();
        grid.add(new Label("Title"), 0, 0);
        grid.add(titleField, 1, 0);
        grid.add(new Label("Duration (min)"), 2, 0);
        grid.add(durationSpinner, 3, 0);

        grid.add(new Label("Topic Tag"), 0, 1);
        grid.add(tagFilterField, 1, 1);
        grid.add(new Label("Item Type"), 2, 1);
        grid.add(questionTypeFilter, 3, 1);

        grid.add(new Label("Easy Quota"), 0, 2);
        grid.add(easySpinner, 1, 2);
        grid.add(new Label("Medium Quota"), 2, 2);
        grid.add(mediumSpinner, 3, 2);

        grid.add(new Label("Hard Quota"), 0, 3);
        grid.add(hardSpinner, 1, 3);
        grid.add(new Label("Selection Seed"), 2, 3);
        grid.add(seedField, 3, 3);

        Label bankHeader = new Label("Question Bank");
        bankHeader.getStyleClass().add("section-title");

        HBox bankToolbar = new HBox(10, loadBankBtn, clearSelectionBtn);
        bankToolbar.setAlignment(Pos.CENTER_LEFT);

        HBox builderActions = new HBox(10, createBtn, refreshExamsBtn);
        builderActions.setAlignment(Pos.CENTER_LEFT);

        Label listHeader = new Label("Created Examinations");
        listHeader.getStyleClass().add("section-title");

        VBox box = new VBox(
                14,
                grid,
                bankHeader,
                bankHint,
                bankToolbar,
                bankListView,
                builderActions,
                listHeader,
                examsListView
        );
        box.setPadding(new Insets(24));
        box.setMaxWidth(920);
        box.getStyleClass().add("card");

        VBox wrapper = new VBox(box);
        wrapper.setPadding(new Insets(20));
        return wrapper;
    }

    private static Spinner<Integer> spinner(int min, int max, int initial) {
        Spinner<Integer> spinner = new Spinner<>(min, max, initial);
        spinner.setEditable(true);
        spinner.setMaxWidth(Double.MAX_VALUE);
        return spinner;
    }

    private static List<JsonNode> filterQuestions(List<JsonNode> allQuestions, String tagFilter, String typeFilter) {
        List<JsonNode> matches = new ArrayList<>();
        if (allQuestions == null || allQuestions.isEmpty()) {
            return matches;
        }
        String normalizedTag = tagFilter == null ? "" : tagFilter.trim().toLowerCase(Locale.ROOT);
        String normalizedType = typeFilter == null ? "ALL" : typeFilter.trim().toUpperCase(Locale.ROOT);
        if ("SHORT_NUMERIC".equals(normalizedType)) {
            normalizedType = "SHORT_ANSWER";
        }

        for (JsonNode q : allQuestions) {
            if (q == null) {
                continue;
            }
            String qType = q.path("type").asText("").trim().toUpperCase(Locale.ROOT);
            String qTag = q.path("tag").asText("").trim().toLowerCase(Locale.ROOT);

            boolean typeOk = "ALL".equals(normalizedType) || normalizedType.equals(qType);
            boolean tagOk = normalizedTag.isEmpty() || "general".equals(normalizedTag) || normalizedTag.equals(qTag);

            if (typeOk && tagOk) {
                matches.add(q);
            }
        }
        return matches;
    }

    private VBox buildResultsTab() {
        TextField examIdField = new TextField("1");
        examIdField.setPrefWidth(90);

        Button loadBtn = new Button("Load Results & Analytics");
        Button exportCsvBtn = new Button("Export CSV");
        exportCsvBtn.getStyleClass().add("secondary");

        HBox controls = new HBox(10, new Label("Examination ID"), examIdField, loadBtn, exportCsvBtn);
        controls.setAlignment(Pos.CENTER_LEFT);

        Label submissionsValue = new Label("0");
        submissionsValue.getStyleClass().add("kpi-value");
        Label submissionsLabel = new Label("Graded Submissions");
        submissionsLabel.getStyleClass().add("kpi-label");
        VBox kpiSubmissions = new VBox(2, submissionsValue, submissionsLabel);
        kpiSubmissions.getStyleClass().add("kpi-card");
        HBox.setHgrow(kpiSubmissions, Priority.ALWAYS);

        Label avgScoreValue = new Label("0.0%");
        avgScoreValue.getStyleClass().add("kpi-value");
        Label avgScoreLabel = new Label("Cohort Average");
        avgScoreLabel.getStyleClass().add("kpi-label");
        VBox kpiAverage = new VBox(2, avgScoreValue, avgScoreLabel);
        kpiAverage.getStyleClass().add("kpi-card");
        HBox.setHgrow(kpiAverage, Priority.ALWAYS);

        HBox kpiRow = new HBox(12, kpiSubmissions, kpiAverage);
        kpiRow.getStyleClass().add("kpi-row");

        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Score Range");
        xAxis.setTickLabelRotation(0);

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Candidates");
        yAxis.setAutoRanging(false);
        yAxis.setLowerBound(0);
        yAxis.setUpperBound(5);
        yAxis.setTickUnit(1);
        yAxis.setMinorTickVisible(false);
        yAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number object) {
                if (object == null) return "";
                double v = object.doubleValue();
                return v % 1.0 == 0.0 ? String.valueOf((int) v) : "";
            }

            @Override
            public Number fromString(String string) {
                return Integer.parseInt(string.trim());
            }
        });

        BarChart<String, Number> chart = new BarChart<>(xAxis, yAxis);
        chart.setTitle("Cohort Score Distribution");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setPrefHeight(270);

        VBox chartCard = new VBox(chart);
        chartCard.getStyleClass().add("chart-card");

        TextArea statsArea = new TextArea();
        statsArea.setEditable(false);
        statsArea.setWrapText(true);
        statsArea.setPrefRowCount(6);
        statsArea.setPromptText("Per-item averages will appear here after loading results.");
        statsArea.getStyleClass().add("breakdown-area");

        Label breakdownTitle = new Label("Per-Item Performance");
        breakdownTitle.getStyleClass().add("section-title");

        VBox breakdownCard = new VBox(8, breakdownTitle, statsArea);
        breakdownCard.getStyleClass().add("breakdown-card");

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
                        renderDistribution(chart, statsArea, submissionsValue, avgScoreValue, results);
                        statusLabel.setText("Loaded " + results.size() + " graded record(s) for selected examination.");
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

        VBox box = new VBox(16, controls, kpiRow, chartCard, breakdownCard);
        box.setPadding(new Insets(24));
        box.setMaxWidth(920);
        box.getStyleClass().add("card");

        VBox wrapper = new VBox(box);
        wrapper.setPadding(new Insets(20));
        return wrapper;
    }

    private void renderDistribution(
            BarChart<String, Number> chart,
            TextArea statsArea,
            Label submissionsValue,
            Label avgScoreValue,
            List<ResultInfo> results
    ) {
        Map<String, Integer> buckets = new LinkedHashMap<>();
        buckets.put("0-20%", 0);
        buckets.put("21-40%", 0);
        buckets.put("41-60%", 0);
        buckets.put("61-80%", 0);
        buckets.put("81-100%", 0);

        Map<Long, Double> earnedByQ = new TreeMap<>();
        Map<Long, Double> maxByQ = new TreeMap<>();
        Map<Long, Integer> countByQ = new TreeMap<>();

        double pctSum = 0.0;
        int pctCount = 0;

        for (ResultInfo r : results) {
            double pct = r.maxScore() > 0 ? (100.0 * r.totalScore() / r.maxScore()) : 0.0;
            pctSum += pct;
            pctCount++;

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

        int maxCount = buckets.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        if (chart.getYAxis() instanceof NumberAxis numAxis) {
            numAxis.setUpperBound(Math.max(5, maxCount + 1));
        }

        submissionsValue.setText(String.valueOf(results.size()));
        double avgPct = pctCount > 0 ? (pctSum / pctCount) : 0.0;
        avgScoreValue.setText(String.format(Locale.ROOT, "%.1f%%", avgPct));

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        buckets.forEach((label, count) -> series.getData().add(new XYChart.Data<>(label, count)));
        chart.getData().setAll(series);

        Platform.runLater(() -> {
            for (XYChart.Data<String, Number> d : series.getData()) {
                if (d.getNode() != null) {
                    d.getNode().setStyle("-fx-bar-fill: #1b365d; -fx-background-radius: 6 6 0 0;");
                }
            }
        });

        if (results.isEmpty()) {
            statsArea.setText("No graded submissions recorded for this examination yet.");
            return;
        }

        StringBuilder sb = new StringBuilder();
        int itemIndex = 1;
        for (Long qId : earnedByQ.keySet()) {
            int n = Math.max(1, countByQ.getOrDefault(qId, 1));
            double avgEarned = earnedByQ.get(qId) / n;
            double avgMax = maxByQ.getOrDefault(qId, 0.0) / n;
            sb.append(String.format(Locale.ROOT, "Item %d — Average: %.2f / %.2f pts%n", itemIndex++, avgEarned, avgMax));
        }
        statsArea.setText(sb.toString().trim());
    }
}