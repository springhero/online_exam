package com.onlineexam.platform.dto;

import java.util.List;

public record PendingEvaluationResponse(
        Long attemptId,
        String examTitle,
        String candidateCode,
        Double autoScore,
        List<EvaluationAnswerResponse> answers
) {
}
