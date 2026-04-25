package com.onlineexam.platform.service;

import com.onlineexam.platform.dto.EvaluationAnswerResponse;
import com.onlineexam.platform.dto.EvaluationItemRequest;
import com.onlineexam.platform.dto.EvaluationRequest;
import com.onlineexam.platform.dto.PendingEvaluationResponse;
import com.onlineexam.platform.model.Attempt;
import com.onlineexam.platform.model.AttemptAnswer;
import com.onlineexam.platform.model.AttemptStatus;
import com.onlineexam.platform.repository.AttemptAnswerRepository;
import com.onlineexam.platform.repository.AttemptRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EvaluationService {

    private final AttemptRepository attemptRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;

    @Transactional
    public List<PendingEvaluationResponse> listPendingEvaluations() {
        return attemptRepository.findAll().stream()
                .filter(attempt -> attempt.getStatus() == AttemptStatus.SUBMITTED)
                .filter(this::hasManualAnswers)
                .map(attempt -> new PendingEvaluationResponse(
                        attempt.getId(),
                        attempt.getExam().getTitle(),
                        anonymizedCandidateCode(attempt.getCandidate().getId()),
                        attempt.getAutoScore(),
                        attempt.getAnswers().stream()
                                .filter(answer -> answer.getQuestion().isManualReviewRequired())
                                .map(answer -> new EvaluationAnswerResponse(
                                        answer.getId(),
                                        answer.getQuestion().getId(),
                                        answer.getQuestion().getPrompt(),
                                        answer.getAnswerText(),
                                        answer.getQuestion().getMaxScore(),
                                        answer.getAwardedScore(),
                                        answer.getEvaluatorFeedback()
                                ))
                                .toList()
                ))
                .toList();
    }

    @Transactional
    public void submitEvaluation(Long attemptId, EvaluationRequest request) {
        Attempt attempt = attemptRepository.findById(attemptId).orElseThrow(() -> new IllegalArgumentException("Attempt not found"));
        if (attempt.getStatus() != AttemptStatus.SUBMITTED) {
            throw new IllegalStateException("Attempt is not awaiting evaluation");
        }

        for (EvaluationItemRequest item : request.answers()) {
            AttemptAnswer answer = attemptAnswerRepository.findById(item.answerId())
                    .orElseThrow(() -> new IllegalArgumentException("Answer not found"));
            if (!answer.getAttempt().getId().equals(attemptId)) {
                throw new IllegalStateException("Answer does not belong to attempt");
            }
            answer.setAwardedScore(item.awardedScore());
            answer.setEvaluatorFeedback(item.feedback());
            attemptAnswerRepository.save(answer);
        }

        double manualScore = attempt.getAnswers().stream()
                .filter(answer -> answer.getQuestion().isManualReviewRequired())
                .map(AttemptAnswer::getAwardedScore)
                .filter(java.util.Objects::nonNull)
                .reduce(0.0, Double::sum);
        boolean allManualScored = attempt.getAnswers().stream()
                .filter(answer -> answer.getQuestion().isManualReviewRequired())
                .allMatch(answer -> answer.getAwardedScore() != null);

        attempt.setManualScore(manualScore);
        attempt.setTotalScore(attempt.getAutoScore() + manualScore);
        if (allManualScored) {
            attempt.setStatus(AttemptStatus.EVALUATED);
        }
        attemptRepository.save(attempt);
    }

    private boolean hasManualAnswers(Attempt attempt) {
        return attempt.getAnswers().stream().anyMatch(answer -> answer.getQuestion().isManualReviewRequired());
    }

    private String anonymizedCandidateCode(Long candidateId) {
        return "CAND-" + String.format("%04d", candidateId);
    }
}
