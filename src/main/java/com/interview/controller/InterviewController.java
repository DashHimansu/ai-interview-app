package com.interview.controller;

import com.interview.dto.*;
import com.interview.service.InterviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class InterviewController {

    private final InterviewService interviewService;

    @PostMapping("/start")
    public ResponseEntity<QuestionResponse> startInterview(
            @Valid @RequestBody StartInterviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(interviewService.startInterview(request));
    }

    @PostMapping("/{interviewId}/answer")
    public ResponseEntity<AnswerResponse> submitAnswer(
            @PathVariable Long interviewId,
            @Valid @RequestBody AnswerRequest request) {
        return ResponseEntity.ok(interviewService.submitAnswer(interviewId, request));
    }

    @PostMapping("/{interviewId}/next-round")
    public ResponseEntity<QuestionResponse> nextRound(@PathVariable Long interviewId) {
        return ResponseEntity.ok(interviewService.proceedToNextRound(interviewId));
    }

    @GetMapping("/{interviewId}/report")
    public ResponseEntity<ReportResponse> getReport(@PathVariable Long interviewId) {
        return ResponseEntity.ok(interviewService.getReport(interviewId));
    }

    @GetMapping
    public ResponseEntity<List<InterviewSummary>> getAllInterviews() {
        return ResponseEntity.ok(interviewService.getAllInterviews());
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "model", "llama-3.3-70b-versatile (Groq)"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleBadState(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "An unexpected error occurred: " + ex.getMessage()));
    }
}
