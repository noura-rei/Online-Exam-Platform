package clientfx;

import clientfx.api.ExamApi;
import clientfx.api.SessionInfo;
import clientfx.model.ApiQuestionSource;
import clientfx.model.QuestionSource;
import clientfx.ui.AdminView;
import clientfx.ui.Async;
import clientfx.ui.ExamView;
import clientfx.ui.LoginView;
import clientfx.ui.ResultView;
import clientfx.ui.StudentHomeView;
import clientfx.ui.teacher.TeacherDashboardView;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class MainApp extends Application {
    private final ExamApi api = new ExamApi();
    private final QuestionSource questions = new ApiQuestionSource(api);
    private Scene scene;
    private ExamView activeExamView;

    @Override
    public void start(Stage stage) {
        scene = new Scene(new LoginView(api, this::showHome).root(), 1100, 720);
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
        stopActiveExam();
        scene.setRoot(root);
    }

    private void stopActiveExam() {
        if (activeExamView != null) {
            activeExamView.stop();
            activeExamView = null;
        }
    }

    private void showLogin() {
        stopActiveExam();
        api.logout();
        show(new LoginView(api, this::showHome).root());
    }

    /** Each role has its own space after signing in. */
    private void showHome() {
        String role = api.getUserRole();
        if ("ADMIN".equals(role)) {
            show(new AdminView(api, this::showLogin).root());
        } else if ("TEACHER".equals(role)) {
            show(new TeacherDashboardView(api, this::showLogin).root());
        } else {
            show(new StudentHomeView(api, this::onSessionStarted, this::showLogin).root());
        }
    }

    /** A session already submitted or graded goes straight to the result screen. */
    private void onSessionStarted(SessionInfo session) {
        if (!"IN_PROGRESS".equals(session.status())) {
            showResult(session);
            return;
        }
        Async.run(() -> questions.questionsFor(session.examId()),
                list -> {
                    if (list.isEmpty()) {
                        new Alert(Alert.AlertType.WARNING, "This exam has no available questions.").showAndWait();
                        return;
                    }
                    ExamView view = new ExamView(api, session, list, () -> showResult(session));
                    show(view.root());
                    activeExamView = view;
                },
                err -> new Alert(Alert.AlertType.ERROR,
                        "Unable to load the questions. " + Async.describe(err)).showAndWait());
    }

    private void showResult(SessionInfo session) {
        show(new ResultView(api, session, this::showHome).root());
    }

    public static void main(String[] args) {
        launch(args);
    }
}
