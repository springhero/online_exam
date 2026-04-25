package com.onlineexam.platform.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record EvaluationRequest(
        @Valid @NotEmpty List<EvaluationItemRequest> answers
) {
}
