package clientfx.ui.teacher;

import clientfx.api.ExamApi;
import clientfx.api.QuestionScore;
import clientfx.api.ResultInfo;
import clientfx.ui.Async;
import clientfx.ui.Header;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

public class TeacherDashboardView {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String ALL_TOPICS = "All topics";
    private static final List<String> LEVELS = List.of("EASY", "MEDIUM", "HARD");

    private final ExamApi api;
    private final BorderPane root = new BorderPane();
    private final Label status = new Label();

    private final ListView<BankItem> bank = new ListView<>();
    private final ComboBox<String> topicFilter = new ComboBox<>();
    private final Label available = new Label();
    private final ListView<String> examList = new ListView<>();
    private final ComboBox<ExamItem> resultExam = new ComboBox<>();
    private final Label questionCount = new Label("0");
    private final Label examCount = new Label("0");

    /** One question of the bank, with its own checkbox state. */
    private static final class BankItem {
        private final long id;
        private final String type;
        private final String level;
        private final String topic;
        private final String text;
        private final BooleanProperty selected = new SimpleBooleanProperty();

        private BankItem(JsonNode q) {
            id = q.path("id").asLong();
            type = q.path("type").asText();
            level = q.path("difficulty").asText();
            String tag = q.path("tag").asText("").trim();
            topic = tag.isEmpty() || "null".equals(tag) ? "general" : tag.toLowerCase(Locale.ROOT);
            text = q.path("content").asText();
        }

        @Override
        public String toString() {
            return text + "   (" + typeName(type) + ", " + level.toLowerCase(Locale.ROOT) + ", " + topic + ")";
        }
    }

    private record ExamItem(long id, String title, int minutes) {
        @Override
        public String toString() {
            return "Exam " + id + ": " + title + " (" + minutes + " min)";
        }
    }

    public TeacherDashboardView(ExamApi api, Runnable onSignOut) {
        this.api = api;
        TabPane tabs = new TabPane(
                new Tab("Questions", scroll(buildQuestionTab())),
                new Tab("Create exam", scroll(buildExamTab())),
                new Tab("Results", scroll(buildResultsTab())));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        status.setWrapText(true);
        HBox footer = new HBox(status);
        footer.setPadding(new Insets(10, 20, 10, 20));
        footer.getStyleClass().add("footer-bar");

        root.getStyleClass().add("page");
        root.setTop(Header.of("Teacher space", api.getUserName(), api.getUserRole(), onSignOut));
        HBox stats = new HBox(12, stat(questionCount, "Questions in the bank"), stat(examCount, "Exams"));
        stats.setPadding(new Insets(14, 20, 0, 20));

        // Wrap stats and tabs in a VBox
        VBox centerContent = new VBox(20, stats, tabs);
        centerContent.setAlignment(Pos.TOP_CENTER);
        centerContent.setPadding(new Insets(20));

        // Wrap that in a StackPane to force horizontal centering
        StackPane wrapper = new StackPane(centerContent);
        ScrollPane scroll = new ScrollPane(wrapper);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;");

        root.setCenter(scroll);
        root.setBottom(footer);
        loadBank();
        loadExams();
    }

    public Parent root() {
        return root;
    }

    private static ScrollPane scroll(Node content) {
        StackPane wrapper = new StackPane(content);
        wrapper.setPadding(new Insets(30));
        wrapper.setAlignment(Pos.TOP_CENTER);
        ScrollPane pane = new ScrollPane(wrapper);
        pane.setFitToWidth(true);
        pane.setStyle("-fx-background-color: transparent;");
        return pane;
    }

    private static VBox card(Node... children) {
        VBox box = new VBox(14, children);
        box.getStyleClass().add("card");
        box.setMaxWidth(920);
        return box;
    }

    private static VBox stat(Label value, String caption) {
        value.getStyleClass().add("kpi-value");
        Label label = new Label(caption);
        label.getStyleClass().add("kpi-label");
        VBox box = new VBox(2, value, label);
        box.getStyleClass().add("kpi-card");
        box.setPrefWidth(220);
        return box;
    }

    private static Label section(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        return label;
    }

    private static String typeName(String type) {
        return switch (type) {
            case "MCQ" -> "multiple choice";
            case "TRUE_FALSE" -> "true or false";
            default -> "numeric answer";
        };
    }

    // ---------- Questions ----------

    private VBox buildQuestionTab() {
        ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList(
                "Multiple choice", "True or false", "Numeric answer"));
        type.setValue("Multiple choice");
        ComboBox<String> level = new ComboBox<>(FXCollections.observableArrayList(LEVELS));
        level.setValue("MEDIUM");
        TextField topic = new TextField("general");
        TextField prompt = new TextField();
        prompt.setPromptText("Type the question");
        prompt.setPrefWidth(520);

