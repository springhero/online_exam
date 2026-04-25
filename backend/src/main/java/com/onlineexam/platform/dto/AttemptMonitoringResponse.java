package com.onlineexam.platform.dto;

import com.onlineexam.platform.model.AttemptStatus;

import java.time.LocalDateTime;
import java.util.List;

public record AttemptMonitoringResponse(
        Long attemptId,
        String examTitle,
        Long examId,
        AttemptStatus status,
        LocalDateTime startedAt,
        LocalDateTime submittedAt,
        Integer suspicionLevel,
        Integer tabSwitchCount,
        Integer fullscreenExitCount,
        LocalDateTime lastHeartbeatAt,
        String candidateCode,
        String liveSnapshotDataUrl,
        String recordingDataUrl,
        List<ProctoringEventResponse> recentEvents
) {
}
