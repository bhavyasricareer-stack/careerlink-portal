package com.careerlink.jobservice.controller;

import com.careerlink.jobservice.model.FraudReport;
import com.careerlink.jobservice.model.JobPosting;
import com.careerlink.jobservice.repository.FraudReportRepository;
import com.careerlink.jobservice.repository.JobRepository;
import com.careerlink.jobservice.service.FraudDetectionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

/**
 * REST controller exposing AI-Powered Recruitment Fraud Detection System (AI-RFDS)
 * scanning, explainable fraud inspection, recruiter trust profiling, and fraud reporting.
 */
@RestController
@RequestMapping("/api/fraud")
public class FraudDetectionController {

    private final JobRepository jobRepository;
    private final FraudReportRepository reportRepository;
    private final FraudDetectionService fraudService;

    public FraudDetectionController(
            JobRepository jobRepository,
            FraudReportRepository reportRepository,
            FraudDetectionService fraudService) {
        this.jobRepository = jobRepository;
        this.reportRepository = reportRepository;
        this.fraudService = fraudService;
    }

    /**
     * Real-time AI-RFDS scanner for pre-publish compliance checks or interactive fraud testing.
     */
    @PostMapping("/analyze-posting")
    public Map<String, Object> analyzePosting(
            @RequestHeader(value = "X-User-Email", required = false) String headerEmail,
            @RequestBody Map<String, Object> body) {
        JobPosting probe = new JobPosting();
        probe.setTitle(Objects.toString(body.get("title"), ""));
        probe.setCompany(Objects.toString(body.get("company"), ""));
        probe.setLocation(Objects.toString(body.get("location"), "Remote"));
        probe.setEmploymentType(Objects.toString(body.get("employmentType"), "FULL_TIME"));
        probe.setSalaryRange(Objects.toString(body.get("salaryRange"), ""));
        probe.setExperienceLevel(Objects.toString(body.get("experienceLevel"), "MID"));
        probe.setSkills(Objects.toString(body.get("skills"), ""));
        probe.setDescription(Objects.toString(body.get("description"), ""));

        String recruiterEmail = Objects.toString(body.get("recruiterEmail"), "");
        if (recruiterEmail.isBlank() && headerEmail != null) {
            recruiterEmail = headerEmail;
        }
        probe.setRecruiterEmail(recruiterEmail);

        FraudDetectionService.FraudEvaluation eval = fraudService.previewEvaluation(probe);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("fraudRiskScore", eval.riskScore());
        response.put("fraudRiskLevel", eval.riskLevel());
        response.put("fraudVerdict", eval.verdict());
        response.put("recruiterTrustScore", eval.recruiterTrustScore());
        response.put("recruiterTrustBadge", eval.recruiterTrustBadge());
        response.put("summary", eval.summary());
        response.put("signals", eval.signals());
        return response;
    }

