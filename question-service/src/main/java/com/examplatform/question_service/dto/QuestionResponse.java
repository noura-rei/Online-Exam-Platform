
package com.examplatform.question_service.dto;

import com.examplatform.question_service.entity.Difficulty;
import com.examplatform.question_service.entity.QuestionType;

import java.time.LocalDateTime;
import java.util.List;

public record QuestionResponse(
        Long id,
        String content,
        QuestionType type,
        Difficulty difficulty,
        Integer points,
        List<OptionResponse> options,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        String tag
) {
}
