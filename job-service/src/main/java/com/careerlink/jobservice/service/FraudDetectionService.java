package com.careerlink.jobservice.service;

import com.careerlink.jobservice.model.FraudReport;
import com.careerlink.jobservice.model.FraudSignal;
import com.careerlink.jobservice.model.JobPosting;
import com.careerlink.jobservice.repository.FraudReportRepository;
import com.careerlink.jobservice.repository.JobRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI-Powered Recruitment Fraud Detection System (AI-RFDS) engine.
 * Evaluates job postings and recruiter behavioral patterns using explainable multi-signal scoring.
 */
@Service
public class FraudDetectionService {

    private static final Set<String> FREE_WEBMAIL_DOMAINS = Set.of(
            "gmail.com", "yahoo.com", "hotmail.com", "outlook.com", "live.com",
            "aol.com", "proton.me", "protonmail.com", "icloud.com", "rediffmail.com",
            "mail.ru", "yandex.com", "tempmail.com", "guerrillamail.com"
    );

    private static final List<String> PAYMENT_SOLICITATION_TERMS = List.of(
            "registration fee", "security deposit", "processing fee", "training fee",
            "refundable deposit", "upfront fee", "upfront payment", "pay for laptop",
            "purchase equipment", "starter kit", "wire transfer", "western union",
            "crypto payment", "bitcoin", "usdt", "gift card", "bank account details",
            "routing number", "passport copy", "aadhaar number", "ssn upfront"
    );

    private static final List<String> OFF_PLATFORM_PATTERNS = List.of(
            "whatsapp", "wa.me/", "telegram", "t.me/", "signal app", "dm me",
            "message me on", "text me at", "contact on telegram", "ping on whatsapp"
    );

    private static final List<String> SCAM_PHRASES = List.of(
            "no experience needed", "no experience required", "guaranteed job",
            "guaranteed hire", "no interview", "instant offer", "earn fast",
            "easy money", "daily payout", "weekly cash", "work 1 hour",
            "work 2 hours", "limited slots", "100% legit", "get paid today",
            "instant joining without interview"
    );

    private static final List<String> HIGH_RISK_TITLE_KEYWORDS = List.of(
            "data entry", "package inspector", "envelope stuffing", "payment processor",
            "wire transfer coordinator", "mystery shopper", "crypto coordinator", "ad clicker"
    );

