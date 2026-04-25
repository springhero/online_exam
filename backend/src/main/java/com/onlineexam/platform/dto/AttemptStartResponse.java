package com.onlineexam.platform.dto;

import java.time.LocalDateTime;

public record AttemptStartResponse(
        Long attemptId,
        LocalDateTime startedAt
) {
}
