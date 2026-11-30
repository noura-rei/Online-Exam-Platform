package grading_service.infrastructure;
import grading_service.application.AnswerKeyProvider;
import grading_service.application.GradingService;
import grading_service.domain.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
public class ExamSubmittedListenerTest {
    private static final double DELTA = 1e-9;

    private final AnswerKeyProvider keys = examId -> List.of(
            new GradableQuestion(1L, QuestionType.MULTIPLE_CHOICE, "B", 2.0, 0));
    private final InMemoryResultRepository results = new InMemoryResultRepository();
    private final ExamSubmittedListener listener =
            new ExamSubmittedListener(new GradingService(keys), results);
    @Test
    void gradesTheSubmissionAndStoresTheResult() {
        listener.onMessage(new SubmittedExam(10L, 1L, 7L, Map.of(1L, "B")));

        GradingResult stored = results.findBySessionId(10L).orElseThrow();
        assertEquals(2.0, stored.totalScore(), DELTA);
        assertEquals(7L, stored.studentId());
    }

    @Test
    void receivingTheSameMessageTwiceKeepsTheSameResult() {
        SubmittedExam exam = new SubmittedExam(10L, 1L, 7L, Map.of(1L, "B"));

        listener.onMessage(exam);
        listener.onMessage(exam);          // RabbitMQ peut livrer un message deux fois

        assertEquals(2.0, results.findBySessionId(10L).orElseThrow().totalScore(), DELTA);
    }
}
