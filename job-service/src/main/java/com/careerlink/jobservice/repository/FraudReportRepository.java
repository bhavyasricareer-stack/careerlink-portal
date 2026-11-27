package com.careerlink.jobservice.repository;

import com.careerlink.jobservice.model.FraudReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FraudReportRepository extends JpaRepository<FraudReport, Long> {
    List<FraudReport> findByJobIdOrderByCreatedAtDesc(Long jobId);

    boolean existsByJobIdAndReporterEmailIgnoreCase(Long jobId, String reporterEmail);

    long countByJobId(Long jobId);

    List<FraudReport> findAllByOrderByCreatedAtDesc();
}
