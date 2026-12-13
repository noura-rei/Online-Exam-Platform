package com.examplatform.question_service.dto;

import com.examplatform.question_service.entity.QuestionType;

public record QuestionAnswerKeyResponse(
        long questionId,
        QuestionType type,
        double points,
        String correctAnswer,
        double tolerance
) {
}