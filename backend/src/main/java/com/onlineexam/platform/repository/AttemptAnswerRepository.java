package com.onlineexam.platform.repository;

import com.onlineexam.platform.model.Attempt;
import com.onlineexam.platform.model.AttemptAnswer;
import com.onlineexam.platform.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {
    Optional<AttemptAnswer> findByAttemptAndQuestion(Attempt attempt, Question question);

    List<AttemptAnswer> findAllByAttempt(Attempt attempt);
}
