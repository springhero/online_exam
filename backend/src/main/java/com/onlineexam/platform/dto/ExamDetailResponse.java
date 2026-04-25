package com.onlineexam.platform.dto;

import com.onlineexam.platform.model.AttemptStatus;
import com.onlineexam.platform.model.ExamMode;
import com.onlineexam.platform.model.ExamStatus;

import java.time.LocalDateTime;
import java.util.List;

public record ExamDetailResponse(
        Long id,
        String title,
        String description,
        String subject,
        Integer durationMinutes,
        ExamMode mode,
        ExamStatus status,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        Boolean aadhaarAuthenticationRequired,
        Double totalMarks,
        AttemptStatus attemptStatus,
        Long attemptId,
        Boolean attemptAadhaarVerified,
        LocalDateTime attemptStartedAt,
        LocalDateTime attemptSubmittedAt,
        List<QuestionResponse> questions
) {
}
