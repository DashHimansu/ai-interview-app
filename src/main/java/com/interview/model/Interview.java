package com.interview.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "interviews")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Interview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String candidateName;

    @Column(nullable = false)
    private String topic;

    @Column(nullable = false)
    private String experienceLevel; // JUNIOR | MID | SENIOR

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InterviewStatus status;

    // Current round info
    @Enumerated(EnumType.STRING)
    private RoundType currentRound;

    private Integer questionsPerRound;
    private Integer currentQuestionNumber; // within current round

    // Overall result
    @Column(columnDefinition = "TEXT")
    private String overallFeedback;

    private Double finalRating;
    private Boolean finalQualified;

    @Column(nullable = false, updatable = false)
    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    @OneToMany(mappedBy = "interview", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<InterviewRound> rounds = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        this.startedAt = LocalDateTime.now();
        if (this.status == null) this.status = InterviewStatus.IN_PROGRESS;
    }

    public enum InterviewStatus {
        IN_PROGRESS,
        ROUND_FAILED,   // stopped mid-way — did not clear a round
        COMPLETED       // all rounds done (pass or fail)
    }

    public enum RoundType {
        TECHNICAL_ROUND_1("Round 1 — Core Technical",
            "Focus on fundamental concepts, data structures, core language features."),
        TECHNICAL_ROUND_2("Round 2 — Advanced Technical",
            "Focus on system design, architecture, performance, advanced patterns."),
        MANAGERIAL_ROUND("Round 3 — Managerial & Behavioural",
            "Focus on leadership, conflict resolution, teamwork, past experiences.");

        public final String label;
        public final String focus;

        RoundType(String label, String focus) {
            this.label = label;
            this.focus = focus;
        }

        public RoundType next() {
            return switch (this) {
                case TECHNICAL_ROUND_1 -> TECHNICAL_ROUND_2;
                case TECHNICAL_ROUND_2 -> MANAGERIAL_ROUND;
                case MANAGERIAL_ROUND  -> null;
            };
        }

        public boolean isLast() {
            return this == MANAGERIAL_ROUND;
        }
    }
}
