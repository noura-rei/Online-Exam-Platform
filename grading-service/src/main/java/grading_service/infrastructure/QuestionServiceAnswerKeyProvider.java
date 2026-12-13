package grading_service.infrastructure;

import grading_service.application.AnswerKeyProvider;
import grading_service.domain.GradableQuestion;
import grading_service.domain.QuestionType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
@Primary
public class QuestionServiceAnswerKeyProvider implements AnswerKeyProvider {

    private final RestClient examClient;
    private final RestClient questionClient;

    public QuestionServiceAnswerKeyProvider(
            @Qualifier("examServiceRestClient") RestClient examClient,
            @Qualifier("questionServiceRestClient") RestClient questionClient) {
        this.examClient = examClient;
        this.questionClient = questionClient;
    }

    @Override
    public List<GradableQuestion> questionsForExam(long examId) {
        ExamDto exam = examClient.get()
                .uri("/exams/{examId}", examId)
                .retrieve()
                .body(ExamDto.class);

        if (exam == null || exam.questionIds() == null || exam.questionIds().isEmpty()) {
            return List.of();
        }

        return exam.questionIds().stream()
                .map(qId -> questionClient.get()
                        .uri("/api/questions/{id}/answer-key", qId)
                        .retrieve()
                        .body(AnswerKeyDto.class))
                .filter(dto -> dto != null)
                .map(dto -> new GradableQuestion(
                        dto.questionId(),
                        mapQuestionType(dto.type()),
                        dto.correctAnswer(),
                        dto.points(),
                        dto.tolerance()
                ))
                .toList();
    }

    private QuestionType mapQuestionType(String type) {
        return switch (type) {
            case "MCQ" -> QuestionType.MULTIPLE_CHOICE;
            case "TRUE_FALSE" -> QuestionType.TRUE_FALSE;
            case "SHORT_ANSWER" -> QuestionType.NUMERIC;
            default -> throw new IllegalArgumentException("Unsupported question type for grading: " + type);
        };
    }

    public record ExamDto(Long id, List<Long> questionIds) {}

    public record AnswerKeyDto(long questionId, String type, double points, String correctAnswer, double tolerance) {}
}