// GradingService.java
package grading_service.application;

import grading_service.domain.*;

import java.util.List;

public class GradingService {
    private final AnswerKeyProvider keys;

    public GradingService(AnswerKeyProvider keys) {
        this.keys = keys;
    }

    public GradingResult grade(SubmittedExam exam) {
        List<QuestionResult> results = keys.questionsForExam(exam.examId()).stream()
                .map(q -> gradeQuestion(q, exam.answers().get(q.questionId())))
                .toList();
        return new GradingResult(exam.sessionId(), exam.examId(), exam.studentId(), results);
    }

    private QuestionResult gradeQuestion(GradableQuestion question, String studentAnswer) {
        Grader grader = GraderFactory.forType(question.type(), question.tolerance());
        double fraction = grader.grade(question.correctAnswer(), studentAnswer);   // 0.0 à 1.0
        return new QuestionResult(question.questionId(), fraction * question.points(), question.points());
    }
}