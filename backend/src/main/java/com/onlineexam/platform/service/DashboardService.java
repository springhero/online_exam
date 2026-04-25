package com.onlineexam.platform.service;

import com.onlineexam.platform.dto.DashboardResponse;
import com.onlineexam.platform.model.AttemptStatus;
import com.onlineexam.platform.model.ExamStatus;
import com.onlineexam.platform.model.Role;
import com.onlineexam.platform.repository.AttemptRepository;
import com.onlineexam.platform.repository.ExamRepository;
import com.onlineexam.platform.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ExamRepository examRepository;
    private final UserRepository userRepository;
    private final AttemptRepository attemptRepository;

    public DashboardResponse getDashboard() {
        long totalExams = examRepository.count();
        long publishedExams = examRepository.findAllByStatus(ExamStatus.PUBLISHED).size();
        long totalCandidates = userRepository.findAllByRole(Role.CANDIDATE).size();
        long activeAttempts = attemptRepository.findAllByStatus(AttemptStatus.IN_PROGRESS).size();
        long submittedAttempts = attemptRepository.findAllByStatus(AttemptStatus.SUBMITTED).size();
        long flaggedAttempts = attemptRepository.findAll().stream().filter(attempt -> attempt.getSuspicionLevel() > 0).count();
        long pendingEvaluations = attemptRepository.findAllByStatus(AttemptStatus.SUBMITTED).size();
        return new DashboardResponse(
                totalExams,
                publishedExams,
                totalCandidates,
                activeAttempts,
                submittedAttempts,
                flaggedAttempts,
                pendingEvaluations
        );
    }
}
