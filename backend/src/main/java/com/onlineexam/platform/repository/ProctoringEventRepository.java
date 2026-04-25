package com.onlineexam.platform.repository;

import com.onlineexam.platform.model.Attempt;
import com.onlineexam.platform.model.ProctoringEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProctoringEventRepository extends JpaRepository<ProctoringEvent, Long> {
    List<ProctoringEvent> findTop20ByAttemptOrderByCreatedAtDesc(Attempt attempt);
}
