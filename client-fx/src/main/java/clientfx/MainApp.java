package clientfx;

import clientfx.api.ExamApi;
import clientfx.api.SessionInfo;
import clientfx.model.FixedQuestionSource;
import clientfx.model.QuestionSource;
import clientfx.ui.ExamView;
import clientfx.ui.ResultView;
import clientfx.ui.StartView;
import clientfx.ui.teacher.TeacherDashboardView;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {
    private final ExamApi api = new ExamApi();
    private final QuestionSource questions = new clientfx.model.ApiQuestionSource(api);    private Scene scene;
    private ExamView activeExamView;

    @Override
    public void start(Stage stage) {
        scene = new Scene(new StartView(api, this::onSessionStarted, this::showTeacher).root(), 1100, 720);
        var css = getClass().getResource("/clientfx/style.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        stage.setTitle("Online Exam Platform");
        stage.setMinWidth(900);
        stage.setMinHeight(620);
        stage.setOnCloseRequest(event -> stopActiveExam());
        stage.setScene(scene);
        stage.show();
    }

    private void show(Parent root) {
        scene.setRoot(root);
    }

    private void stopActiveExam() {
        if (activeExamView != null) {
            activeExamView.stop();
            activeExamView = null;
        }
    }

    private void showStart() {
        stopActiveExam();
        show(new StartView(api, this::onSessionStarted, this::showTeacher).root());
    }

    private void showTeacher() {
        stopActiveExam();
        show(new TeacherDashboardView(api, this::showStart).root());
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
        stopActiveExam();
        activeExamView = new ExamView(api, session, questions.questionsFor(session.examId()),
                () -> showResult(session));
        show(activeExamView.root());
    }

    private void showResult(SessionInfo session) {
        stopActiveExam();
        show(new ResultView(api, session, this::showStart).root());
    }

    public static void main(String[] args) {
        launch(args);
    }
}