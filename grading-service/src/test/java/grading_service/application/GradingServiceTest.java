package grading_service.application;
import grading_service.domain.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
public class GradingServiceTest {
    private static final double DELTA = 1e-9;

    // Une version en mémoire de AnswerKeyProvider : l'interface n'a qu'une méthode, donc une lambda suffit
    private final AnswerKeyProvider keys = examId -> List.of(
            new GradableQuestion(1L, QuestionType.TRUE_FALSE, "true", 2.0, 0),
            new GradableQuestion(2L, QuestionType.MULTIPLE_CHOICE, "B", 1.0, 0),
            new GradableQuestion(3L, QuestionType.NUMERIC, "3.14", 3.0, 0.01)
    );
    private final GradingService service = new GradingService(keys);

    private SubmittedExam submission(Map<Long, String> answers) {
        return new SubmittedExam(10L, 1L, 7L, answers);
    }
    @Test
    void perfectAnswersGetFullScore() {
        GradingResult result = service.grade(submission(Map.of(1L, "true", 2L, "B", 3L, "3.14")));

        assertEquals(6.0, result.totalScore(), DELTA);
        assertEquals(6.0, result.maxScore(), DELTA);
    }
    @Test
    void wrongAnswerLosesOnlyItsOwnPoints() {
        GradingResult result = service.grade(submission(Map.of(1L, "false", 2L, "B", 3L, "3.14")));

        assertEquals(4.0, result.totalScore(), DELTA);
    }

    @Test
    void unansweredQuestionScoresZeroButStillAppearsInTheResult() {
        GradingResult result = service.grade(submission(Map.of(1L, "true")));

        assertEquals(2.0, result.totalScore(), DELTA);
        assertEquals(3, result.questionResults().size());
    }
    @Test
    void resultKeepsPerQuestionDetails() {
        GradingResult result = service.grade(submission(Map.of(1L, "true", 2L, "C", 3L, "3.15")));

        QuestionResult q2 = result.questionResults().get(1);
        assertEquals(2L, q2.questionId());
        assertEquals(0.0, q2.earnedPoints(), DELTA);
        assertEquals(1.0, q2.maxPoints(), DELTA);

        QuestionResult q3 = result.questionResults().get(2);
        assertEquals(3.0, q3.earnedPoints(), DELTA);       // 3.15 est dans la tolérance de 0.01
    }
    @Test
    void resultCarriesTheIdentifiersOfTheSubmission() {
        GradingResult result = service.grade(submission(Map.of()));

        assertEquals(10L, result.sessionId());
        assertEquals(1L, result.examId());
        assertEquals(7L, result.studentId());
        assertEquals(0.0, result.totalScore(), DELTA);
    }

    @Test
    void partialCreditIsScaledByTheQuestionPoints() {
        AnswerKeyProvider multi = examId -> List.of(
                new GradableQuestion(1L, QuestionType.MULTI_SELECT, "A,C", 2.0, 0));
        GradingService multiService = new GradingService(multi);

        GradingResult result = multiService.grade(new SubmittedExam(10L, 1L, 7L, Map.of(1L, "A")));

        assertEquals(1.0, result.totalScore(), DELTA);     // 0.5 de la question × 2 points
    }
}
