package com.interview.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data @Builder
public class RoundDetail {
    private int roundNumber;
    private String roundType;
    private String roundLabel;
    private String roundFocus;
    private Double roundRating;
    private Boolean roundCleared;
    private String roundVerdict;
    private String roundFeedback;
    private List<QADetail> qaDetails;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
}
