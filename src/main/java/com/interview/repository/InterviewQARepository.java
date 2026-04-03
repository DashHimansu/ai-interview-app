package com.interview.repository;

import com.interview.model.InterviewQA;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface InterviewQARepository extends JpaRepository<InterviewQA, Long> {
    List<InterviewQA> findByRoundIdOrderByQuestionNumber(Long roundId);
    List<InterviewQA> findByInterviewIdOrderByRoundTypeAscQuestionNumberAsc(Long interviewId);
}
