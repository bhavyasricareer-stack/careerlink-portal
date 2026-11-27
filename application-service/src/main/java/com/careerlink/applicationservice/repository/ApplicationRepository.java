package com.careerlink.applicationservice.repository;

import com.careerlink.applicationservice.model.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<JobApplication, Long> {
    boolean existsByJobIdAndCandidateEmailIgnoreCase(Long jobId, String candidateEmail);

    List<JobApplication> findByCandidateEmailIgnoreCaseOrderByCreatedAtDesc(String candidateEmail);

    List<JobApplication> findByRecruiterEmailIgnoreCaseOrderByCreatedAtDesc(String recruiterEmail);
}