        ToggleGroup correct = new ToggleGroup();
        List<TextField> choices = new ArrayList<>();
        List<RadioButton> marks = new ArrayList<>();
        VBox choiceBox = new VBox(8, new Label("Choices (select the correct one; leave unused lines empty)"));
        for (int i = 0; i < 4; i++) {
            RadioButton mark = new RadioButton();
            mark.setToggleGroup(correct);
            TextField field = new TextField();
            field.setPromptText("Choice " + (i + 1));
            field.setPrefWidth(420);
            marks.add(mark);
            choices.add(field);
            choiceBox.getChildren().add(new HBox(10, mark, field));
        }
        marks.get(0).setSelected(true);

        ComboBox<String> truth = new ComboBox<>(FXCollections.observableArrayList("True", "False"));
        truth.setValue("True");
        VBox truthBox = new VBox(8, new Label("Correct answer"), truth);

        TextField number = new TextField();
        number.setPromptText("For example 3.14");
        TextField tolerance = new TextField("0");
        VBox numberBox = new VBox(8, new Label("Correct number"), number,
                new Label("Accepted error (0 means exact)"), tolerance);

        Runnable showFields = () -> {
            String t = type.getValue();
            setShown(choiceBox, t.equals("Multiple choice"));
            setShown(truthBox, t.equals("True or false"));
            setShown(numberBox, t.equals("Numeric answer"));
        };
        type.setOnAction(e -> showFields.run());
        showFields.run();

