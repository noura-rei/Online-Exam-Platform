package clientfx;

import clientfx.api.ExamApi;
import clientfx.api.SessionInfo;
import clientfx.model.FixedQuestionSource;
import clientfx.model.QuestionSource;
import clientfx.ui.ExamView;
import clientfx.ui.ResultView;
import clientfx.ui.StartView;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {
    private final ExamApi api = new ExamApi();
    private final QuestionSource questions = new FixedQuestionSource();
    private Stage stage;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        primaryStage.setTitle("Online Exam Platform");
        showStart();
        primaryStage.show();
    }

    private void showStart() {
        show(new StartView(api, this::onSessionStarted).root(), 600, 460);
    }

    /** A session already submitted or graded goes straight to the result screen. */
    private void onSessionStarted(SessionInfo session) {
        if ("IN_PROGRESS".equals(session.status())) {
            showExam(session);
        } else {
            showResult(session);
        }
    }

    private void showExam(SessionInfo session) {
        show(new ExamView(api, session, questions.questionsFor(session.examId()),
                () -> showResult(session)).root(), 780, 600);
    }

    private void showResult(SessionInfo session) {
        show(new ResultView(api, session, this::showStart).root(), 600, 460);
    }

    private void show(Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        var css = getClass().getResource("/clientfx/style.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        stage.setScene(scene);
    }
    public static void main(String[] args) {
        launch(args);
    }
}
