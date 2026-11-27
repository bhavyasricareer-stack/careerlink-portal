package com.careerlink.jobservice.model;

/**
 * Explainable AI-RFDS signal describing a specific detected fraud indicator or trust factor.
 */
public class FraudSignal {
    private String category;
    private String title;
    private String severity; // LOW, MEDIUM, HIGH, CRITICAL
    private int weightPoints;
    private String evidence;
    private String recommendation;

    public FraudSignal() {
    }

    public FraudSignal(String category, String title, String severity, int weightPoints, String evidence, String recommendation) {
        this.category = category;
        this.title = title;
        this.severity = severity;
        this.weightPoints = weightPoints;
        this.evidence = evidence;
        this.recommendation = recommendation;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public int getWeightPoints() {
        return weightPoints;
    }

    public void setWeightPoints(int weightPoints) {
        this.weightPoints = weightPoints;
    }

    public String getEvidence() {
        return evidence;
    }

    public void setEvidence(String evidence) {
        this.evidence = evidence;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(String recommendation) {
        this.recommendation = recommendation;
    }
}
