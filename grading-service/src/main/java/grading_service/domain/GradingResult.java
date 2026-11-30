package grading_service.domain;

import java.util.List;

public record GradingResult(long sessionId, long examId, long studentId,
                            List<QuestionResult> questionResults) {

    public double totalScore() {
        return questionResults.stream().mapToDouble(QuestionResult::earnedPoints).sum();
    }

    public double maxScore() {
        return questionResults.stream().mapToDouble(QuestionResult::maxPoints).sum();
    }
}
