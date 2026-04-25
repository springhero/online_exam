package com.onlineexam.platform.controller;

import com.onlineexam.platform.dto.CandidateAssignmentRequest;
import com.onlineexam.platform.dto.ExamDetailResponse;
import com.onlineexam.platform.dto.ExamRequest;
import com.onlineexam.platform.dto.ExamSummaryResponse;
import com.onlineexam.platform.dto.UserResponse;
import com.onlineexam.platform.service.AuthService;
import com.onlineexam.platform.service.ExamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/exams")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;
    private final AuthService authService;

    @GetMapping
    public List<ExamSummaryResponse> list(Authentication authentication) {
        return examService.listExamsForUser(authentication.getName());
    }

    @GetMapping("/{examId}")
    public ExamDetailResponse getById(@PathVariable Long examId, Authentication authentication) {
        return examService.getExamDetail(examId, authentication.getName());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ExamDetailResponse create(@Valid @RequestBody ExamRequest request) {
        return examService.saveExam(request);
    }

    @PutMapping("/{examId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ExamDetailResponse update(@PathVariable Long examId, @Valid @RequestBody ExamRequest request) {
        return examService.saveExam(new ExamRequest(
                examId,
                request.title(),
                request.description(),
                request.subject(),
                request.durationMinutes(),
                request.mode(),
                request.status(),
                request.startsAt(),
                request.endsAt(),
                request.aadhaarAuthenticationRequired(),
                request.questions(),
                request.candidateIds()
        ));
    }

    @GetMapping("/candidates")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponse> listCandidates() {
        return examService.getCandidates().stream().map(authService::toResponse).toList();
    }

    @PostMapping("/{examId}/candidates")
    @PreAuthorize("hasRole('ADMIN')")
    public ExamDetailResponse assignCandidates(@PathVariable Long examId, @RequestBody CandidateAssignmentRequest request) {
        return examService.assignCandidates(examId, request.candidateIds());
    }

    @DeleteMapping("/{examId}/candidates/{candidateId}/attempt")
    @PreAuthorize("hasRole('ADMIN')")
    public void resetCandidateAttempt(@PathVariable Long examId, @PathVariable Long candidateId) {
        examService.resetCandidateAttempt(examId, candidateId);
    }
}
