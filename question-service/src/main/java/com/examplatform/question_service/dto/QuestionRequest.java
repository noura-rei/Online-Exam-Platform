
package com.examplatform.question_service.dto;

import com.examplatform.question_service.entity.Difficulty;
import com.examplatform.question_service.entity.QuestionType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record QuestionRequest(

        @NotBlank(message = "Question content is required")
        @Size(max = 3000)
        String content,

        @NotNull(message = "Question type is required")
        QuestionType type,

        @NotNull(message = "Difficulty is required")
        Difficulty difficulty,

        @NotNull(message = "Points are required")
        @Min(value = 1, message = "Points must be at least 1")
        @Max(value = 100, message = "Points cannot exceed 100")
        Integer points,

        @Size(max = 2000)
        String expectedAnswer,

        @NotNull(message = "Options list is required")
        List<@Valid OptionRequest> options,

        @Size(max = 100)
        String tag,

        Double tolerance

) {
}
