package com.onlineexam.platform.controller;

import com.onlineexam.platform.dto.EvaluationRequest;
import com.onlineexam.platform.dto.PendingEvaluationResponse;
import com.onlineexam.platform.service.EvaluationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evaluations")
@RequiredArgsConstructor
public class EvaluationController {

    private final EvaluationService evaluationService;

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('EVALUATOR','ADMIN')")
    public List<PendingEvaluationResponse> pending() {
        return evaluationService.listPendingEvaluations();
    }

    @PostMapping("/attempts/{attemptId}")
    @PreAuthorize("hasAnyRole('EVALUATOR','ADMIN')")
    public void submit(@PathVariable Long attemptId, @Valid @RequestBody EvaluationRequest request) {
        evaluationService.submitEvaluation(attemptId, request);
    }
}
