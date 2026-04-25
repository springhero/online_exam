package com.onlineexam.platform.repository;

import com.onlineexam.platform.model.Attempt;
import com.onlineexam.platform.model.AttemptStatus;
import com.onlineexam.platform.model.Exam;
import com.onlineexam.platform.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {
    Optional<Attempt> findByExamAndCandidate(Exam exam, User candidate);

    List<Attempt> findAllByCandidate(User candidate);

    List<Attempt> findAllByStatus(AttemptStatus status);
}
