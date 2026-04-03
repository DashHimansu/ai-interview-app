package com.interview.dto;

import lombok.Builder;
import lombok.Data;

@Data @Builder
public class QuestionResponse {
    private Long interviewId;
    private Long roundId;
    private String roundType;        // "TECHNICAL_ROUND_1"
    private String roundLabel;       // "Round 1 — Core Technical"
    private int roundNumber;
    private int totalRounds;
    private int questionNumber;
    private int totalQuestionsInRound;
    private String question;
    private String status;           // "IN_PROGRESS"
    private boolean isLastQuestion;
    private String roundFocus;
}
