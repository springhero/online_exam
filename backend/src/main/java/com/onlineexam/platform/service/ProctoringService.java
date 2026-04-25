package com.onlineexam.platform.service;

import com.onlineexam.platform.dto.AttemptMonitoringResponse;
import com.onlineexam.platform.dto.ProctoringEventRequest;
import com.onlineexam.platform.dto.ProctoringEventResponse;
import com.onlineexam.platform.model.Attempt;
import com.onlineexam.platform.model.ExamMode;
import com.onlineexam.platform.model.ProctoringEvent;
import com.onlineexam.platform.model.ProctoringEventType;
import com.onlineexam.platform.repository.AttemptRepository;
import com.onlineexam.platform.repository.ProctoringEventRepository;
import com.onlineexam.platform.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProctoringService {

    private final AttemptRepository attemptRepository;
    private final ProctoringEventRepository proctoringEventRepository;
    private final UserRepository userRepository;

    @Transactional
    public void recordEvent(Long attemptId, ProctoringEventRequest request, String email) {
        Attempt attempt = attemptRepository.findById(attemptId).orElseThrow(() -> new IllegalArgumentException("Attempt not found"));
        Long userId = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();
        if (!attempt.getCandidate().getId().equals(userId)) {
            throw new IllegalStateException("Attempt does not belong to logged-in candidate");
        }

        if (attempt.getExam().getMode() != com.onlineexam.platform.model.ExamMode.PROCTORED) {
            return;
        }

        ProctoringEvent event = new ProctoringEvent();
        event.setAttempt(attempt);
        event.setType(request.type());
        event.setSeverity(request.severity());
        event.setDetails(request.details());
        proctoringEventRepository.save(event);

        if (request.type() == ProctoringEventType.TAB_SWITCH) {
            attempt.setTabSwitchCount(attempt.getTabSwitchCount() + 1);
        }
        if (request.type() == ProctoringEventType.FULLSCREEN_EXIT) {
            attempt.setFullscreenExitCount(attempt.getFullscreenExitCount() + 1);
        }
        if (request.type() == ProctoringEventType.HEARTBEAT) {
            attempt.setLastHeartbeatAt(LocalDateTime.now());
        }
        attempt.setSuspicionLevel(attempt.getSuspicionLevel() + request.severity());
        attemptRepository.save(attempt);
    }

    @Transactional
    public List<AttemptMonitoringResponse> listAttemptsForMonitoring() {
        return attemptRepository.findAll().stream()
                .filter(attempt -> attempt.getExam().getMode() == ExamMode.PROCTORED)
                .map(attempt -> new AttemptMonitoringResponse(
                        attempt.getId(),
                        attempt.getExam().getTitle(),
                        attempt.getExam().getId(),
                        attempt.getStatus(),
                        attempt.getStartedAt(),
                        attempt.getSubmittedAt(),
                        attempt.getSuspicionLevel(),
                        attempt.getTabSwitchCount(),
                        attempt.getFullscreenExitCount(),
                        attempt.getLastHeartbeatAt(),
                        anonymizedCandidateCode(attempt.getCandidate().getId()),
                        attempt.getLiveSnapshotDataUrl(),
                        attempt.getRecordingDataUrl(),
                        proctoringEventRepository.findTop20ByAttemptOrderByCreatedAtDesc(attempt).stream()
                                .map(event -> new ProctoringEventResponse(
                                        event.getId(),
                                        event.getType(),
                                        event.getSeverity(),
                                        event.getDetails(),
                                        event.getCreatedAt()
                                ))
                                .toList()
                ))
                .toList();
    }

    private String anonymizedCandidateCode(Long candidateId) {
        return "CAND-" + String.format("%04d", candidateId);
    }
}
