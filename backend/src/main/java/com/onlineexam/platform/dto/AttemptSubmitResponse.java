package com.onlineexam.platform.dto;

import com.onlineexam.platform.model.AttemptStatus;

public record AttemptSubmitResponse(
        Long attemptId,
        AttemptStatus status,
        Double autoScore,
        Double manualScore,
        Double totalScore,
        Integer suspicionLevel
) {
}
