package com.interview.repository;

import com.interview.model.Interview;
import com.interview.model.InterviewRound;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface InterviewRoundRepository extends JpaRepository<InterviewRound, Long> {
    List<InterviewRound> findByInterviewIdOrderByRoundNumber(Long interviewId);
    Optional<InterviewRound> findByInterviewIdAndRoundType(Long interviewId, Interview.RoundType roundType);
    Optional<InterviewRound> findByInterviewIdAndStatus(Long interviewId, InterviewRound.RoundStatus status);
}
