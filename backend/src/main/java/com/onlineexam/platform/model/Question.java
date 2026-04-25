package com.onlineexam.platform.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @Column(nullable = false)
    private Integer displayOrder;

    @Column(nullable = false, length = 4000)
    private String prompt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionType type;

    @Column(length = 4000)
    private String optionsCsv;

    @Column(length = 1000)
    private String correctAnswer;

    @Column(nullable = false)
    private Double maxScore;

    @Column(nullable = false)
    private boolean manualReviewRequired;
}
