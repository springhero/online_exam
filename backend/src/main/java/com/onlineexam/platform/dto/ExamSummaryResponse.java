package com.onlineexam.platform.dto;

import com.onlineexam.platform.model.AttemptStatus;
import com.onlineexam.platform.model.ExamMode;
import com.onlineexam.platform.model.ExamStatus;

import java.time.LocalDateTime;

public record ExamSummaryResponse(
        Long id,
        String title,
        String subject,
        Integer durationMinutes,
        ExamMode mode,
        ExamStatus status,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        Boolean aadhaarAuthenticationRequired,
        Double totalMarks,
        AttemptStatus attemptStatus,
        Double score
) {
}
