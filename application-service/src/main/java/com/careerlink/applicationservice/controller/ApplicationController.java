package com.careerlink.applicationservice.controller;

import com.careerlink.applicationservice.model.JobApplication;
import com.careerlink.applicationservice.repository.ApplicationRepository;
import com.careerlink.applicationservice.service.ExplainableRecommendationService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

/**
 * REST controller managing job applications and orchestrating inter-service
 * communication with Job Service and Profile Service via load-balanced RestTemplate.
 */
@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private static final Set<String> VALID_STATUSES = Set.of(
            "SUBMITTED", "UNDER_REVIEW", "SHORTLISTED", "REJECTED", "HIRED"
    );

    private final ApplicationRepository repository;
    private final RestTemplate rest;
    private final ExplainableRecommendationService recommendationService;

    public ApplicationController(
            ApplicationRepository repository,
            RestTemplate rest,
            ExplainableRecommendationService recommendationService) {
        this.repository = repository;
        this.rest = rest;
        this.recommendationService = recommendationService;
    }

    @PostMapping
    public ResponseEntity<JobApplication> apply(
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Role") String role,
            @RequestBody Map<String, Object> body) {
        if (!"JOB_SEEKER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only job seekers can apply for jobs");
        }

        Object rawJobId = body.get("jobId");
        if (!(rawJobId instanceof Number)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid jobId is required");
        }
        long jobId = ((Number) rawJobId).longValue();

        if (repository.existsByJobIdAndCandidateEmailIgnoreCase(jobId, email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already applied to this job");
        }

        Map<String, Object> job = fetchJob(jobId);
        String jobStatus = Objects.toString(job.get("status"), "OPEN");
        if (!"OPEN".equalsIgnoreCase(jobStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This job posting is closed");
        }

        Map<String, Object> profile = fetchCandidateProfile(email);

        JobApplication application = new JobApplication();
        application.setJobId(jobId);
        application.setJobTitle(Objects.toString(job.get("title"), "Untitled Role"));
        application.setCompany(Objects.toString(job.get("company"), "Unknown Company"));
        application.setRecruiterEmail(Objects.toString(job.get("recruiterEmail"), ""));
        application.setCandidateEmail(email);
        application.setCandidateName(Objects.toString(profile.get("fullName"), ""));
        application.setCandidateHeadline(Objects.toString(profile.get("headline"), ""));
        application.setCandidateSkills(Objects.toString(profile.get("skills"), ""));
        application.setResumeUrl(Objects.toString(profile.get("resumeUrl"), ""));
        application.setCoverNote(Objects.toString(body.get("coverNote"), "").trim());
        application.setStatus("SUBMITTED");
        application.setCreatedAt(Instant.now());
        application.setUpdatedAt(Instant.now());

        enrichMatchSnapshot(application, profile, job);

        return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(application));
    }

    @GetMapping("/mine")
    public List<JobApplication> mine(@RequestHeader("X-User-Email") String email) {
        return repository.findByCandidateEmailIgnoreCaseOrderByCreatedAtDesc(email);
    }

    @GetMapping("/recruiter")
    public List<JobApplication> recruiter(
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Role") String role) {
        if (!"RECRUITER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Recruiter access required");
        }

        List<JobApplication> applications = repository.findByRecruiterEmailIgnoreCaseOrderByCreatedAtDesc(email);
        // Enrich with latest candidate profile snapshot if available.
        for (JobApplication app : applications) {
            Map<String, Object> profile = fetchCandidateProfileSafe(app.getCandidateEmail());
            if (!profile.isEmpty()) {
                String fullName = Objects.toString(profile.get("fullName"), "");
                if (!fullName.isBlank()) {
                    app.setCandidateName(fullName);
                }
                String headline = Objects.toString(profile.get("headline"), "");
                if (!headline.isBlank()) {
                    app.setCandidateHeadline(headline);
                }
                String skills = Objects.toString(profile.get("skills"), "");
                if (!skills.isBlank()) {
                    app.setCandidateSkills(skills);
                }
                String resumeUrl = Objects.toString(profile.get("resumeUrl"), "");
                if (!resumeUrl.isBlank()) {
                    app.setResumeUrl(resumeUrl);
                }
            }
        }
        return applications;
    }

    @PatchMapping("/{id}/status")
    public JobApplication updateStatus(
            @PathVariable Long id,
            @RequestHeader("X-User-Email") String email,
            @RequestHeader("X-User-Role") String role,
            @RequestBody Map<String, String> body) {
        if (!"RECRUITER".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Recruiter access required");
        }

        JobApplication application = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found"));

        if (!email.equalsIgnoreCase(application.getRecruiterEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only update applications for your own job postings");
        }

        String status = body.getOrDefault("status", "").trim().toUpperCase(Locale.ROOT);
        if (!VALID_STATUSES.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status");
        }

        application.setStatus(status);
        if (body.containsKey("recruiterNotes")) {
            application.setRecruiterNotes(Objects.toString(body.get("recruiterNotes"), "").trim());
        }
        application.setUpdatedAt(Instant.now());

        return repository.save(application);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "application-service");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchJob(long jobId) {
        try {
            Map<String, Object> job = rest.getForObject("http://job-service/api/jobs/" + jobId, Map.class);
            if (job == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found");
            }
            return job;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found");
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Job Service is currently unavailable");
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchCandidateProfile(String email) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Internal-Service", "application-service");
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            ResponseEntity<Map> response = rest.exchange(
                    "http://profile-service/api/profiles/candidate?email={email}",
                    HttpMethod.GET,
                    entity,
                    Map.class,
                    email
            );
            return response.getBody() != null ? response.getBody() : Collections.emptyMap();
        } catch (Exception ex) {
            return Collections.emptyMap();
        }
    }

    private Map<String, Object> fetchCandidateProfileSafe(String email) {
        return fetchCandidateProfile(email);
    }

    @SuppressWarnings("unchecked")
    private void enrichMatchSnapshot(JobApplication application, Map<String, Object> profile, Map<String, Object> job) {
        try {
            Map<String, Object> match = recommendationService.scoreSingleJob(profile, job);
            application.setMatchScore(((Number) match.getOrDefault("matchScore", 0)).intValue());
            application.setMatchTier(Objects.toString(match.get("matchTier"), ""));

            List<Map<String, Object>> matchedList = (List<Map<String, Object>>) match.getOrDefault("matchedSkills", Collections.emptyList());
            String matchedStr = matchedList.stream()
                    .map(m -> Objects.toString(m.get("skill"), ""))
                    .filter(s -> !s.isBlank())
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");
            application.setMatchedSkills(matchedStr);

            List<Map<String, Object>> missingList = (List<Map<String, Object>>) match.getOrDefault("missingSkills", Collections.emptyList());
            String missingStr = missingList.stream()
                    .map(m -> Objects.toString(m.get("skill"), ""))
                    .filter(s -> !s.isBlank())
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");
            application.setMissingSkills(missingStr);
            application.setMatchSummary(Objects.toString(match.get("humanSummary"), ""));
        } catch (Exception ignored) {
        }
    }
}
