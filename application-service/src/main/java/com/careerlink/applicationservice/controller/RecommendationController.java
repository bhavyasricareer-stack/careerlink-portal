package com.careerlink.applicationservice.controller;

import com.careerlink.applicationservice.service.ExplainableRecommendationService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

/**
 * REST controller for Explainable AI-Based Intelligent Job Recommendation System (EA-JRS):
 * AI Resume Matching, Explainable Feature Attribution, and Skill Gap Analysis.
 */
@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RestTemplate rest;
    private final ExplainableRecommendationService recommendationService;

    public RecommendationController(
            RestTemplate rest,
            ExplainableRecommendationService recommendationService) {
        this.rest = rest;
        this.recommendationService = recommendationService;
    }

    @GetMapping("/jobs")
    public Map<String, Object> recommendForCurrentUser(
            @RequestHeader("X-User-Email") String email,
            @RequestParam(defaultValue = "true") boolean includeFlagged) {
        Map<String, Object> profile = fetchCandidateProfile(email);
        List<Map<String, Object>> jobs = fetchOpenJobs();
        return recommendationService.recommendJobs(profile, jobs, includeFlagged);
    }

    @PostMapping("/analyze-resume")
    public Map<String, Object> analyzeResume(
            @RequestHeader("X-User-Email") String email,
            @RequestBody(required = false) Map<String, Object> customInput) {
        Map<String, Object> profile = new LinkedHashMap<>(fetchCandidateProfile(email));
        if (customInput != null) {
            mergeIfPresent(profile, customInput, "fullName");
            mergeIfPresent(profile, customInput, "headline");
            mergeIfPresent(profile, customInput, "targetRole");
            mergeIfPresent(profile, customInput, "skills");
            mergeIfPresent(profile, customInput, "resumeText");
            mergeIfPresent(profile, customInput, "summary");
            mergeIfPresent(profile, customInput, "location");
            if (customInput.get("experienceYears") != null) {
                profile.put("experienceYears", customInput.get("experienceYears"));
            }
        }
        boolean includeFlagged = customInput == null
                || !Boolean.FALSE.equals(customInput.get("includeFlagged"));

        List<Map<String, Object>> jobs = fetchOpenJobs();
        return recommendationService.recommendJobs(profile, jobs, includeFlagged);
    }

    @PostMapping("/jobs/{jobId}/explain")
    public Map<String, Object> explainJobMatch(
            @PathVariable Long jobId,
            @RequestHeader("X-User-Email") String email,
            @RequestBody(required = false) Map<String, Object> customInput) {
        Map<String, Object> profile = new LinkedHashMap<>(fetchCandidateProfile(email));
        if (customInput != null) {
            mergeIfPresent(profile, customInput, "skills");
            mergeIfPresent(profile, customInput, "resumeText");
            mergeIfPresent(profile, customInput, "headline");
            mergeIfPresent(profile, customInput, "targetRole");
            mergeIfPresent(profile, customInput, "location");
            if (customInput.get("experienceYears") != null) {
                profile.put("experienceYears", customInput.get("experienceYears"));
            }
        }
        Map<String, Object> job = fetchSingleJob(jobId);
        return recommendationService.scoreSingleJob(profile, job);
    }

    private static void mergeIfPresent(Map<String, Object> target, Map<String, Object> src, String key) {
        Object val = src.get(key);
        if (val != null && !Objects.toString(val, "").isBlank()) {
            target.put(key, val);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> fetchOpenJobs() {
        try {
            List<Map<String, Object>> jobs = rest.getForObject("http://job-service/api/jobs?status=OPEN", List.class);
            return jobs != null ? jobs : Collections.emptyList();
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Job Service is currently unavailable");
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchSingleJob(long jobId) {
        try {
            Map<String, Object> job = rest.getForObject("http://job-service/api/jobs/" + jobId, Map.class);
            if (job == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Job not found");
            }
            return job;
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
}
