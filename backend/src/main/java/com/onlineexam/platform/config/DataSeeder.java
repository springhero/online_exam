package com.onlineexam.platform.config;

import com.onlineexam.platform.model.*;
import com.onlineexam.platform.repository.EnrollmentRepository;
import com.onlineexam.platform.repository.ExamRepository;
import com.onlineexam.platform.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;

@Configuration
@RequiredArgsConstructor
public class DataSeeder {

    private final PasswordEncoder passwordEncoder;

    @Bean
    CommandLineRunner seedData(UserRepository userRepository, ExamRepository examRepository, EnrollmentRepository enrollmentRepository) {
        return args -> {
            if (userRepository.count() > 0) {
                return;
            }

            User admin = createUser("System Admin", "admin@onlineexam.local", Role.ADMIN, userRepository);
            User candidate = createUser("Ananya Singh", "candidate@onlineexam.local", Role.CANDIDATE, userRepository);
            createUser("Rahul Verma", "evaluator@onlineexam.local", Role.EVALUATOR, userRepository);
            createUser("Pooja Menon", "proctor@onlineexam.local", Role.PROCTOR, userRepository);

            Exam exam = new Exam();
            exam.setTitle("B.Voc Semester Screening Assessment");
            exam.setDescription("Mixed online examination with MCQ and descriptive answers, optional client-side proctoring, and evaluator review.");
            exam.setSubject("Applied Digital Skills");
            exam.setDurationMinutes(60);
            exam.setMode(ExamMode.PROCTORED);
            exam.setStatus(ExamStatus.PUBLISHED);
            exam.setAadhaarAuthenticationRequired(true);
            exam.setStartsAt(LocalDateTime.now().minusDays(1));
            exam.setEndsAt(LocalDateTime.now().plusDays(10));

            Question q1 = createQuestion(exam, 1, "Which HTTP method is most appropriate for creating a new resource?", QuestionType.SINGLE_CHOICE, "GET|POST|PUT|DELETE", "POST", 5.0);
            Question q2 = createQuestion(exam, 2, "Select all valid SQL constraints from the list below.", QuestionType.MULTI_CHOICE, "PRIMARY KEY|FOREIGN KEY|WHILE LOOP|CHECK", "PRIMARYKEY,FOREIGNKEY,CHECK", 10.0);
            Question q3 = createQuestion(exam, 3, "Write two lines describing how on-screen marking improves exam governance.", QuestionType.SUBJECTIVE, null, null, 15.0);
            exam.getQuestions().addAll(List.of(q1, q2, q3));
            exam.setTotalMarks(30.0);
            examRepository.save(exam);

            Enrollment enrollment = new Enrollment();
            enrollment.setExam(exam);
            enrollment.setCandidate(candidate);
            enrollmentRepository.save(enrollment);
        };
    }

    private User createUser(String fullName, String email, Role role, UserRepository userRepository) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("Password@123"));
        user.setRole(role);
        return userRepository.save(user);
    }

    private Question createQuestion(Exam exam, int order, String prompt, QuestionType type, String options, String correctAnswer, double maxScore) {
        Question question = new Question();
        question.setExam(exam);
        question.setDisplayOrder(order);
        question.setPrompt(prompt);
        question.setType(type);
        question.setOptionsCsv(options);
        question.setCorrectAnswer(correctAnswer);
        question.setMaxScore(maxScore);
        question.setManualReviewRequired(type == QuestionType.SUBJECTIVE || type == QuestionType.SHORT_TEXT);
        return question;
    }
}
