package com.interview.service;

import com.interview.dto.*;
import com.interview.model.*;
import com.interview.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InterviewService {

    private final OpenAiChatModel chatModel;
    private final InterviewRepository interviewRepository;
    private final InterviewRoundRepository roundRepository;
    private final InterviewQARepository qaRepository;

    @Value("${interview.pass-threshold:6.0}")
    private double passThreshold;

    private static final int TOTAL_ROUNDS = 3;

    // ═════════════════════════════════════════════════════════
    // 1. START INTERVIEW  →  begin Round 1
    // ═════════════════════════════════════════════════════════
    @Transactional
    public QuestionResponse startInterview(StartInterviewRequest request) {
        log.info("Starting interview: candidate={} topic={} level={} qPerRound={}",
                request.getCandidateName(), request.getTopic(),
                request.getExperienceLevel(), request.getQuestionsPerRound());

        Interview interview = Interview.builder()
                .candidateName(request.getCandidateName())
                .topic(request.getTopic())
                .experienceLevel(request.getExperienceLevel())
                .status(Interview.InterviewStatus.IN_PROGRESS)
                .questionsPerRound(request.getQuestionsPerRound())
                .currentRound(Interview.RoundType.TECHNICAL_ROUND_1)
                .currentQuestionNumber(1)
                .build();
        interview = interviewRepository.save(interview);

        return startRound(interview, Interview.RoundType.TECHNICAL_ROUND_1, 1);
    }

    // ═════════════════════════════════════════════════════════
    // 2. SUBMIT ANSWER
    // ═════════════════════════════════════════════════════════
    @Transactional
    public AnswerResponse submitAnswer(Long interviewId, AnswerRequest request) {
        Interview interview = getInterviewOrThrow(interviewId);

        if (interview.getStatus() != Interview.InterviewStatus.IN_PROGRESS) {
            throw new IllegalStateException("Interview is no longer in progress.");
        }

        // Get active round
        InterviewRound activeRound = roundRepository
                .findByInterviewIdAndStatus(interviewId, InterviewRound.RoundStatus.IN_PROGRESS)
                .orElseThrow(() -> new IllegalStateException("No active round found."));

        int currentQNum = activeRound.getCurrentQuestionNumber();
        int totalQ      = activeRound.getTotalQuestions();

        // Get the current unanswered QA
        InterviewQA currentQA = qaRepository
                .findByRoundIdOrderByQuestionNumber(activeRound.getId())
                .stream()
                .filter(qa -> qa.getQuestionNumber() == currentQNum)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Question not found: " + currentQNum));

        // Evaluate answer via AI
        String[] result  = evaluateAnswer(interview, activeRound, currentQA.getQuestion(), request.getAnswer());
        String feedback  = result[0];
        double score     = Double.parseDouble(result[1]);

        currentQA.setAnswer(request.getAnswer());
        currentQA.setAiFeedback(feedback);
        currentQA.setQuestionScore(score);
        currentQA.setAnsweredAt(LocalDateTime.now());
        qaRepository.save(currentQA);

        boolean isLastQInRound = (currentQNum >= totalQ);

        if (!isLastQInRound) {
            // ── More questions in this round ──────────────────
            int nextQNum = currentQNum + 1;
            activeRound.setCurrentQuestionNumber(nextQNum);
            roundRepository.save(activeRound);
            interview.setCurrentQuestionNumber(nextQNum);
            interviewRepository.save(interview);

            String nextQ = generateQuestion(interview, activeRound, nextQNum,
                    currentQA.getQuestion());
            saveQAPlaceholder(interview, activeRound, nextQNum, nextQ);

            return AnswerResponse.builder()
                    .interviewId(interviewId)
                    .roundId(activeRound.getId())
                    .questionNumber(currentQNum)
                    .totalQuestionsInRound(totalQ)
                    .feedback(feedback)
                    .score(score)
                    .nextAction("ANSWER_NEXT")
                    .nextQuestion(nextQ)
                    .nextQuestionNumber(nextQNum)
                    .build();
        }

        // ── Last question in this round: evaluate round ──────
        return finishRound(interview, activeRound, feedback, score);
    }

    // ═════════════════════════════════════════════════════════
    // 3. PROCEED TO NEXT ROUND  (called after client sees result)
    // ═════════════════════════════════════════════════════════
    @Transactional
    public QuestionResponse proceedToNextRound(Long interviewId) {
        Interview interview = getInterviewOrThrow(interviewId);

        Interview.RoundType nextRound = interview.getCurrentRound().next();
        if (nextRound == null) {
            throw new IllegalStateException("No next round available.");
        }

        int nextRoundNumber = getRoundNumber(nextRound);
        return startRound(interview, nextRound, nextRoundNumber);
    }

    // ═════════════════════════════════════════════════════════
    // 4. GET REPORT
    // ═════════════════════════════════════════════════════════
    @Transactional(readOnly = true)
    public ReportResponse getReport(Long interviewId) {
        Interview interview = getInterviewOrThrow(interviewId);
        List<InterviewRound> rounds = roundRepository
                .findByInterviewIdOrderByRoundNumber(interviewId);

        List<RoundDetail> roundDetails = rounds.stream().map(r -> {
            List<QADetail> qas = qaRepository
                    .findByRoundIdOrderByQuestionNumber(r.getId())
                    .stream()
                    .map(qa -> QADetail.builder()
                            .questionNumber(qa.getQuestionNumber())
                            .question(qa.getQuestion())
                            .answer(qa.getAnswer())
                            .aiFeedback(qa.getAiFeedback())
                            .questionScore(qa.getQuestionScore())
                            .answeredAt(qa.getAnsweredAt())
                            .build())
                    .collect(Collectors.toList());

            return RoundDetail.builder()
                    .roundNumber(r.getRoundNumber())
                    .roundType(r.getRoundType().name())
                    .roundLabel(r.getRoundType().label)
                    .roundFocus(r.getRoundType().focus)
                    .roundRating(r.getRoundRating())
                    .roundCleared(r.getRoundCleared())
                    .roundVerdict(Boolean.TRUE.equals(r.getRoundCleared())
                            ? "✅ Cleared" : "❌ Not Cleared")
                    .roundFeedback(r.getRoundFeedback())
                    .qaDetails(qas)
                    .startedAt(r.getStartedAt())
                    .completedAt(r.getCompletedAt())
                    .build();
        }).collect(Collectors.toList());

        long clearedCount = rounds.stream()
                .filter(r -> Boolean.TRUE.equals(r.getRoundCleared())).count();

        String duration = "N/A";
        if (interview.getStartedAt() != null && interview.getCompletedAt() != null) {
            long mins = Duration.between(interview.getStartedAt(), interview.getCompletedAt()).toMinutes();
            duration = mins + " min(s)";
        }

        String verdict = Boolean.TRUE.equals(interview.getFinalQualified())
                ? "✅ SELECTED" : "❌ NOT SELECTED";

        return ReportResponse.builder()
                .interviewId(interview.getId())
                .candidateName(interview.getCandidateName())
                .topic(interview.getTopic())
                .experienceLevel(interview.getExperienceLevel())
                .finalRating(interview.getFinalRating())
                .finalQualified(interview.getFinalQualified())
                .verdict(verdict)
                .overallFeedback(interview.getOverallFeedback())
                .status(interview.getStatus().name())
                .roundsCleared((int) clearedCount)
                .totalRounds(TOTAL_ROUNDS)
                .passThreshold(passThreshold + " / 10")
                .rounds(roundDetails)
                .startedAt(interview.getStartedAt())
                .completedAt(interview.getCompletedAt())
                .durationMinutes(duration)
                .build();
    }

    // ═════════════════════════════════════════════════════════
    // 5. LIST
    // ═════════════════════════════════════════════════════════
    @Transactional(readOnly = true)
    public List<InterviewSummary> getAllInterviews() {
        return interviewRepository.findAll().stream()
                .map(this::toSummary).collect(Collectors.toList());
    }

    // ═════════════════════════════════════════════════════════
    // PRIVATE HELPERS
    // ═════════════════════════════════════════════════════════

    private QuestionResponse startRound(Interview interview, Interview.RoundType roundType, int roundNumber) {
        int qPerRound = interview.getQuestionsPerRound();

        InterviewRound round = InterviewRound.builder()
                .interview(interview)
                .roundType(roundType)
                .roundNumber(roundNumber)
                .totalQuestions(qPerRound)
                .currentQuestionNumber(1)
                .status(InterviewRound.RoundStatus.IN_PROGRESS)
                .build();
        round = roundRepository.save(round);

        interview.setCurrentRound(roundType);
        interview.setCurrentQuestionNumber(1);
        interviewRepository.save(interview);

        String firstQ = generateQuestion(interview, round, 1, null);
        saveQAPlaceholder(interview, round, 1, firstQ);

        return QuestionResponse.builder()
                .interviewId(interview.getId())
                .roundId(round.getId())
                .roundType(roundType.name())
                .roundLabel(roundType.label)
                .roundFocus(roundType.focus)
                .roundNumber(roundNumber)
                .totalRounds(TOTAL_ROUNDS)
                .questionNumber(1)
                .totalQuestionsInRound(qPerRound)
                .question(firstQ)
                .status("IN_PROGRESS")
                .isLastQuestion(qPerRound == 1)
                .build();
    }

    private AnswerResponse finishRound(Interview interview, InterviewRound round,
                                        String lastFeedback, double lastScore) {
        List<InterviewQA> allQAs = qaRepository.findByRoundIdOrderByQuestionNumber(round.getId());

        double avg = allQAs.stream()
                .filter(qa -> qa.getQuestionScore() != null)
                .mapToDouble(InterviewQA::getQuestionScore)
                .average().orElse(0.0);
        double roundRating = Math.round(avg * 10.0) / 10.0;
        boolean cleared    = roundRating >= passThreshold;

        String roundFeedback = generateRoundFeedback(interview, round, allQAs, roundRating, cleared);

        round.setRoundRating(roundRating);
        round.setRoundCleared(cleared);
        round.setRoundFeedback(roundFeedback);
        round.setStatus(cleared ? InterviewRound.RoundStatus.CLEARED : InterviewRound.RoundStatus.FAILED);
        round.setCompletedAt(LocalDateTime.now());
        roundRepository.save(round);

        if (!cleared) {
            // ── Round failed → end interview ──────────────────
            finaliseInterview(interview, false);
            return AnswerResponse.builder()
                    .interviewId(interview.getId())
                    .roundId(round.getId())
                    .questionNumber(round.getTotalQuestions())
                    .totalQuestionsInRound(round.getTotalQuestions())
                    .feedback(lastFeedback)
                    .score(lastScore)
                    .roundRating(roundRating)
                    .roundCleared(false)
                    .roundVerdict("❌ Round Not Cleared — Interview Ended")
                    .roundFeedback(roundFeedback)
                    .nextAction("INTERVIEW_COMPLETE")
                    .nextRoundLabel(null)
                    .build();
        }

        Interview.RoundType nextRoundType = round.getRoundType().next();

        if (nextRoundType == null) {
            // ── All rounds cleared → finalise ────────────────
            finaliseInterview(interview, true);
            return AnswerResponse.builder()
                    .interviewId(interview.getId())
                    .roundId(round.getId())
                    .questionNumber(round.getTotalQuestions())
                    .totalQuestionsInRound(round.getTotalQuestions())
                    .feedback(lastFeedback)
                    .score(lastScore)
                    .roundRating(roundRating)
                    .roundCleared(true)
                    .roundVerdict("✅ All Rounds Cleared!")
                    .roundFeedback(roundFeedback)
                    .nextAction("INTERVIEW_COMPLETE")
                    .nextRoundLabel(null)
                    .build();
        }

        // ── Round cleared → next round available ─────────────
        return AnswerResponse.builder()
                .interviewId(interview.getId())
                .roundId(round.getId())
                .questionNumber(round.getTotalQuestions())
                .totalQuestionsInRound(round.getTotalQuestions())
                .feedback(lastFeedback)
                .score(lastScore)
                .roundRating(roundRating)
                .roundCleared(true)
                .roundVerdict("✅ Round Cleared!")
                .roundFeedback(roundFeedback)
                .nextAction("ROUND_RESULT")
                .nextRoundLabel(nextRoundType.label)
                .nextRoundFocus(nextRoundType.focus)
                .build();
    }

    private void finaliseInterview(Interview interview, boolean allCleared) {
        List<InterviewRound> rounds = roundRepository
                .findByInterviewIdOrderByRoundNumber(interview.getId());

        double avgRating = rounds.stream()
                .filter(r -> r.getRoundRating() != null)
                .mapToDouble(InterviewRound::getRoundRating)
                .average().orElse(0.0);
        double finalRating = Math.round(avgRating * 10.0) / 10.0;

        String overallFeedback = generateOverallFeedback(interview, rounds, finalRating, allCleared);

        interview.setFinalRating(finalRating);
        interview.setFinalQualified(allCleared);
        interview.setOverallFeedback(overallFeedback);
        interview.setStatus(allCleared
                ? Interview.InterviewStatus.COMPLETED
                : Interview.InterviewStatus.ROUND_FAILED);
        interview.setCompletedAt(LocalDateTime.now());
        interviewRepository.save(interview);
    }

    // ── AI: Generate question ────────────────────────────────
    private String generateQuestion(Interview interview, InterviewRound round,
                                     int qNum, String previousQuestion) {
        String prevCtx = previousQuestion != null
                ? "\nPrevious question: " + previousQuestion + "\nDo NOT repeat it."
                : "";

        String prompt = String.format("""
            You are conducting the %s of a %s-level %s interview.
            Round focus: %s
            This is question %d of %d in this round.%s

            Generate exactly ONE concise interview question appropriate for this round and level.
            - Do NOT include numbering, preamble, or explanations.
            - Return ONLY the question text.
            """,
                round.getRoundType().label, interview.getExperienceLevel(),
                interview.getTopic(), round.getRoundType().focus,
                qNum, round.getTotalQuestions(), prevCtx);

        return callAI(prompt);
    }

    // ── AI: Evaluate answer ──────────────────────────────────
    private String[] evaluateAnswer(Interview interview, InterviewRound round,
                                     String question, String answer) {
        String prompt = String.format("""
            You are evaluating a candidate's answer in the %s of a %s-level %s interview.
            Round focus: %s

            Question: %s
            Candidate's Answer: %s

            Respond in EXACTLY this format (no other text):
            FEEDBACK|||SCORE

            FEEDBACK = 2-3 sentences: what was good, what was missing, how to improve.
            SCORE = decimal 0.0 to 10.0

            Example: Good understanding shown. However, thread-safety implications were missed. Adding concrete examples would strengthen the answer.|||7.5
            """,
                round.getRoundType().label, interview.getExperienceLevel(),
                interview.getTopic(), round.getRoundType().focus,
                question, answer);

        String raw = callAI(prompt);
        String[] parts = raw.split("\\|\\|\\|");
        if (parts.length == 2) {
            try {
                double score = Math.min(10.0, Math.max(0.0, Double.parseDouble(parts[1].trim())));
                return new String[]{parts[0].trim(), String.valueOf(score)};
            } catch (NumberFormatException ignored) {}
        }
        return new String[]{raw, "5.0"};
    }

    // ── AI: Round summary ────────────────────────────────────
    private String generateRoundFeedback(Interview interview, InterviewRound round,
                                          List<InterviewQA> qas, double rating, boolean cleared) {
        StringBuilder sb = new StringBuilder();
        qas.forEach(qa -> sb.append("Q").append(qa.getQuestionNumber())
                .append(": ").append(qa.getQuestion()).append("\n")
                .append("Answer: ").append(qa.getAnswer()).append("\n")
                .append("Score: ").append(qa.getQuestionScore()).append("/10\n\n"));

        String prompt = String.format("""
            Write a 2-3 sentence feedback summary for a candidate's performance in the %s
            of a %s-level %s interview. Rating: %.1f/10. Verdict: %s.

            Q&A:
            %s

            Be direct and specific. No bullet points.
            """,
                round.getRoundType().label, interview.getExperienceLevel(),
                interview.getTopic(), rating, cleared ? "CLEARED" : "FAILED", sb);

        return callAI(prompt);
    }

    // ── AI: Overall summary ──────────────────────────────────
    private String generateOverallFeedback(Interview interview, List<InterviewRound> rounds,
                                            double finalRating, boolean qualified) {
        StringBuilder sb = new StringBuilder();
        rounds.forEach(r -> sb.append(r.getRoundType().label)
                .append(" — Rating: ").append(r.getRoundRating())
                .append("/10 — ").append(Boolean.TRUE.equals(r.getRoundCleared()) ? "CLEARED" : "FAILED")
                .append("\n"));

        String prompt = String.format("""
            Write a 3-4 sentence overall hiring assessment for %s, a %s-level %s candidate.
            Final Rating: %.1f/10. Verdict: %s.

            Round summary:
            %s

            Cover: overall strengths, key gaps, hiring recommendation. No bullet points.
            """,
                interview.getCandidateName(), interview.getExperienceLevel(),
                interview.getTopic(), finalRating, qualified ? "SELECTED" : "NOT SELECTED", sb);

        return callAI(prompt);
    }

    // ── Core AI call ─────────────────────────────────────────
    private String callAI(String promptText) {
        ChatResponse response = chatModel.call(new Prompt(promptText));
        return response.getResult().getOutput().getText().trim();
    }

    private void saveQAPlaceholder(Interview interview, InterviewRound round,
                                    int qNum, String question) {
        qaRepository.save(InterviewQA.builder()
                .interview(interview)
                .round(round)
                .roundType(round.getRoundType())
                .questionNumber(qNum)
                .question(question)
                .build());
    }

    private int getRoundNumber(Interview.RoundType type) {
        return switch (type) {
            case TECHNICAL_ROUND_1 -> 1;
            case TECHNICAL_ROUND_2 -> 2;
            case MANAGERIAL_ROUND  -> 3;
        };
    }

    private Interview getInterviewOrThrow(Long id) {
        return interviewRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Interview not found: " + id));
    }

    private InterviewSummary toSummary(Interview i) {
        List<InterviewRound> rounds = roundRepository.findByInterviewIdOrderByRoundNumber(i.getId());
        long cleared = rounds.stream().filter(r -> Boolean.TRUE.equals(r.getRoundCleared())).count();
        String verdict = i.getFinalQualified() == null ? "IN PROGRESS"
                : (Boolean.TRUE.equals(i.getFinalQualified()) ? "✅ SELECTED" : "❌ NOT SELECTED");
        return InterviewSummary.builder()
                .id(i.getId())
                .candidateName(i.getCandidateName())
                .topic(i.getTopic())
                .experienceLevel(i.getExperienceLevel())
                .status(i.getStatus())
                .currentRound(i.getCurrentRound() != null ? i.getCurrentRound().label : null)
                .finalRating(i.getFinalRating())
                .finalQualified(i.getFinalQualified())
                .verdict(verdict)
                .roundsCleared((int) cleared)
                .startedAt(i.getStartedAt())
                .completedAt(i.getCompletedAt())
                .build();
    }
}
