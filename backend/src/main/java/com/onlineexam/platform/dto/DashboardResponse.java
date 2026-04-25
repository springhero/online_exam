package com.onlineexam.platform.dto;

public record DashboardResponse(
        long totalExams,
        long publishedExams,
        long totalCandidates,
        long activeAttempts,
        long submittedAttempts,
        long flaggedAttempts,
        long pendingEvaluations
) {
}
