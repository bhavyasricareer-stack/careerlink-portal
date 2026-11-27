package com.careerlink.jobservice.controller;

import com.careerlink.jobservice.model.JobPosting;
import com.careerlink.jobservice.repository.JobRepository;
import com.careerlink.jobservice.service.FraudDetectionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * REST controller for managing and searching job postings.
 */
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private static final Set<String> VALID_STATUSES = Set.of("OPEN", "CLOSED");
    private static final Set<String> VALID_TYPES = Set.of("FULL_TIME", "PART_TIME", "CONTRACT", "INTERNSHIP", "REMOTE");

    private final JobRepository repository;
    private final FraudDetectionService fraudDetectionService;

    public JobController(JobRepository repository, FraudDetectionService fraudDetectionService) {
        this.repository = repository;
        this.fraudDetectionService = fraudDetectionService;
    }

    @GetMapping
    public List<JobPosting> listJobs(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String employmentType,
            @RequestParam(required = false) String status) {
        String query = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String loc = location == null ? "" : location.trim().toLowerCase(Locale.ROOT);
        String type = employmentType == null ? "" : employmentType.trim().toUpperCase(Locale.ROOT);
        String st = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);

        return fraudDetectionService.hydrateSignals(repository.findAllByOrderByCreatedAtDesc().stream()
                .filter(job -> query.isEmpty() || containsIgnoreCase(job.getTitle(), query)
                        || containsIgnoreCase(job.getCompany(), query)
                        || containsIgnoreCase(job.getSkills(), query)
                        || containsIgnoreCase(job.getDescription(), query))
                .filter(job -> loc.isEmpty() || containsIgnoreCase(job.getLocation(), loc))
                .filter(job -> type.isEmpty() || type.equalsIgnoreCase(job.getEmploymentType()))
                .filter(job -> st.isEmpty() || st.equalsIgnoreCase(job.getStatus()))
                .toList());
    }

    @GetMapping("/mine")
    public List<JobPosting> myJobs(
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Role") String role) {
        requireRecruiter(role);
        return fraudDetectionService.hydrateSignals(repository.findByRecruiterEmailOrderByCreatedAtDesc(email));
    }

    @GetMapping("/{id}")
    public JobPosting getJob(@PathVariable Long id) {
        JobPosting job = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));
        return fraudDetectionService.hydrateSignals(job);
    }

    @PostMapping
    public ResponseEntity<JobPosting> createJob(
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody JobPosting request) {
        requireRecruiter(role);

        JobPosting job = new JobPosting();
        job.setTitle(request.getTitle().trim());
        job.setCompany(request.getCompany().trim());
        job.setLocation(request.getLocation().trim());
        job.setEmploymentType(normalizeEmploymentType(request.getEmploymentType()));
        job.setSalaryRange(blankToDefault(request.getSalaryRange(), "Competitive"));
        job.setExperienceLevel(blankToDefault(request.getExperienceLevel(), "MID").toUpperCase(Locale.ROOT));
        job.setSkills(request.getSkills() == null ? "" : request.getSkills().trim());
        job.setDescription(request.getDescription().trim());
        job.setStatus("OPEN");
        job.setRecruiterEmail(email);
        job.setCreatedAt(Instant.now());

        fraudDetectionService.evaluateAndApply(job);
        JobPosting saved = repository.save(job);
        fraudDetectionService.reevaluateRecruiterPostings(email);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(fraudDetectionService.hydrateSignals(repository.findById(saved.getId()).orElse(saved)));
    }

    @PutMapping("/{id}")
    public JobPosting updateJob(
            @PathVariable Long id,
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody JobPosting request) {
        requireRecruiter(role);
        JobPosting existing = findOwnedJob(id, email);

        existing.setTitle(request.getTitle().trim());
        existing.setCompany(request.getCompany().trim());
        existing.setLocation(request.getLocation().trim());
        existing.setEmploymentType(normalizeEmploymentType(request.getEmploymentType()));
        existing.setSalaryRange(blankToDefault(request.getSalaryRange(), "Competitive"));
        existing.setExperienceLevel(blankToDefault(request.getExperienceLevel(), "MID").toUpperCase(Locale.ROOT));
        existing.setSkills(request.getSkills() == null ? "" : request.getSkills().trim());
        existing.setDescription(request.getDescription().trim());
        if (request.getStatus() != null && VALID_STATUSES.contains(request.getStatus().toUpperCase(Locale.ROOT))) {
            existing.setStatus(request.getStatus().toUpperCase(Locale.ROOT));
        }

        fraudDetectionService.evaluateAndApply(existing);
        return fraudDetectionService.hydrateSignals(repository.save(existing));
    }

    @PatchMapping("/{id}/status")
    public JobPosting updateStatus(
            @PathVariable Long id,
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Role") String role,
            @RequestBody Map<String, String> body) {
        requireRecruiter(role);
        JobPosting existing = findOwnedJob(id, email);

        String nextStatus = body.getOrDefault("status", "").trim().toUpperCase(Locale.ROOT);
        if (!VALID_STATUSES.contains(nextStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be OPEN or CLOSED");
        }
        existing.setStatus(nextStatus);
        return repository.save(existing);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteJob(
            @PathVariable Long id,
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Role") String role) {
        requireRecruiter(role);
        JobPosting existing = findOwnedJob(id, email);
        repository.delete(existing);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "job-service");
    }

    private JobPosting findOwnedJob(Long id, String email) {
        JobPosting job = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found"));
        if (!email.equalsIgnoreCase(job.getRecruiterEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only modify your own job postings");
        }
        return job;
    }

    private static void requireRecruiter(String role) {
        if (!"RECRUITER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Recruiter access required");
        }
    }

    private static String normalizeEmploymentType(String type) {
        if (type == null || type.isBlank()) {
            return "FULL_TIME";
        }
        String normalized = type.trim().toUpperCase(Locale.ROOT);
        if (!VALID_TYPES.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid employment type");
        }
        return normalized;
    }

    private static String blankToDefault(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    private static boolean containsIgnoreCase(String source, String needleLower) {
        return source != null && source.toLowerCase(Locale.ROOT).contains(needleLower);
    }
}
