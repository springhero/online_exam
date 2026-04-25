package com.onlineexam.platform.dto;

import com.onlineexam.platform.model.QuestionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record QuestionRequest(
        Long id,
        @NotBlank String prompt,
        @NotNull QuestionType type,
        List<String> options,
        String correctAnswer,
        @NotNull Double maxScore
) {
}