        Button save = new Button("Save question");
        save.setOnAction(e -> {
            String text = prompt.getText().trim();
            if (text.isEmpty()) {
                status.setText("Type the question first.");
                return;
            }
            ObjectNode body = MAPPER.createObjectNode();
            body.put("content", text);
            body.put("difficulty", level.getValue());
            body.put("points", 1);
            body.put("tag", topic.getText().trim().isEmpty() ? "general" : topic.getText().trim());
            ArrayNode options = body.putArray("options");
            switch (type.getValue()) {
                case "Multiple choice" -> {
                    body.put("type", "MCQ");
                    int marked = 0;
                    for (int i = 0; i < choices.size(); i++) {
                        String value = choices.get(i).getText().trim();
                        if (value.isEmpty()) continue;
                        options.addObject().put("content", value).put("correct", marks.get(i).isSelected());
                        if (marks.get(i).isSelected()) marked++;
                    }
                    if (options.size() < 2 || marked != 1) {
                        status.setText("Write at least two choices and select the correct one.");
                        return;
                    }
                }
                case "True or false" -> {
                    body.put("type", "TRUE_FALSE");
                    options.addObject().put("content", "true").put("correct", truth.getValue().equals("True"));
                    options.addObject().put("content", "false").put("correct", truth.getValue().equals("False"));
                }
                default -> {
                    body.put("type", "SHORT_ANSWER");
                    try {
                        String answer = number.getText().trim().replace(',', '.');
                        Double.parseDouble(answer);
                        body.put("expectedAnswer", answer);
                        body.put("tolerance", Double.parseDouble(tolerance.getText().trim().replace(',', '.')));
                    } catch (NumberFormatException ex) {
                        status.setText("The answer and the accepted error must be numbers.");
                        return;
                    }
                }
            }
            save.setDisable(true);
            Async.run(() -> api.createQuestion(body),
                    id -> {
                        save.setDisable(false);
                        prompt.clear();
                        number.clear();
                        choices.forEach(TextField::clear);
                        status.setText("Question saved.");
                        loadBank();
                    },
                    err -> {
                        save.setDisable(false);
                        status.setText("Unable to save the question. " + Async.describe(err));
                    });
        });

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);
        grid.addRow(0, new Label("Type"), type);
        grid.addRow(1, new Label("Difficulty"), level);
        grid.addRow(2, new Label("Topic"), topic);
        grid.addRow(3, new Label("Question"), prompt);
        return card(grid, choiceBox, truthBox, numberBox, save);
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    // ---------- Exams ----------

    private VBox buildExamTab() {
        TextField title = new TextField("Midterm exam");
        Spinner<Integer> minutes = new Spinner<>(5, 240, 30, 5);

        // --- NEW: Scheduling ---
        DatePicker startDate = new DatePicker(LocalDate.now());
        DatePicker endDate = new DatePicker(LocalDate.now().plusDays(7));

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);
        grid.addRow(0, new Label("Title"), title);
        grid.addRow(1, new Label("Duration (minutes)"), minutes);
        grid.addRow(2, new Label("Start Date"), startDate);
        grid.addRow(3, new Label("End Date"), endDate);

        bank.setCellFactory(view -> new CheckBoxListCell<BankItem>(item -> item.selected) {
            @Override
            public void updateItem(BankItem item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("level-easy", "level-medium", "level-hard");
                if (!empty && item != null) {
                    getStyleClass().add("level-" + item.level.toLowerCase(Locale.ROOT));
                }
            }
        });
        bank.setPrefHeight(260);
        bank.setPlaceholder(new Label("The question bank is empty."));
        Button all = new Button("Select all");
        all.getStyleClass().add("secondary");
        all.setOnAction(e -> bank.getItems().forEach(i -> i.selected.set(true)));
        Button none = new Button("Clear selection");
        none.getStyleClass().add("secondary");
        none.setOnAction(e -> bank.getItems().forEach(i -> i.selected.set(false)));
        Button reload = new Button("Reload questions");
        reload.getStyleClass().add("secondary");
        reload.setOnAction(e -> loadBank());
        Button createChosen = new Button("Create exam with ticked questions");
        createChosen.setOnAction(e -> {
            List<Long> ids = bank.getItems().stream().filter(i -> i.selected.get()).map(i -> i.id).toList();
            if (ids.isEmpty()) {
                status.setText("Tick at least one question.");
                return;
            }
            publish(title.getText(), minutes.getValue(), ids, createChosen, startDate.getValue(), endDate.getValue());
        });

        topicFilter.setItems(FXCollections.observableArrayList(ALL_TOPICS));
        topicFilter.setValue(ALL_TOPICS);
        topicFilter.setOnAction(e -> updateAvailable());
        Map<String, Spinner<Integer>> counts = new LinkedHashMap<>();
        HBox countRow = new HBox(10);
        for (String level : LEVELS) {
            Spinner<Integer> spinner = new Spinner<>(0, 50, 0);
            spinner.setPrefWidth(80);
            counts.put(level, spinner);
            countRow.getChildren().addAll(new Label(level.charAt(0) + level.substring(1).toLowerCase(Locale.ROOT)), spinner);
        }
        Button createRandom = new Button("Create random exam");
        createRandom.setOnAction(e -> {
            List<Long> ids = new ArrayList<>();
            for (String level : LEVELS) {
                List<Long> pool = new ArrayList<>(pool(level));
                int wanted = counts.get(level).getValue();
                if (wanted > pool.size()) {
                    status.setText("Only " + pool.size() + " " + level.toLowerCase(Locale.ROOT)
                            + " question(s) available, you asked for " + wanted + ".");
                    return;
                }
                Collections.shuffle(pool);
                ids.addAll(pool.subList(0, wanted));
            }
            if (ids.isEmpty()) {
                status.setText("Choose how many questions you want for at least one difficulty.");
                return;
            }
            publish(title.getText(), minutes.getValue(), ids, createRandom, startDate.getValue(), endDate.getValue());
        });

        examList.setPrefHeight(160);

        return card(grid,
                section("Option 1: tick the questions you want"),
                new HBox(10, all, none, reload), bank, createChosen,
                section("Option 2: pick questions at random"),
                new HBox(10, new Label("Topic"), topicFilter), countRow, available, createRandom,
                section("Existing exams"), examList);
    }

    private List<Long> pool(String level) {
        String topic = topicFilter.getValue();
        return bank.getItems().stream()
                .filter(i -> i.level.equals(level))
                .filter(i -> topic == null || topic.equals(ALL_TOPICS) || i.topic.equals(topic))
                .map(i -> i.id)
                .toList();
    }

    private void updateAvailable() {
        available.setText("Available: " + pool("EASY").size() + " easy, "
                + pool("MEDIUM").size() + " medium, " + pool("HARD").size() + " hard.");
    }

    private void publish(String title, int minutes, List<Long> ids, Button button, LocalDate start, LocalDate end) {
        button.setDisable(true);
        // Convert LocalDate to Instant
        java.time.Instant startInstant = start.atStartOfDay(ZoneId.systemDefault()).toInstant();
        java.time.Instant endInstant = end.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant();

        Async.run(() -> api.createAndPublishExamWithSchedule(title, minutes, ids, startInstant, endInstant),
                examId -> {
                    button.setDisable(false);
                    bank.getItems().forEach(i -> i.selected.set(false));
                    status.setText("Exam " + examId + " published with " + ids.size() + " question(s).");
                    loadExams();
                },
                err -> {
                    button.setDisable(false);
                    status.setText("Unable to publish the exam. " + Async.describe(err));
                });
    }

    private void loadBank() {
        Async.run(api::fetchQuestions,
                questions -> {
                    List<BankItem> items = new ArrayList<>();
                    TreeSet<String> topics = new TreeSet<>();
                    for (JsonNode q : questions) {
                        BankItem item = new BankItem(q);
                        items.add(item);
                        topics.add(item.topic);
                    }
                    bank.getItems().setAll(items);
                    questionCount.setText(String.valueOf(items.size()));
                    String chosen = topicFilter.getValue();
                    List<String> names = new ArrayList<>(topics);
                    names.add(0, ALL_TOPICS);
                    topicFilter.getItems().setAll(names);
                    topicFilter.setValue(names.contains(chosen) ? chosen : ALL_TOPICS);
                    updateAvailable();
                },
                err -> status.setText("Unable to load the questions. " + Async.describe(err)));
    }

    private void loadExams() {
        Async.run(api::listExams,
                exams -> {
                    List<ExamItem> items = new ArrayList<>();
                    for (JsonNode n : exams) {
                        items.add(new ExamItem(n.path("id").asLong(), n.path("title").asText("Exam"),
                                n.path("durationMinutes").asInt()));
                    }
                    items.sort((a, b) -> Long.compare(b.id(), a.id()));
                    examList.getItems().setAll(items.stream().map(ExamItem::toString).toList());
                    resultExam.getItems().setAll(items);
                    examCount.setText(String.valueOf(items.size()));
                },
                err -> status.setText("Unable to load the exams. " + Async.describe(err)));
    }

    // ---------- Results ----------

    private VBox buildResultsTab() {
        resultExam.setPromptText("Choose an exam");
        Button show = new Button("Show results");
        Button export = new Button("Export CSV");
        export.getStyleClass().add("secondary");
        show.disableProperty().bind(resultExam.valueProperty().isNull());
        export.disableProperty().bind(resultExam.valueProperty().isNull());

        CategoryAxis x = new CategoryAxis();
        x.setLabel("Score");
        NumberAxis y = new NumberAxis();
        y.setLabel("Students");
        y.setMinorTickVisible(false);
        y.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number n) {
                return n.doubleValue() % 1 == 0 ? String.valueOf(n.intValue()) : "";
            }

            @Override
            public Number fromString(String s) {
                return Integer.parseInt(s);
            }
        });
        BarChart<String, Number> chart = new BarChart<>(x, y);
        chart.setTitle("Score distribution");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        TextArea details = new TextArea();
        details.setEditable(false);
        details.setPrefRowCount(8);

        show.setOnAction(e -> {
            long examId = resultExam.getValue().id();
            Async.run(() -> api.fetchExamResults(examId),
                    results -> render(chart, details, results),
                    err -> status.setText("Unable to load the results. " + Async.describe(err)));
        });
        export.setOnAction(e -> {
            long examId = resultExam.getValue().id();
            FileChooser chooser = new FileChooser();
            chooser.setInitialFileName("exam-" + examId + "-results.csv");
            var target = chooser.showSaveDialog(root.getScene().getWindow());
            if (target == null) return;
            Async.run(() -> {
                        try {
                            Files.writeString(target.toPath(), api.downloadExamResultsCsv(examId), StandardCharsets.UTF_8);
                            return target.getAbsolutePath();
                        } catch (IOException ex) {
                            throw new UncheckedIOException(ex);
                        }
                    },
                    path -> status.setText("Results exported to " + path),
                    err -> status.setText("Export failed. " + Async.describe(err)));
        });
        return card(new HBox(10, resultExam, show, export), chart, section("Average per question"), details);
    }

    private void render(BarChart<String, Number> chart, TextArea details, List<ResultInfo> results) {
        String[] ranges = {"0-20%", "21-40%", "41-60%", "61-80%", "81-100%"};
        int[] counts = new int[ranges.length];
        double total = 0;
        Map<Long, double[]> perQuestion = new TreeMap<>();
        for (ResultInfo r : results) {
            double percent = r.maxScore() > 0 ? 100 * r.totalScore() / r.maxScore() : 0;
            total += percent;
            counts[(int) Math.max(0, Math.min(4, Math.ceil(percent / 20) - 1))]++;
            for (QuestionScore q : r.questions()) {
                double[] sum = perQuestion.computeIfAbsent(q.questionId(), k -> new double[3]);
                sum[0] += q.earnedPoints();
                sum[1] += q.maxPoints();
                sum[2]++;
            }
        }
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (int i = 0; i < ranges.length; i++) {
            series.getData().add(new XYChart.Data<>(ranges[i], counts[i]));
        }
        chart.getData().setAll(List.of(series));

        if (results.isEmpty()) {
            details.setText("No student has submitted this exam yet.");
        } else {
            StringBuilder text = new StringBuilder(String.format(Locale.ROOT,
                    "Submissions: %d, average score: %.1f%%%n%n", results.size(), total / results.size()));
            perQuestion.forEach((id, sum) -> {
                String name = bank.getItems().stream().filter(i -> i.id == id).map(i -> i.text)
                        .findFirst().orElse("Deleted question");
                text.append(String.format(Locale.ROOT, "%s: %.2f / %.2f points%n", name, sum[0] / sum[2], sum[1] / sum[2]));
            });
            details.setText(text.toString());
        }
        status.setText("Results loaded.");
    }
}