
package com.examplatform.question_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OptionRequest(

        @NotBlank(message = "Option content is required")
        @Size(max = 1000)
        String content,

        boolean correct

) {
}
