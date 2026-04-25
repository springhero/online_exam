package com.onlineexam.platform.repository;

import com.onlineexam.platform.model.Enrollment;
import com.onlineexam.platform.model.Exam;
import com.onlineexam.platform.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    List<Enrollment> findAllByCandidate(User candidate);

    Optional<Enrollment> findByExamAndCandidate(Exam exam, User candidate);
}
