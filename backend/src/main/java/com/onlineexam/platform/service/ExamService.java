package com.onlineexam.platform.service;

import com.onlineexam.platform.dto.ExamDetailResponse;
import com.onlineexam.platform.dto.ExamRequest;
import com.onlineexam.platform.dto.ExamSummaryResponse;
import com.onlineexam.platform.dto.QuestionRequest;
import com.onlineexam.platform.dto.QuestionResponse;
import com.onlineexam.platform.model.*;
import com.onlineexam.platform.model.AttemptAnswer;
import com.onlineexam.platform.repository.AttemptRepository;
import com.onlineexam.platform.repository.EnrollmentRepository;
import com.onlineexam.platform.repository.ExamRepository;
import com.onlineexam.platform.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ExamService {

    private final ExamRepository examRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttemptRepository attemptRepository;

    @Transactional
    public ExamDetailResponse saveExam(ExamRequest request) {
        Exam exam = request.id() == null
                ? new Exam()
                : examRepository.findById(request.id()).orElseThrow(() -> new IllegalArgumentException("Exam not found"));

        exam.setTitle(request.title());
        exam.setDescription(request.description());
        exam.setSubject(request.subject());
        exam.setDurationMinutes(request.durationMinutes());
        exam.setMode(request.mode());
        exam.setStatus(request.status());
        exam.setStartsAt(request.startsAt());
        exam.setEndsAt(request.endsAt());
        exam.setAadhaarAuthenticationRequired(Boolean.TRUE.equals(request.aadhaarAuthenticationRequired()));
        exam.getQuestions().clear();

        double totalMarks = 0.0;
        int displayOrder = 1;
        for (QuestionRequest questionRequest : request.questions()) {
            Question question = new Question();
            question.setExam(exam);
            question.setDisplayOrder(displayOrder++);
            question.setPrompt(questionRequest.prompt());
            question.setType(questionRequest.type());
            question.setOptionsCsv(questionRequest.options() == null ? null : String.join("|", questionRequest.options()));
            question.setCorrectAnswer(questionRequest.correctAnswer());
            question.setMaxScore(questionRequest.maxScore());
            question.setManualReviewRequired(
                    questionRequest.type() == QuestionType.SUBJECTIVE || questionRequest.type() == QuestionType.SHORT_TEXT
            );
            exam.getQuestions().add(question);
            totalMarks += questionRequest.maxScore();
        }
        exam.setTotalMarks(totalMarks);

        Exam saved = examRepository.save(exam);

        if (request.candidateIds() != null) {
            List<Enrollment> existing = enrollmentRepository.findAll().stream()
                    .filter(enrollment -> enrollment.getExam().getId().equals(saved.getId()))
                    .toList();
            enrollmentRepository.deleteAll(existing);

            for (Long candidateId : request.candidateIds()) {
                User candidate = userRepository.findById(candidateId)
                        .orElseThrow(() -> new IllegalArgumentException("Candidate not found: " + candidateId));
                Enrollment enrollment = new Enrollment();
                enrollment.setExam(saved);
                enrollment.setCandidate(candidate);
                enrollmentRepository.save(enrollment);
            }
        }

        return getExamDetail(saved.getId(), null);
    }

    @Transactional
    public List<ExamSummaryResponse> listExamsForUser(String email) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
        List<Exam> exams;
        if (user.getRole() == Role.CANDIDATE) {
            exams = enrollmentRepository.findAllByCandidate(user).stream()
                    .map(Enrollment::getExam)
                    .sorted(Comparator.comparing(Exam::getStartsAt))
                    .toList();
        } else {
            exams = examRepository.findAll().stream()
                    .sorted(Comparator.comparing(Exam::getStartsAt))
                    .toList();
        }

        return exams.stream().map(exam -> {
            Attempt attempt = attemptRepository.findByExamAndCandidate(exam, user).orElse(null);
            return new ExamSummaryResponse(
                    exam.getId(),
                    exam.getTitle(),
                    exam.getSubject(),
                    exam.getDurationMinutes(),
                    exam.getMode(),
                    exam.getStatus(),
                    exam.getStartsAt(),
                    exam.getEndsAt(),
                    exam.getAadhaarAuthenticationRequired(),
                    exam.getTotalMarks(),
                    attempt != null ? attempt.getStatus() : AttemptStatus.NOT_STARTED,
                    attempt != null ? attempt.getTotalScore() : null
            );
        }).toList();
    }

    @Transactional
    public ExamDetailResponse getExamDetail(Long examId, String email) {
        Exam exam = examRepository.findById(examId).orElseThrow(() -> new IllegalArgumentException("Exam not found"));
        User user = email == null ? null : userRepository.findByEmail(email).orElse(null);
        Attempt attempt = null;
        if (user != null && user.getRole() == Role.CANDIDATE) {
            attempt = attemptRepository.findByExamAndCandidate(exam, user).orElse(null);
        }

        Map<Long, AttemptAnswer> answerMap = new HashMap<>();
        if (attempt != null) {
            for (AttemptAnswer answer : attempt.getAnswers()) {
                answerMap.put(answer.getQuestion().getId(), answer);
            }
        }

        List<QuestionResponse> questions = exam.getQuestions().stream()
                .map(question -> {
                    AttemptAnswer answer = answerMap.get(question.getId());
                    return new QuestionResponse(
                            question.getId(),
                            question.getDisplayOrder(),
                            question.getPrompt(),
                            question.getType(),
                            splitCsv(question.getOptionsCsv()),
                            question.getMaxScore(),
                            answer != null ? answer.getSelectedOptions() : null,
                            answer != null ? answer.getAnswerText() : null,
                            answer != null ? answer.getAwardedScore() : null,
                            answer != null ? answer.getEvaluatorFeedback() : null
                    );
                })
                .toList();

        return new ExamDetailResponse(
                exam.getId(),
                exam.getTitle(),
                exam.getDescription(),
                exam.getSubject(),
                exam.getDurationMinutes(),
                exam.getMode(),
                exam.getStatus(),
                exam.getStartsAt(),
                exam.getEndsAt(),
                exam.getAadhaarAuthenticationRequired(),
                exam.getTotalMarks(),
                attempt != null ? attempt.getStatus() : AttemptStatus.NOT_STARTED,
                attempt != null ? attempt.getId() : null,
                attempt != null ? attempt.getAadhaarVerified() : false,
                attempt != null ? attempt.getStartedAt() : null,
                attempt != null ? attempt.getSubmittedAt() : null,
                questions
        );
    }

    @Transactional
    public List<User> getCandidates() {
        return userRepository.findAllByRole(Role.CANDIDATE);
    }

    @Transactional
    public ExamDetailResponse assignCandidates(Long examId, List<Long> candidateIds) {
        Exam exam = examRepository.findById(examId).orElseThrow(() -> new IllegalArgumentException("Exam not found"));
        for (Long candidateId : candidateIds == null ? List.<Long>of() : candidateIds) {
            User candidate = userRepository.findById(candidateId)
                    .orElseThrow(() -> new IllegalArgumentException("Candidate not found: " + candidateId));
            if (candidate.getRole() != Role.CANDIDATE) {
                throw new IllegalArgumentException("User is not a candidate: " + candidateId);
            }
            if (enrollmentRepository.findByExamAndCandidate(exam, candidate).isEmpty()) {
                Enrollment enrollment = new Enrollment();
                enrollment.setExam(exam);
                enrollment.setCandidate(candidate);
                enrollmentRepository.save(enrollment);
            }
        }
        return getExamDetail(examId, null);
    }

    @Transactional
    public void resetCandidateAttempt(Long examId, Long candidateId) {
        Exam exam = examRepository.findById(examId).orElseThrow(() -> new IllegalArgumentException("Exam not found"));
        User candidate = userRepository.findById(candidateId)
                .orElseThrow(() -> new IllegalArgumentException("Candidate not found: " + candidateId));
        Attempt attempt = attemptRepository.findByExamAndCandidate(exam, candidate).orElse(null);
        if (attempt != null) {
            attemptRepository.delete(attempt);
        }
    }

    private List<String> splitCsv(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split("\\|")).toList();
    }
}
