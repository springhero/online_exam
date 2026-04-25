package com.onlineexam.platform.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"exam_id", "candidate_id"}))
public class Attempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id", nullable = false)
    private User candidate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttemptStatus status = AttemptStatus.NOT_STARTED;

    private LocalDateTime startedAt;

    private LocalDateTime submittedAt;

    @Column(nullable = false)
    private Long timeSpentSeconds = 0L;

    @Column(nullable = false)
    private Integer tabSwitchCount = 0;

    @Column(nullable = false)
    private Integer fullscreenExitCount = 0;

    private LocalDateTime lastHeartbeatAt;

    @Column(nullable = false)
    private Double autoScore = 0.0;

    @Column(nullable = false)
    private Double manualScore = 0.0;

    @Column(nullable = false)
    private Double totalScore = 0.0;

    @Column(nullable = false)
    private Integer suspicionLevel = 0;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private Boolean aadhaarVerified = false;

    @Lob
    private String liveSnapshotDataUrl;

    @Lob
    private String recordingDataUrl;

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AttemptAnswer> answers = new ArrayList<>();

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt DESC")
    private List<ProctoringEvent> proctoringEvents = new ArrayList<>();
}
