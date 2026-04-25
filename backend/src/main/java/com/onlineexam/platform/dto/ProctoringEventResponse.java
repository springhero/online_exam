package com.onlineexam.platform.dto;

import com.onlineexam.platform.model.ProctoringEventType;

import java.time.LocalDateTime;

public record ProctoringEventResponse(
        Long id,
        ProctoringEventType type,
        Integer severity,
        String details,
        LocalDateTime createdAt
) {
}
