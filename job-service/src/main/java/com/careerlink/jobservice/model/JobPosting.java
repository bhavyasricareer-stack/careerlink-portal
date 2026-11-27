package com.careerlink.jobservice.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistent entity representing a corporate job posting managed by Job Service.
 */
@Entity
@Table(name = "job_postings")
public class JobPosting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Job title is required")
    @Column(nullable = false)
    private String title;

    @NotBlank(message = "Company name is required")
    @Column(nullable = false)
    private String company;

    @NotBlank(message = "Location is required")
    @Column(nullable = false)
    private String location;

    @Column(nullable = false)
    private String employmentType = "FULL_TIME";

    private String salaryRange = "Competitive";

    private String experienceLevel = "MID";

    @Column(length = 1000)
    private String skills = "";

    @NotBlank(message = "Job description is required")
    @Column(nullable = false, length = 4000)
    private String description;

    @Column(nullable = false)
    private String status = "OPEN";

    @Column(nullable = false)
    private String recruiterEmail;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Integer fraudRiskScore = 0;

    private String fraudRiskLevel = "LOW";

    private String fraudVerdict = "AUTHENTIC";

    private Integer recruiterTrustScore = 90;

    private String recruiterTrustBadge = "VERIFIED_CORPORATE";

    @Column(length = 1000)
    private String fraudSummary = "";

    @JsonIgnore
    @Column(length = 4000)
    private String fraudSignalsJson = "[]";

    private Integer reportCount = 0;

    private boolean verified = true;

    @Transient
    private List<FraudSignal> fraudSignals = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getEmploymentType() {
        return employmentType;
    }

    public void setEmploymentType(String employmentType) {
        this.employmentType = employmentType;
    }

    public String getSalaryRange() {
        return salaryRange;
    }

    public void setSalaryRange(String salaryRange) {
        this.salaryRange = salaryRange;
    }

    public String getExperienceLevel() {
        return experienceLevel;
    }

    public void setExperienceLevel(String experienceLevel) {
        this.experienceLevel = experienceLevel;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRecruiterEmail() {
        return recruiterEmail;
    }

    public void setRecruiterEmail(String recruiterEmail) {
        this.recruiterEmail = recruiterEmail;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getFraudRiskScore() {
        return fraudRiskScore;
    }

    public void setFraudRiskScore(Integer fraudRiskScore) {
        this.fraudRiskScore = fraudRiskScore;
    }

    public String getFraudRiskLevel() {
        return fraudRiskLevel;
    }

    public void setFraudRiskLevel(String fraudRiskLevel) {
        this.fraudRiskLevel = fraudRiskLevel;
    }

    public String getFraudVerdict() {
        return fraudVerdict;
    }

    public void setFraudVerdict(String fraudVerdict) {
        this.fraudVerdict = fraudVerdict;
    }

    public Integer getRecruiterTrustScore() {
        return recruiterTrustScore;
    }

    public void setRecruiterTrustScore(Integer recruiterTrustScore) {
        this.recruiterTrustScore = recruiterTrustScore;
    }

    public String getRecruiterTrustBadge() {
        return recruiterTrustBadge;
    }

    public void setRecruiterTrustBadge(String recruiterTrustBadge) {
        this.recruiterTrustBadge = recruiterTrustBadge;
    }

    public String getFraudSummary() {
        return fraudSummary;
    }

    public void setFraudSummary(String fraudSummary) {
        this.fraudSummary = fraudSummary;
    }

    public String getFraudSignalsJson() {
        return fraudSignalsJson;
    }

    public void setFraudSignalsJson(String fraudSignalsJson) {
        this.fraudSignalsJson = fraudSignalsJson;
    }

    public Integer getReportCount() {
        return reportCount;
    }

    public void setReportCount(Integer reportCount) {
        this.reportCount = reportCount;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public List<FraudSignal> getFraudSignals() {
        return fraudSignals;
    }

    public void setFraudSignals(List<FraudSignal> fraudSignals) {
        this.fraudSignals = fraudSignals != null ? fraudSignals : new ArrayList<>();
    }
}
