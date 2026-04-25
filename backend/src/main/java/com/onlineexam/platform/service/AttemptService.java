package com.onlineexam.platform.service;

import com.onlineexam.platform.dto.AnswerSaveRequest;
import com.onlineexam.platform.dto.AadhaarVerificationRequest;
import com.onlineexam.platform.dto.AttemptMediaRequest;
import com.onlineexam.platform.dto.AttemptStartResponse;
import com.onlineexam.platform.dto.AttemptSubmitResponse;
import com.onlineexam.platform.model.*;
import com.onlineexam.platform.repository.AttemptAnswerRepository;
import com.onlineexam.platform.repository.AttemptRepository;
import com.onlineexam.platform.repository.EnrollmentRepository;
import com.onlineexam.platform.repository.ExamRepository;
import com.onlineexam.platform.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttemptService {

    private final AttemptRepository attemptRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final ExamRepository examRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;

    @Transactional
    public AttemptStartResponse startAttempt(Long examId, String email) {
        User candidate = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
        Exam exam = examRepository.findById(examId).orElseThrow(() -> new IllegalArgumentException("Exam not found"));

        if (exam.getStatus() != ExamStatus.PUBLISHED) {
            throw new IllegalStateException("Exam is not published");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(exam.getStartsAt()) || now.isAfter(exam.getEndsAt())) {
            throw new IllegalStateException("Exam is not currently available");
        }
        if (enrollmentRepository.findByExamAndCandidate(exam, candidate).isEmpty()) {
            throw new IllegalStateException("Candidate is not enrolled in this exam");
        }

        Attempt attempt = attemptRepository.findByExamAndCandidate(exam, candidate).orElseGet(() -> {
            Attempt created = new Attempt();
            created.setExam(exam);
            created.setCandidate(candidate);
            return created;
        });

        if (attempt.getStatus() == AttemptStatus.SUBMITTED || attempt.getStatus() == AttemptStatus.EVALUATED) {
            throw new IllegalStateException("Attempt already completed");
        }
        if (Boolean.TRUE.equals(exam.getAadhaarAuthenticationRequired()) && !Boolean.TRUE.equals(attempt.getAadhaarVerified())) {
            throw new IllegalStateException("Aadhaar verification is required before starting this exam");
        }

        attempt.setStatus(AttemptStatus.IN_PROGRESS);
        attempt.setStartedAt(attempt.getStartedAt() == null ? LocalDateTime.now() : attempt.getStartedAt());
        Attempt saved = attemptRepository.save(attempt);

        if (saved.getAnswers().isEmpty()) {
            for (Question question : exam.getQuestions().stream().sorted(Comparator.comparing(Question::getDisplayOrder)).toList()) {
                AttemptAnswer answer = new AttemptAnswer();
                answer.setAttempt(saved);
                answer.setQuestion(question);
                attemptAnswerRepository.save(answer);
            }
        }

        return new AttemptStartResponse(saved.getId(), saved.getStartedAt());
    }

    @Transactional
    public void saveAnswer(Long attemptId, AnswerSaveRequest request, String email) {
        Attempt attempt = getOwnedAttempt(attemptId, email);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new IllegalStateException("Attempt is not active");
        }

        Question question = attempt.getExam().getQuestions().stream()
                .filter(item -> item.getId().equals(request.questionId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Question not part of exam"));

        AttemptAnswer answer = attemptAnswerRepository.findByAttemptAndQuestion(attempt, question)
                .orElseThrow(() -> new IllegalArgumentException("Answer not found"));
        answer.setSelectedOptions(request.selectedOptions());
        answer.setAnswerText(request.answerText());
        attemptAnswerRepository.save(answer);
    }

    @Transactional
    public void verifyAadhaar(Long examId, AadhaarVerificationRequest request, String email) {
        User candidate = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
        Exam exam = examRepository.findById(examId).orElseThrow(() -> new IllegalArgumentException("Exam not found"));
        if (enrollmentRepository.findByExamAndCandidate(exam, candidate).isEmpty()) {
            throw new IllegalStateException("Candidate is not enrolled in this exam");
        }
        if (request.aadhaarLastFour() == null || !request.aadhaarLastFour().matches("\\d{4}") || !Boolean.TRUE.equals(request.biometricConsent())) {
            throw new IllegalArgumentException("Valid Aadhaar last four digits and biometric consent are required");
        }
        Attempt attempt = attemptRepository.findByExamAndCandidate(exam, candidate).orElseGet(() -> {
            Attempt created = new Attempt();
            created.setExam(exam);
            created.setCandidate(candidate);
            return created;
        });
        attempt.setAadhaarVerified(true);
        attemptRepository.save(attempt);
    }

    @Transactional
    public void saveLiveSnapshot(Long attemptId, AttemptMediaRequest request, String email) {
        Attempt attempt = getOwnedAttempt(attemptId, email);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            return;
        }
        attempt.setLiveSnapshotDataUrl(request.dataUrl());
        attemptRepository.save(attempt);
    }

    @Transactional
    public void saveRecording(Long attemptId, AttemptMediaRequest request, String email) {
        Attempt attempt = getOwnedAttempt(attemptId, email);
        attempt.setRecordingDataUrl(request.dataUrl());
        attemptRepository.save(attempt);
    }

    @Transactional
    public AttemptSubmitResponse submitAttempt(Long attemptId, String email) {
        Attempt attempt = getOwnedAttempt(attemptId, email);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new IllegalStateException("Attempt is not active");
        }

        double autoScore = 0.0;
        boolean requiresManualEvaluation = false;
        List<AttemptAnswer> answers = attemptAnswerRepository.findAllByAttempt(attempt);
        for (AttemptAnswer answer : answers) {
            Question question = answer.getQuestion();
            if (question.isManualReviewRequired()) {
                requiresManualEvaluation = true;
                continue;
            }
            double awarded = isCorrect(question.getCorrectAnswer(), answer.getSelectedOptions()) ? question.getMaxScore() : 0.0;
            answer.setAwardedScore(awarded);
            autoScore += awarded;
        }

        attempt.setAutoScore(autoScore);
        attempt.setTotalScore(autoScore + attempt.getManualScore());
        attempt.setSubmittedAt(LocalDateTime.now());
        attempt.setStatus(requiresManualEvaluation ? AttemptStatus.SUBMITTED : AttemptStatus.EVALUATED);
        attempt.setTimeSpentSeconds(
                attempt.getStartedAt() == null ? 0L :
                        java.time.Duration.between(attempt.getStartedAt(), attempt.getSubmittedAt()).getSeconds()
        );
        attemptRepository.save(attempt);

        return new AttemptSubmitResponse(
                attempt.getId(),
                attempt.getStatus(),
                attempt.getAutoScore(),
                attempt.getManualScore(),
                attempt.getTotalScore(),
                attempt.getSuspicionLevel()
        );
    }

    private Attempt getOwnedAttempt(Long attemptId, String email) {
        User candidate = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
        Attempt attempt = attemptRepository.findById(attemptId).orElseThrow(() -> new IllegalArgumentException("Attempt not found"));
        if (!attempt.getCandidate().getId().equals(candidate.getId())) {
            throw new IllegalStateException("Attempt does not belong to the logged-in candidate");
        }
        return attempt;
    }

    private boolean isCorrect(String correctAnswer, String selectedOptions) {
        if (correctAnswer == null || selectedOptions == null) {
            return false;
        }
        return normalize(correctAnswer).equals(normalize(selectedOptions));
    }

    private String normalize(String value) {
        return value.replace(" ", "").trim().toUpperCase();
    }
}
