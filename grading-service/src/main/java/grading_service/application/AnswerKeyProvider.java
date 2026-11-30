package grading_service.application;

import grading_service.domain.GradableQuestion;
import java.util.List;

public interface AnswerKeyProvider {
    List<GradableQuestion> questionsForExam(long examId);
}
