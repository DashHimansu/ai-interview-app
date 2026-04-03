package com.interview.dto;

import lombok.Builder;
import lombok.Data;

@Data @Builder
public class AnswerResponse {
    private Long interviewId;
    private Long roundId;
    private int questionNumber;
    private int totalQuestionsInRound;
    private String feedback;
    private Double score;

    // What happens next
    private String nextAction;       // ANSWER_NEXT | ROUND_RESULT | INTERVIEW_COMPLETE
    private String nextQuestion;     // null if round/interview ended
    private int nextQuestionNumber;

    // Round result fields (populated when round ends)
    private Double roundRating;
    private Boolean roundCleared;
    private String roundVerdict;     // "✅ Round Cleared!" | "❌ Round Failed"
    private String roundFeedback;
    private String nextRoundLabel;   // label of next round, or null
    private String nextRoundFocus;
}
