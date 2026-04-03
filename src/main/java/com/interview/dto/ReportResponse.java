package com.interview.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data @Builder
public class ReportResponse {
    private Long interviewId;
    private String candidateName;
    private String topic;
    private String experienceLevel;
    private Double finalRating;
    private Boolean finalQualified;
    private String verdict;
    private String overallFeedback;
    private String status;           // COMPLETED | ROUND_FAILED
    private int roundsCleared;
    private int totalRounds;
    private String passThreshold;
    private List<RoundDetail> rounds;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private String durationMinutes;
}
