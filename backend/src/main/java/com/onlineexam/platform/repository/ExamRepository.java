package com.onlineexam.platform.repository;

import com.onlineexam.platform.model.Exam;
import com.onlineexam.platform.model.ExamStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findAllByStatus(ExamStatus status);
}
