// FixedAnswerKeyProvider.java : TEMPORAIRE, remplacé plus tard par un appel à question-service
package grading_service.infrastructure;

import grading_service.application.AnswerKeyProvider;
import grading_service.domain.GradableQuestion;
import grading_service.domain.QuestionType;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FixedAnswerKeyProvider implements AnswerKeyProvider {

    @Override
    public List<GradableQuestion> questionsForExam(long examId) {
        return List.of(
                new GradableQuestion(1L, QuestionType.MULTIPLE_CHOICE, "B", 2.0, 0),
                new GradableQuestion(2L, QuestionType.TRUE_FALSE, "true", 1.0, 0));
    }
}