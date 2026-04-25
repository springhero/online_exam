package com.onlineexam.platform.dto;

public record AnswerSaveRequest(
        Long questionId,
        String selectedOptions,
        String answerText
) {
}
