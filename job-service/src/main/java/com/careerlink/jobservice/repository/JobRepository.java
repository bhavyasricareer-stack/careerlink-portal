package com.careerlink.jobservice.repository;

import com.careerlink.jobservice.model.JobPosting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobRepository extends JpaRepository<JobPosting, Long> {
    List<JobPosting> findAllByOrderByCreatedAtDesc();

    List<JobPosting> findByRecruiterEmailOrderByCreatedAtDesc(String recruiterEmail);
}
