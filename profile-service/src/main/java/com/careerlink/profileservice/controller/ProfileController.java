package com.careerlink.profileservice.controller;

import com.careerlink.profileservice.model.UserProfile;
import com.careerlink.profileservice.repository.ProfileRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;

/**
 * REST controller managing candidate and recruiter profile records.
 */
@RestController
@RequestMapping("/api/profiles")
public class ProfileController {

    private final ProfileRepository repository;

    public ProfileController(ProfileRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/me")
    public UserProfile getMyProfile(
            @RequestHeader("X-User-Email") String email,
            @RequestHeader(value = "X-User-Role", defaultValue = "JOB_SEEKER") String role) {
        return repository.findByEmailIgnoreCase(email)
                .orElseGet(() -> defaultProfile(email, role));
    }

    @PutMapping("/me")
    public UserProfile upsertMyProfile(
            @RequestHeader("X-User-Email") String email,
            @RequestHeader(value = "X-User-Role", defaultValue = "JOB_SEEKER") String role,
            @Valid @RequestBody UserProfile payload) {
        UserProfile profile = repository.findByEmailIgnoreCase(email)
                .orElseGet(() -> defaultProfile(email, role));

        profile.setEmail(email);
        profile.setRole(role);
        profile.setFullName(safeTrim(payload.getFullName()));
        profile.setHeadline(safeTrim(payload.getHeadline()));
        profile.setPhone(safeTrim(payload.getPhone()));
        profile.setLocation(safeTrim(payload.getLocation()));
        profile.setSkills(safeTrim(payload.getSkills()));
        profile.setExperienceYears(payload.getExperienceYears() != null ? payload.getExperienceYears() : 0);
        profile.setEducation(safeTrim(payload.getEducation()));
        profile.setSummary(safeTrim(payload.getSummary()));
        profile.setResumeUrl(safeTrim(payload.getResumeUrl()));
        profile.setResumeText(safeTrim(payload.getResumeText()));
        profile.setTargetRole(safeTrim(payload.getTargetRole()));
        profile.setCompanyName(safeTrim(payload.getCompanyName()));
        profile.setProfileComplete(!profile.getFullName().isBlank());
        profile.setUpdatedAt(Instant.now());

        return repository.save(profile);
    }

    /**
     * Used by recruiters reviewing applications and by Application Service
     * during inter-service candidate enrichment.
     */
    @GetMapping("/candidate")
    public UserProfile getCandidateProfile(
            @RequestParam String email,
            @RequestHeader(value = "X-User-Email", required = false) String requesterEmail,
            @RequestHeader(value = "X-User-Role", required = false) String requesterRole,
            @RequestHeader(value = "X-Internal-Service", required = false) String internalService) {
        boolean isInternal = "application-service".equals(internalService);
        boolean isRecruiter = "RECRUITER".equals(requesterRole);
        boolean isSelf = requesterEmail != null && requesterEmail.equalsIgnoreCase(email);

        if (!isInternal && !isRecruiter && !isSelf) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorized to access this profile");
        }

        return repository.findByEmailIgnoreCase(email)
                .orElseGet(() -> defaultProfile(email, "JOB_SEEKER"));
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "profile-service");
    }

    private static UserProfile defaultProfile(String email, String role) {
        UserProfile profile = new UserProfile();
        profile.setEmail(email);
        profile.setRole(role);
        profile.setProfileComplete(false);
        profile.setUpdatedAt(Instant.now());
        return profile;
    }

    private static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
