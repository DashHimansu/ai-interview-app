package com.interview.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "interview_rounds")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class InterviewRound {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "interview_id", nullable = false)
    private Interview interview;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Interview.RoundType roundType;

    @Column(nullable = false)
    private Integer roundNumber;          // 1, 2, 3

    private Integer totalQuestions;
    private Integer currentQuestionNumber;

    @Column(columnDefinition = "TEXT")
    private String roundFeedback;         // AI summary for this round

    private Double roundRating;           // avg score for round
    private Boolean roundCleared;         // true = passed, false = failed/stopped

    @Enumerated(EnumType.STRING)
    private RoundStatus status;

    private LocalDateTime startedAt;
    private LocalDateTime completedAt;

    @OneToMany(mappedBy = "round", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<InterviewQA> qaList = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        this.startedAt = LocalDateTime.now();
        if (this.status == null) this.status = RoundStatus.IN_PROGRESS;
    }

    public enum RoundStatus {
        IN_PROGRESS,
        CLEARED,
        FAILED
    }
}
