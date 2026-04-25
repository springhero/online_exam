package com.onlineexam.platform.dto;

import com.onlineexam.platform.model.QuestionType;

import java.util.List;

public record QuestionResponse(
        Long id,
        Integer displayOrder,
        String prompt,
        QuestionType type,
        List<String> options,
        Double maxScore,
        String selectedOptions,
        String answerText,
        Double awardedScore,
        String feedback
) {
}
