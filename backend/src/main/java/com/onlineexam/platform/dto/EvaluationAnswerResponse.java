package com.onlineexam.platform.dto;

public record EvaluationAnswerResponse(
        Long answerId,
        Long questionId,
        String questionPrompt,
        String answerText,
        Double maxScore,
        Double awardedScore,
        String feedback
) {
}