    private static final Pattern EMBEDDED_FREE_EMAIL = Pattern.compile(
            "[a-z0-9._%+-]+@(gmail|yahoo|hotmail|outlook|proton\\.me|protonmail|rediffmail)\\.[a-z]{2,}",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern HOURLY_PAY_PATTERN = Pattern.compile("\\$\\s*(\\d{2,5})\\s*(?:/|\\s*per\\s*)(?:hr|hour)", Pattern.CASE_INSENSITIVE);
    private static final Pattern DAILY_PAY_PATTERN = Pattern.compile("\\$\\s*(\\d{2,5})\\s*(?:/|\\s*per\\s*)?(?:day|daily)", Pattern.CASE_INSENSITIVE);
    private static final Pattern WEEKLY_PAY_PATTERN = Pattern.compile("\\$\\s*([\\d,]{3,7})\\s*(?:/|\\s*per\\s*)(?:wk|week|weekly)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ANNUAL_K_PATTERN = Pattern.compile("\\$\\s*(\\d{2,4})\\s*k", Pattern.CASE_INSENSITIVE);

    private final JobRepository jobRepository;
    private final FraudReportRepository reportRepository;
    private final ObjectMapper objectMapper;

    public FraudDetectionService(
            JobRepository jobRepository,
            FraudReportRepository reportRepository,
            ObjectMapper objectMapper) {
        this.jobRepository = jobRepository;
        this.reportRepository = reportRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Analyzes a job posting (and its recruiter's behavioral history), updates its fraud fields,
     * and returns the enriched job object.
     */
    public JobPosting evaluateAndApply(JobPosting job) {
        List<JobPosting> recruiterHistory = job.getRecruiterEmail() == null || job.getRecruiterEmail().isBlank()
                ? Collections.emptyList()
                : jobRepository.findByRecruiterEmailOrderByCreatedAtDesc(job.getRecruiterEmail());

        long reportCount = job.getId() != null ? reportRepository.countByJobId(job.getId()) : 0L;
        FraudEvaluation eval = evaluate(job, recruiterHistory, (int) reportCount);

        job.setFraudRiskScore(eval.riskScore());
        job.setFraudRiskLevel(eval.riskLevel());
        job.setFraudVerdict(eval.verdict());
        job.setRecruiterTrustScore(eval.recruiterTrustScore());
        job.setRecruiterTrustBadge(eval.recruiterTrustBadge());
        job.setFraudSummary(eval.summary());
        job.setReportCount((int) reportCount);
        job.setVerified(eval.riskScore() < 25 && eval.recruiterTrustScore() >= 75);
        job.setFraudSignals(eval.signals());
        job.setFraudSignalsJson(serializeSignals(eval.signals()));
        return job;
    }

    /**
     * Hydrates transient fraudSignals from persisted JSON for API responses.
     */
    public JobPosting hydrateSignals(JobPosting job) {
        if (job == null) {
            return null;
        }
        if ((job.getFraudSignals() == null || job.getFraudSignals().isEmpty())
                && job.getFraudSignalsJson() != null
                && !job.getFraudSignalsJson().isBlank()) {
            job.setFraudSignals(deserializeSignals(job.getFraudSignalsJson()));
        }
        return job;
    }

    public List<JobPosting> hydrateSignals(List<JobPosting> jobs) {
        jobs.forEach(this::hydrateSignals);
        return jobs;
    }

    /**
     * Performs a stateless or historical AI-RFDS analysis without persisting changes.
     */
    public FraudEvaluation previewEvaluation(JobPosting candidatePosting) {
        List<JobPosting> recruiterHistory = candidatePosting.getRecruiterEmail() == null
                || candidatePosting.getRecruiterEmail().isBlank()
                ? Collections.emptyList()
                : jobRepository.findByRecruiterEmailOrderByCreatedAtDesc(candidatePosting.getRecruiterEmail());
        int reportCount = candidatePosting.getId() != null
                ? (int) reportRepository.countByJobId(candidatePosting.getId())
                : 0;
        return evaluate(candidatePosting, recruiterHistory, reportCount);
    }

    /**
     * Computes recruiter-level trust & behavioral summary across all their postings.
     */
    public Map<String, Object> buildRecruiterTrustProfile(String recruiterEmail) {
        List<JobPosting> postings = jobRepository.findByRecruiterEmailOrderByCreatedAtDesc(recruiterEmail);
        hydrateSignals(postings);

        int totalPostings = postings.size();
        int flaggedPostings = (int) postings.stream()
                .filter(p -> p.getFraudRiskScore() != null && p.getFraudRiskScore() >= 50)
                .count();
        int reviewPostings = (int) postings.stream()
                .filter(p -> p.getFraudRiskScore() != null && p.getFraudRiskScore() >= 25 && p.getFraudRiskScore() < 50)
                .count();
        int totalReports = postings.stream()
                .mapToInt(p -> p.getReportCount() != null ? p.getReportCount() : 0)
                .sum();
        double avgRisk = postings.stream()
                .mapToInt(p -> p.getFraudRiskScore() != null ? p.getFraudRiskScore() : 0)
                .average()
                .orElse(0.0);

        long distinctCompanies = postings.stream()
                .map(JobPosting::getCompany)
                .filter(Objects::nonNull)
                .map(c -> c.trim().toLowerCase(Locale.ROOT))
                .filter(c -> !c.isEmpty())
                .distinct()
                .count();

        String domain = extractDomain(recruiterEmail);
        boolean freeDomain = FREE_WEBMAIL_DOMAINS.contains(domain);
        int trustScore = computeRecruiterTrustScore(recruiterEmail, postings, totalReports);
        String trustBadge = resolveTrustBadge(trustScore);

        List<String> behavioralNotes = new ArrayList<>();
        if (freeDomain) {
            behavioralNotes.add("Unverified consumer email domain (" + domain + ") used instead of corporate domain.");
        } else if (!domain.isEmpty()) {
            behavioralNotes.add("Verified corporate email domain (" + domain + ").");
        }
        if (distinctCompanies >= 3) {
            behavioralNotes.add("Posted jobs under " + distinctCompanies + " distinct company names (shell-company anomaly).");
        }
        if (flaggedPostings > 0) {
            behavioralNotes.add(flaggedPostings + " posting(s) triggered HIGH or CRITICAL fraud alerts.");
        }
        if (totalReports > 0) {
            behavioralNotes.add(totalReports + " candidate community fraud report(s) recorded.");
        }
        if (behavioralNotes.isEmpty()) {
            behavioralNotes.add("Clean posting history with consistent company identity and zero fraud flags.");
        }

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("recruiterEmail", recruiterEmail);
        profile.put("domain", domain);
        profile.put("corporateDomainVerified", !freeDomain && !domain.isEmpty());
        profile.put("trustScore", trustScore);
        profile.put("trustBadge", trustBadge);
        profile.put("totalPostings", totalPostings);
        profile.put("flaggedPostings", flaggedPostings);
        profile.put("reviewPostings", reviewPostings);
        profile.put("totalReports", totalReports);
        profile.put("distinctCompanies", distinctCompanies);
        profile.put("averageJobRiskScore", Math.round(avgRisk * 10.0) / 10.0);
        profile.put("behavioralNotes", behavioralNotes);
        return profile;
    }

    /**
     * Re-evaluates all postings owned by a recruiter (used after new reports or new postings).
     */
    public void reevaluateRecruiterPostings(String recruiterEmail) {
        if (recruiterEmail == null || recruiterEmail.isBlank()) {
            return;
        }
        List<JobPosting> postings = jobRepository.findByRecruiterEmailOrderByCreatedAtDesc(recruiterEmail);
        for (JobPosting posting : postings) {
            evaluateAndApply(posting);
        }
        jobRepository.saveAll(postings);
    }

    private FraudEvaluation evaluate(JobPosting job, List<JobPosting> recruiterHistory, int reportCount) {
        String title = safeString(job.getTitle());
        String company = safeString(job.getCompany());
        String description = safeString(job.getDescription());
        String skills = safeString(job.getSkills());
        String salaryRange = safeString(job.getSalaryRange());
        String expLevel = safeString(job.getExperienceLevel()).toUpperCase(Locale.ROOT);
        String recruiterEmail = safeString(job.getRecruiterEmail()).toLowerCase(Locale.ROOT);

        String combinedLower = (title + " " + company + " " + description + " " + salaryRange + " " + skills)
                .toLowerCase(Locale.ROOT);

        List<FraudSignal> signals = new ArrayList<>();
        int riskScore = 0;

        // 1. Payment / financial solicitation
        List<String> paymentHits = findHits(combinedLower, PAYMENT_SOLICITATION_TERMS);
        if (!paymentHits.isEmpty()) {
            int pts = Math.min(45, 35 + (paymentHits.size() - 1) * 5);
            riskScore += pts;
            signals.add(new FraudSignal(
                    "PAYMENT_SOLICITATION",
                    "Upfront Fee or Sensitive Financial Request",
                    "CRITICAL",
                    pts,
                    "Matched high-risk terms: " + String.join(", ", paymentHits),
                    "Legitimate employers never charge registration, training, or equipment fees or request bank/ID credentials upfront."
            ));
        }

        // 2. Off-platform / phishing contact channels
        List<String> offPlatformHits = new ArrayList<>(findHits(combinedLower, OFF_PLATFORM_PATTERNS));
        Matcher freeEmailMatcher = EMBEDDED_FREE_EMAIL.matcher(description);
        while (freeEmailMatcher.find()) {
            offPlatformHits.add("embedded free email (" + freeEmailMatcher.group() + ")");
        }
        if (!offPlatformHits.isEmpty()) {
            int pts = Math.min(28, 18 + (offPlatformHits.size() - 1) * 5);
            riskScore += pts;
            signals.add(new FraudSignal(
                    "OFF_PLATFORM_CONTACT",
                    "Off-Platform Messaging or Personal Contact Funnel",
                    "HIGH",
                    pts,
                    "Detected channel diversion: " + String.join(", ", offPlatformHits),
                    "Keep all candidate screening inside verified portal workflows; avoid WhatsApp/Telegram interviews."
            ));
        }

        // 3. Scam linguistic patterns & aggressive urgency
        List<String> scamHits = findHits(combinedLower, SCAM_PHRASES);
        double upperRatio = computeUppercaseRatio(title + " " + description);
        boolean excessiveBang = description.contains("!!!") || title.contains("!!");
        if (!scamHits.isEmpty() || upperRatio > 0.30 || excessiveBang) {
            int pts = Math.min(24, (scamHits.isEmpty() ? 0 : 14 + (scamHits.size() - 1) * 4) + (upperRatio > 0.30 ? 6 : 0) + (excessiveBang ? 4 : 0));
            riskScore += pts;
            List<String> evidenceParts = new ArrayList<>();
            if (!scamHits.isEmpty()) {
                evidenceParts.add("phrases [" + String.join(", ", scamHits) + "]");
            }
            if (upperRatio > 0.30) {
                evidenceParts.add(Math.round(upperRatio * 100) + "% ALL-CAPS text");
            }
            if (excessiveBang) {
                evidenceParts.add("excessive urgency punctuation");
            }
            signals.add(new FraudSignal(
                    "SCAM_LANGUAGE_PATTERN",
                    "Deceptive Urgency or Guaranteed-Hire Phrasing",
                    pts >= 18 ? "HIGH" : "MEDIUM",
                    pts,
                    "Triggered by " + String.join("; ", evidenceParts),
                    "Rewrite using objective role responsibilities, interview stages, and realistic qualification criteria."
            ));
        }

        // 4. Compensation vs seniority anomaly
        String anomalyEvidence = detectCompensationAnomaly(salaryRange + " " + description, expLevel, title);
        if (anomalyEvidence != null) {
            int pts = 20;
            riskScore += pts;
            signals.add(new FraudSignal(
                    "COMPENSATION_ANOMALY",
                    "Unrealistic Compensation vs Role/Experience Level",
                    "HIGH",
                    pts,
                    anomalyEvidence,
                    "Ensure compensation aligns with market bands for " + (expLevel.isEmpty() ? "the stated" : expLevel) + " experience."
            ));
        }

        // 5. Recruiter email domain & identity verification
        String domain = extractDomain(recruiterEmail);
        if (FREE_WEBMAIL_DOMAINS.contains(domain)) {
            int pts = 18;
            riskScore += pts;
            signals.add(new FraudSignal(
                    "DOMAIN_RISK",
                    "Unverified Consumer Webmail Recruiter Account",
                    "MEDIUM",
                    pts,
                    "Recruiter uses consumer domain '" + domain + "' instead of an official corporate domain for '" + company + "'.",
                    "Require corporate domain verification or HR identity validation before trusting this listing."
            ));
        }

        // 6. Content quality & role/skill coherence
        List<String> titleRiskHits = findHits(title.toLowerCase(Locale.ROOT), HIGH_RISK_TITLE_KEYWORDS);
        boolean sparseDescription = description.length() < 55;
        boolean noSkills = skills.isBlank();
        if (!titleRiskHits.isEmpty() && (noSkills || sparseDescription)) {
            int pts = 14;
            riskScore += pts;
            signals.add(new FraudSignal(
                    "CONTENT_QUALITY",
                    "High-Risk Generic Role with Sparse Technical Criteria",
                    "MEDIUM",
                    pts,
                    "Title matches frequent scam category (" + String.join(", ", titleRiskHits) + ") with minimal skills/details.",
                    "Provide specific domain tools, team structure, and verifiable job scope."
            ));
        } else if (sparseDescription && noSkills) {
            int pts = 10;
            riskScore += pts;
            signals.add(new FraudSignal(
                    "CONTENT_QUALITY",
                    "Incomplete Job Specification",
                    "LOW",
                    pts,
                    "Description is under 55 characters and lists zero required skills.",
                    "Add clear responsibilities and technical/role requirements to improve transparency."
            ));
        }

        // 7. Recruiter behavioral anomaly & community reports
        long distinctCompanies = recruiterHistory.stream()
                .map(JobPosting::getCompany)
                .filter(Objects::nonNull)
                .map(c -> c.trim().toLowerCase(Locale.ROOT))
                .filter(c -> !c.isEmpty())
                .distinct()
                .count();
        if (distinctCompanies >= 3 && FREE_WEBMAIL_DOMAINS.contains(domain)) {
            int pts = 15;
            riskScore += pts;
            signals.add(new FraudSignal(
                    "RECRUITER_BEHAVIOR",
                    "Multi-Company Shell Posting Behavior",
                    "HIGH",
                    pts,
                    "Recruiter posted under " + distinctCompanies + " different company names from a single free email.",
                    "Flag recruiter account for multi-brand impersonation audit."
            ));
        }

        if (reportCount > 0) {
            int pts = Math.min(25, reportCount * 10);
            riskScore += pts;
            signals.add(new FraudSignal(
                    "COMMUNITY_REPORTS",
                    "Candidate Fraud Reports Received",
                    reportCount >= 2 ? "CRITICAL" : "HIGH",
                    pts,
                    reportCount + " candidate(s) reported this job posting as suspicious.",
                    "Review submitted community fraud reports immediately."
            ));
        }

        int clampedRisk = Math.min(100, Math.max(0, riskScore));
        String riskLevel = resolveRiskLevel(clampedRisk);
        String verdict = resolveVerdict(clampedRisk);

        int recruiterTrust = computeRecruiterTrustScore(recruiterEmail, recruiterHistory, reportCount);
        // If current unsaved job itself is high risk, factor it into preview trust score too
        if (job.getId() == null && clampedRisk >= 50) {
            recruiterTrust = Math.max(10, recruiterTrust - 18);
        }
        String trustBadge = resolveTrustBadge(recruiterTrust);

        String summary = buildSummary(clampedRisk, riskLevel, signals, recruiterTrust);
        return new FraudEvaluation(clampedRisk, riskLevel, verdict, recruiterTrust, trustBadge, signals, summary);
    }

    private int computeRecruiterTrustScore(String recruiterEmail, List<JobPosting> postings, int additionalReports) {
        String domain = extractDomain(recruiterEmail);
        boolean freeDomain = FREE_WEBMAIL_DOMAINS.contains(domain);
        int score = freeDomain ? 62 : 95;

        int highRiskCount = (int) postings.stream()
                .filter(p -> p.getFraudRiskScore() != null && p.getFraudRiskScore() >= 50)
                .count();
        int medRiskCount = (int) postings.stream()
                .filter(p -> p.getFraudRiskScore() != null && p.getFraudRiskScore() >= 25 && p.getFraudRiskScore() < 50)
                .count();
        int reportSum = postings.stream()
                .mapToInt(p -> p.getReportCount() != null ? p.getReportCount() : 0)
                .sum();
        int effectiveReports = Math.max(reportSum, additionalReports);

        long distinctCompanies = postings.stream()
                .map(JobPosting::getCompany)
                .filter(Objects::nonNull)
                .map(c -> c.trim().toLowerCase(Locale.ROOT))
                .filter(c -> !c.isEmpty())
                .distinct()
                .count();

        score -= highRiskCount * 15;
        score -= medRiskCount * 5;
        score -= Math.min(25, effectiveReports * 8);
        if (freeDomain && distinctCompanies >= 3) {
            score -= 15;
        }
        return Math.max(5, Math.min(100, score));
    }

    private static String detectCompensationAnomaly(String text, String expLevel, String title) {
        Matcher hourly = HOURLY_PAY_PATTERN.matcher(text);
        if (hourly.find()) {
            int rate = parseIntSafe(hourly.group(1));
            if (rate >= 90 && ("ENTRY".equals(expLevel) || "INTERNSHIP".equals(expLevel)
                    || containsAny(title.toLowerCase(Locale.ROOT), HIGH_RISK_TITLE_KEYWORDS))) {
                return "Promises $" + rate + "/hr for an entry-level or generic role.";
            }
        }
        Matcher daily = DAILY_PAY_PATTERN.matcher(text);
        if (daily.find()) {
            int rate = parseIntSafe(daily.group(1));
            if (rate >= 400) {
                return "Promises $" + rate + "/day payout, a common recruitment scam lure.";
            }
        }
        Matcher weekly = WEEKLY_PAY_PATTERN.matcher(text);
        if (weekly.find()) {
            int rate = parseIntSafe(weekly.group(1).replace(",", ""));
            if (rate >= 3000 && !"LEAD".equals(expLevel) && !"SENIOR".equals(expLevel)) {
                return "Promises $" + rate + "/week without senior/lead technical prerequisites.";
            }
        }
        Matcher annualK = ANNUAL_K_PATTERN.matcher(text);
        int maxK = 0;
        while (annualK.find()) {
            maxK = Math.max(maxK, parseIntSafe(annualK.group(1)));
        }
        if (maxK >= 150 && ("ENTRY".equals(expLevel) || "INTERNSHIP".equals(expLevel))) {
            return "Lists $" + maxK + "k annual compensation for an " + expLevel + " role.";
        }
        return null;
    }

    private static String buildSummary(int riskScore, String riskLevel, List<FraudSignal> signals, int trustScore) {
        if (signals.isEmpty()) {
            return "Verified authentic posting (Risk " + riskScore + "/100, Recruiter Trust " + trustScore + "/100). No fraudulent patterns detected.";
        }
        String topSignal = signals.get(0).getTitle();
        return riskLevel + " fraud risk (" + riskScore + "/100, Recruiter Trust " + trustScore + "/100): "
                + signals.size() + " risk signal(s) detected, led by '" + topSignal + "'.";
    }

    private static String resolveRiskLevel(int score) {
        if (score >= 75) return "CRITICAL";
        if (score >= 50) return "HIGH";
        if (score >= 25) return "MEDIUM";
        return "LOW";
    }

    private static String resolveVerdict(int score) {
        if (score >= 75) return "LIKELY_FRAUD";
        if (score >= 50) return "SUSPICIOUS";
        if (score >= 25) return "REVIEW_RECOMMENDED";
        return "AUTHENTIC";
    }

    private static String resolveTrustBadge(int trustScore) {
        if (trustScore >= 85) return "VERIFIED_CORPORATE";
        if (trustScore >= 65) return "STANDARD";
        if (trustScore >= 40) return "UNVERIFIED_CAUTION";
        return "HIGH_RISK_FLAGGED";
    }

    private String serializeSignals(List<FraudSignal> signals) {
        try {
            return objectMapper.writeValueAsString(signals);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<FraudSignal> deserializeSignals(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private static List<String> findHits(String haystack, List<String> needles) {
        List<String> hits = new ArrayList<>();
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                hits.add(needle);
            }
        }
        return hits;
    }

    private static boolean containsAny(String haystack, List<String> needles) {
        return needles.stream().anyMatch(haystack::contains);
    }

    private static double computeUppercaseRatio(String text) {
        int letters = 0;
        int upper = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isLetter(c)) {
                letters++;
                if (Character.isUpperCase(c)) {
                    upper++;
                }
            }
        }
        return letters < 20 ? 0.0 : (double) upper / letters;
    }

    private static String extractDomain(String email) {
        if (email == null || !email.contains("@")) {
            return "";
        }
        return email.substring(email.indexOf('@') + 1).trim().toLowerCase(Locale.ROOT);
    }

    private static int parseIntSafe(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static String safeString(String val) {
        return val == null ? "" : val.trim();
    }

    public record FraudEvaluation(
            int riskScore,
            String riskLevel,
            String verdict,
            int recruiterTrustScore,
            String recruiterTrustBadge,
            List<FraudSignal> signals,
            String summary
    ) {}
}
