package com.onlineexam.platform.dto;

import com.onlineexam.platform.model.ExamMode;
import com.onlineexam.platform.model.ExamStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public record ExamRequest(
        Long id,
        @NotBlank String title,
        @NotBlank String description,
        @NotBlank String subject,
        @NotNull Integer durationMinutes,
        @NotNull ExamMode mode,
        @NotNull ExamStatus status,
        @NotNull LocalDateTime startsAt,
        @NotNull LocalDateTime endsAt,
        Boolean aadhaarAuthenticationRequired,
        @Valid List<QuestionRequest> questions,
        List<Long> candidateIds
) {
}
