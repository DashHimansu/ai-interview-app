package com.interview.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data @Builder
public class QADetail {
    private int questionNumber;
    private String question;
    private String answer;
    private String aiFeedback;
    private Double questionScore;
    private LocalDateTime answeredAt;
}
