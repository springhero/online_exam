package com.onlineexam.platform.dto;

import jakarta.validation.constraints.NotNull;

public record EvaluationItemRequest(
        @NotNull Long answerId,
        @NotNull Double awardedScore,
        String feedback
) {
}
