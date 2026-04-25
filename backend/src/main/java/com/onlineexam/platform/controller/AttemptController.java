package com.onlineexam.platform.controller;

import com.onlineexam.platform.dto.AnswerSaveRequest;
import com.onlineexam.platform.dto.AadhaarVerificationRequest;
import com.onlineexam.platform.dto.AttemptMediaRequest;
import com.onlineexam.platform.dto.AttemptStartResponse;
import com.onlineexam.platform.dto.AttemptSubmitResponse;
import com.onlineexam.platform.service.AttemptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/attempts")
@RequiredArgsConstructor
public class AttemptController {

    private final AttemptService attemptService;

    @PostMapping("/exam/{examId}/start")
    @PreAuthorize("hasRole('CANDIDATE')")
    public AttemptStartResponse startAttempt(@PathVariable Long examId, Authentication authentication) {
        return attemptService.startAttempt(examId, authentication.getName());
    }

    @PostMapping("/exam/{examId}/aadhaar/verify")
    @PreAuthorize("hasRole('CANDIDATE')")
    public void verifyAadhaar(@PathVariable Long examId, @RequestBody AadhaarVerificationRequest request, Authentication authentication) {
        attemptService.verifyAadhaar(examId, request, authentication.getName());
    }

    @PutMapping("/{attemptId}/answers")
    @PreAuthorize("hasRole('CANDIDATE')")
    public void saveAnswer(@PathVariable Long attemptId, @Valid @RequestBody AnswerSaveRequest request, Authentication authentication) {
        attemptService.saveAnswer(attemptId, request, authentication.getName());
    }

    @PostMapping("/{attemptId}/submit")
    @PreAuthorize("hasRole('CANDIDATE')")
    public AttemptSubmitResponse submitAttempt(@PathVariable Long attemptId, Authentication authentication) {
        return attemptService.submitAttempt(attemptId, authentication.getName());
    }

    @PutMapping("/{attemptId}/live-snapshot")
    @PreAuthorize("hasRole('CANDIDATE')")
    public void saveLiveSnapshot(@PathVariable Long attemptId, @RequestBody AttemptMediaRequest request, Authentication authentication) {
        attemptService.saveLiveSnapshot(attemptId, request, authentication.getName());
    }

    @PutMapping("/{attemptId}/recording")
    @PreAuthorize("hasRole('CANDIDATE')")
    public void saveRecording(@PathVariable Long attemptId, @RequestBody AttemptMediaRequest request, Authentication authentication) {
        attemptService.saveRecording(attemptId, request, authentication.getName());
    }
}