    /**
     * Detailed AI-RFDS report + community fraud reports for a persisted job posting.
     */
    @GetMapping("/jobs/{jobId}")
    public Map<String, Object> getJobFraudReport(@PathVariable Long jobId) {
        JobPosting job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));
        fraudService.hydrateSignals(job);
        List<FraudReport> reports = reportRepository.findByJobIdOrderByCreatedAtDesc(jobId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("jobId", job.getId());
        result.put("title", job.getTitle());
        result.put("company", job.getCompany());
        result.put("recruiterEmail", job.getRecruiterEmail());
        result.put("fraudRiskScore", job.getFraudRiskScore());
        result.put("fraudRiskLevel", job.getFraudRiskLevel());
        result.put("fraudVerdict", job.getFraudVerdict());
        result.put("recruiterTrustScore", job.getRecruiterTrustScore());
        result.put("recruiterTrustBadge", job.getRecruiterTrustBadge());
        result.put("fraudSummary", job.getFraudSummary());
        result.put("signals", job.getFraudSignals());
        result.put("reportCount", reports.size());
        result.put("reports", reports);
        result.put("recruiterProfile", fraudService.buildRecruiterTrustProfile(job.getRecruiterEmail()));
        return result;
    }

    /**
     * Platform-wide AI-RFDS summary: metrics, flagged postings, and recruiter trust directory.
     */
    @GetMapping("/alerts")
    public Map<String, Object> getPlatformFraudAlerts() {
        List<JobPosting> allJobs = fraudService.hydrateSignals(jobRepository.findAllByOrderByCreatedAtDesc());
        List<FraudReport> allReports = reportRepository.findAllByOrderByCreatedAtDesc();

        long authenticCount = allJobs.stream()
                .filter(j -> j.getFraudRiskScore() != null && j.getFraudRiskScore() < 25)
                .count();
        long reviewCount = allJobs.stream()
                .filter(j -> j.getFraudRiskScore() != null && j.getFraudRiskScore() >= 25 && j.getFraudRiskScore() < 50)
                .count();
        long flaggedCount = allJobs.stream()
                .filter(j -> j.getFraudRiskScore() != null && j.getFraudRiskScore() >= 50)
                .count();

        List<JobPosting> flaggedJobs = allJobs.stream()
                .filter(j -> j.getFraudRiskScore() != null && j.getFraudRiskScore() >= 25)
                .sorted(Comparator.comparingInt((JobPosting j) -> j.getFraudRiskScore() != null ? j.getFraudRiskScore() : 0).reversed())
                .toList();

        List<String> recruiterEmails = allJobs.stream()
                .map(JobPosting::getRecruiterEmail)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        List<Map<String, Object>> recruiterProfiles = recruiterEmails.stream()
                .map(fraudService::buildRecruiterTrustProfile)
                .sorted(Comparator.comparingInt(p -> (Integer) p.get("trustScore")))
                .toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("totalScannedJobs", allJobs.size());
        response.put("authenticJobs", authenticCount);
        response.put("reviewRecommendedJobs", reviewCount);
        response.put("highRiskFlaggedJobs", flaggedCount);
        response.put("totalCommunityReports", allReports.size());
        response.put("flaggedPostings", flaggedJobs);
        response.put("recruiterProfiles", recruiterProfiles);
        response.put("recentReports", allReports.stream().limit(10).toList());
        return response;
    }

    @GetMapping("/recruiters/{email}")
    public Map<String, Object> getRecruiterTrust(@PathVariable String email) {
        return fraudService.buildRecruiterTrustProfile(email);
    }

    /**
     * Allows authenticated candidates or reviewers to report a suspicious posting.
     */
    @PostMapping("/jobs/{jobId}/report")
    public ResponseEntity<Map<String, Object>> reportFraud(
            @PathVariable Long jobId,
            @RequestHeader("X-User-Email") String reporterEmail,
            @RequestBody Map<String, String> body) {
        JobPosting job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));

        if (reportRepository.existsByJobIdAndReporterEmailIgnoreCase(jobId, reporterEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already reported this job posting");
        }

        String reason = body.getOrDefault("reason", "SUSPICIOUS_POSTING").trim();
        if (reason.isBlank()) {
            reason = "SUSPICIOUS_POSTING";
        }
        String details = body.getOrDefault("details", "").trim();

        FraudReport report = new FraudReport();
        report.setJobId(jobId);
        report.setReporterEmail(reporterEmail);
        report.setReason(reason);
        report.setDetails(details);
        report.setCreatedAt(Instant.now());
        FraudReport saved = reportRepository.save(report);

        // Re-evaluate all postings for this recruiter with updated report counts
        fraudService.reevaluateRecruiterPostings(job.getRecruiterEmail());
        JobPosting updatedJob = fraudService.hydrateSignals(jobRepository.findById(jobId).orElse(job));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("report", saved);
        result.put("updatedJob", updatedJob);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }
}
