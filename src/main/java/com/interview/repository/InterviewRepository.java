package com.interview.repository;

import com.interview.model.Interview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface InterviewRepository extends JpaRepository<Interview, Long> {
    List<Interview> findByCandidateNameIgnoreCase(String candidateName);

    @Query("SELECT i FROM Interview i WHERE i.status = 'COMPLETED' ORDER BY i.completedAt DESC")
    List<Interview> findAllCompleted();
}
