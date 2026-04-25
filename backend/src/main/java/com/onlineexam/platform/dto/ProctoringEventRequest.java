package com.onlineexam.platform.dto;

import com.onlineexam.platform.model.ProctoringEventType;
import jakarta.validation.constraints.NotNull;

public record ProctoringEventRequest(
        @NotNull ProctoringEventType type,
        @NotNull Integer severity,
        String details
) {
}
