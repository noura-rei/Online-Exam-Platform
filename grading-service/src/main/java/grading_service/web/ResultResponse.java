// ResultResponse.java
package grading_service.web;

import grading_service.domain.GradingResult;
import grading_service.domain.QuestionResult;
import java.util.List;

public record ResultResponse(long sessionId, double totalScore, double maxScore,
                             List<QuestionResult> questions) {

    static ResultResponse from(GradingResult result) {
        return new ResultResponse(result.sessionId(), result.totalScore(),
                result.maxScore(), result.questionResults());
    }
}