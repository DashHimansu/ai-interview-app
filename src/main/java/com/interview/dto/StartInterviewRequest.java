package com.interview.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class StartInterviewRequest {

    @NotBlank(message = "Candidate name is required")
    private String candidateName;

    @NotBlank(message = "Interview topic is required")
    private String topic;

    @NotBlank(message = "Experience level is required")
    @Pattern(regexp = "JUNIOR|MID|SENIOR", message = "Must be JUNIOR, MID, or SENIOR")
    private String experienceLevel;

    @Min(value = 1, message = "Min 1 question per round")
    @Max(value = 15, message = "Max 15 questions per round")
    private int questionsPerRound = 5;
}
