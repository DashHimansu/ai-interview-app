package com.interview.dto;

import com.interview.model.Interview;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data @Builder
public class InterviewSummary {
    private Long id;
    private String candidateName;
    private String topic;
    private String experienceLevel;
    private Interview.InterviewStatus status;
    private String currentRound;
    private Double finalRating;
    private Boolean finalQualified;
    private String verdict;
    private int roundsCleared;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
}
