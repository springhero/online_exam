package com.onlineexam.platform.controller;

import com.onlineexam.platform.dto.AttemptMonitoringResponse;
import com.onlineexam.platform.dto.ProctoringEventRequest;
import com.onlineexam.platform.service.ProctoringService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/proctoring")
@RequiredArgsConstructor
public class ProctoringController {

    private final ProctoringService proctoringService;

    @PostMapping("/attempts/{attemptId}/events")
    @PreAuthorize("hasRole('CANDIDATE')")
    public void recordEvent(@PathVariable Long attemptId, @Valid @RequestBody ProctoringEventRequest request, Authentication authentication) {
        proctoringService.recordEvent(attemptId, request, authentication.getName());
    }

    @GetMapping("/attempts")
    @PreAuthorize("hasAnyRole('PROCTOR','ADMIN')")
    public List<AttemptMonitoringResponse> monitoringFeed() {
        return proctoringService.listAttemptsForMonitoring();
    }
}
