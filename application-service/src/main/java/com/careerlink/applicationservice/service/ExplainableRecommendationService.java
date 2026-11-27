package com.careerlink.applicationservice.service;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Explainable AI-Based Intelligent Job Recommendation System (EA-JRS).
 * Performs AI resume skill extraction, TF-IDF semantic similarity scoring,
 * multi-factor explainable feature attribution, and actionable skill gap analysis.
 */
@Service
public class ExplainableRecommendationService {

    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "and", "are", "as", "at", "be", "by", "for", "from", "has", "have",
            "in", "into", "is", "it", "of", "on", "or", "our", "that", "the", "their",
            "this", "to", "with", "we", "you", "your", "using", "across", "build", "design"
    );

    private static final Map<String, String> SKILL_SYNONYMS = Map.ofEntries(
            Map.entry("java 17", "java"),
            Map.entry("java 21", "java"),
            Map.entry("core java", "java"),
            Map.entry("springboot", "spring boot"),
            Map.entry("spring-boot", "spring boot"),
            Map.entry("springcloud", "spring cloud"),
            Map.entry("reactjs", "react"),
            Map.entry("react.js", "react"),
            Map.entry("react 18", "react"),
            Map.entry("js", "javascript"),
            Map.entry("ts", "typescript"),
            Map.entry("postgres", "postgresql"),
            Map.entry("k8s", "kubernetes"),
            Map.entry("cicd", "ci/cd"),
            Map.entry("github actions", "ci/cd"),
            Map.entry("jenkins", "ci/cd"),
            Map.entry("rest", "rest apis"),
            Map.entry("restful", "rest apis"),
            Map.entry("rest api", "rest apis"),
            Map.entry("ml", "machine learning"),
            Map.entry("sklearn", "scikit-learn"),
            Map.entry("spark", "apache spark"),
            Map.entry("tailwind", "css"),
            Map.entry("microservices architecture", "microservices")
    );

    private static final Map<String, Set<String>> RELATED_SKILL_FAMILIES = Map.ofEntries(
            Map.entry("spring boot", Set.of("java", "spring cloud", "microservices", "rest apis")),
            Map.entry("spring cloud", Set.of("spring boot", "eureka", "microservices", "docker")),
            Map.entry("eureka", Set.of("spring cloud", "microservices")),
            Map.entry("microservices", Set.of("spring boot", "spring cloud", "docker", "rest apis")),
            Map.entry("postgresql", Set.of("sql", "database")),
            Map.entry("sql", Set.of("postgresql")),
            Map.entry("typescript", Set.of("javascript", "react")),
            Map.entry("javascript", Set.of("typescript", "react", "vite")),
            Map.entry("react", Set.of("javascript", "typescript", "vite", "css")),
            Map.entry("kubernetes", Set.of("docker", "terraform", "linux", "ci/cd")),
            Map.entry("docker", Set.of("kubernetes", "ci/cd", "linux")),
            Map.entry("terraform", Set.of("aws", "kubernetes", "ci/cd")),
            Map.entry("prometheus", Set.of("grafana", "kubernetes", "linux")),
            Map.entry("grafana", Set.of("prometheus", "kubernetes")),
            Map.entry("pytorch", Set.of("python", "nlp", "machine learning", "mlops")),
            Map.entry("nlp", Set.of("python", "pytorch", "scikit-learn", "machine learning")),
            Map.entry("scikit-learn", Set.of("python", "machine learning", "nlp")),
            Map.entry("fastapi", Set.of("python", "rest apis", "docker")),
            Map.entry("mlops", Set.of("docker", "kubernetes", "python", "ci/cd")),
            Map.entry("playwright", Set.of("selenium", "jest", "ci/cd")),
            Map.entry("junit", Set.of("java", "spring boot")),
            Map.entry("jwt", Set.of("oauth2", "appsec", "spring boot")),
            Map.entry("oauth2", Set.of("jwt", "appsec"))
    );

    private static final List<String> KNOWN_SKILLS_VOCAB = List.of(
            "java", "spring boot", "spring cloud", "eureka", "microservices", "react", "vite",
            "javascript", "typescript", "css", "accessibility", "jest", "selenium", "playwright",
            "junit", "docker", "kubernetes", "terraform", "ci/cd", "linux", "aws",
            "prometheus", "grafana", "python", "pytorch", "tensorflow", "nlp", "scikit-learn",
            "machine learning", "mlops", "fastapi", "sql", "postgresql", "apache spark",
            "kafka", "rest apis", "jwt", "oauth2", "appsec", "threat modeling", "siem", "git"
    );

    private static final Map<String, String> LEARNING_GUIDE = Map.ofEntries(
            Map.entry("kubernetes", "Practice container orchestration: Deployments, Services, ConfigMaps, and Helm charts (2-3 weeks)."),
            Map.entry("spring cloud", "Build Eureka discovery, Spring Cloud Gateway routing, and LoadBalanced RestTemplate calls (1-2 weeks)."),
            Map.entry("eureka", "Configure Netflix Eureka server/client registration and service health checks (1 week)."),
            Map.entry("terraform", "Automate cloud VPC and cluster provisioning using Terraform modules and remote state (2 weeks)."),
            Map.entry("typescript", "Migrate React components to strict TypeScript interfaces and generic API response types (1-2 weeks)."),
            Map.entry("postgresql", "Master indexing, query plans (EXPLAIN ANALYZE), and Spring Data JPA migrations (1-2 weeks)."),
            Map.entry("pytorch", "Train and evaluate neural text/classification pipelines with PyTorch DataLoaders (2-3 weeks)."),
            Map.entry("nlp", "Implement TF-IDF vectorization, tokenization, and transformer embeddings for ranking tasks (2 weeks)."),
            Map.entry("ci/cd", "Set up automated build, test, and Docker image pipelines with GitHub Actions (1 week)."),
            Map.entry("prometheus", "Instrument Spring/container metrics endpoints and build Grafana SLO alert dashboards (1-2 weeks)."),
            Map.entry("kafka", "Build event-driven producer/consumer topics with idempotent partition handling (2 weeks)."),
            Map.entry("appsec", "Review OWASP Top 10, JWT signature hardening, and API gateway threat modeling (2 weeks).")
    );

    /**
     * Ranks all candidate jobs using explainable multi-factor scoring and TF-IDF corpus weighting.
     */
    public Map<String, Object> recommendJobs(
            Map<String, Object> candidateInput,
            List<Map<String, Object>> jobs,
            boolean includeFlagged) {

        CandidateSnapshot candidate = buildCandidateSnapshot(candidateInput, jobs);
        List<Map<String, Object>> eligibleJobs = jobs.stream()
                .filter(j -> "OPEN".equalsIgnoreCase(Objects.toString(j.get("status"), "OPEN")))
                .filter(j -> includeFlagged || asInt(j.get("fraudRiskScore"), 0) < 50)
                .toList();

        Map<String, Double> idfMap = computeIdf(eligibleJobs, candidate.fullCorpusText());

        List<Map<String, Object>> scoredRecommendations = eligibleJobs.stream()
                .map(job -> scoreSingleJob(candidate, job, idfMap))
                .sorted((a, b) -> {
                    int scoreCmp = Integer.compare((Integer) b.get("matchScore"), (Integer) a.get("matchScore"));
                    if (scoreCmp != 0) return scoreCmp;
                    return Integer.compare(asInt(a.get("fraudRiskScore"), 0), asInt(b.get("fraudRiskScore"), 0));
                })
                .toList();

        int topScore = scoredRecommendations.isEmpty() ? 0 : (Integer) scoredRecommendations.get(0).get("matchScore");
        long strongMatches = scoredRecommendations.stream()
                .filter(r -> (Integer) r.get("matchScore") >= 65)
                .count();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("candidateSummary", Map.of(
                "fullName", candidate.fullName(),
                "headline", candidate.headline(),
                "targetRole", candidate.targetRole(),
                "experienceYears", candidate.experienceYears(),
                "location", candidate.location(),
                "declaredSkills", candidate.declaredSkills(),
                "extractedSkills", candidate.extractedSkills(),
                "combinedSkills", candidate.combinedSkills()
        ));
        response.put("totalEvaluatedJobs", eligibleJobs.size());
        response.put("strongMatchesCount", strongMatches);
        response.put("topMatchScore", topScore);
        response.put("recommendations", scoredRecommendations);
        return response;
    }

    /**
     * Scores a single job against a candidate profile (also used when saving JobApplication snapshots).
     */
    public Map<String, Object> scoreSingleJob(
            Map<String, Object> candidateInput,
            Map<String, Object> job) {
        CandidateSnapshot candidate = buildCandidateSnapshot(candidateInput, List.of(job));
        Map<String, Double> idfMap = computeIdf(List.of(job), candidate.fullCorpusText());
        return scoreSingleJob(candidate, job, idfMap);
    }

    private Map<String, Object> scoreSingleJob(
            CandidateSnapshot candidate,
            Map<String, Object> job,
            Map<String, Double> idfMap) {

        String jobTitle = Objects.toString(job.get("title"), "");
        String jobDesc = Objects.toString(job.get("description"), "");
        String jobLocation = Objects.toString(job.get("location"), "");
        String jobType = Objects.toString(job.get("employmentType"), "FULL_TIME");
        String jobLevel = Objects.toString(job.get("experienceLevel"), "MID").toUpperCase(Locale.ROOT);
        List<String> jobSkills = parseSkills(Objects.toString(job.get("skills"), ""));
        if (jobSkills.isEmpty()) {
            jobSkills = extractSkillsFromText(jobTitle + " " + jobDesc, KNOWN_SKILLS_VOCAB);
        }

        // 1. Skill overlap & gap analysis (45% weight)
        List<Map<String, String>> matchedSkills = new ArrayList<>();
        List<Map<String, Object>> missingSkills = new ArrayList<>();
        Set<String> candidateSet = new LinkedHashSet<>(candidate.combinedSkills());
        Set<String> jobSkillSet = new LinkedHashSet<>(jobSkills);

        double skillCredit = 0.0;
        for (String reqSkill : jobSkills) {
            if (candidateSet.contains(reqSkill)) {
                skillCredit += 1.0;
                String source = candidate.declaredSkills().contains(reqSkill) ? "PROFILE" : "RESUME_EXTRACTED";
                matchedSkills.add(Map.of("skill", formatSkillDisplay(reqSkill), "matchType", "EXACT", "source", source));
            } else {
                String relatedMatch = findRelatedCandidateSkill(reqSkill, candidateSet);
                if (relatedMatch != null) {
                    skillCredit += 0.60;
                    matchedSkills.add(Map.of(
                            "skill", formatSkillDisplay(reqSkill),
                            "matchType", "RELATED (" + formatSkillDisplay(relatedMatch) + ")",
                            "source", "TRANSFERABLE"
                    ));
                } else {
                    missingSkills.add(buildMissingSkillGap(reqSkill, missingSkills.size() < 2 ? "HIGH" : "MEDIUM"));
                }
            }
        }

        List<String> bonusSkills = candidate.combinedSkills().stream()
                .filter(s -> !jobSkillSet.contains(s))
                .limit(6)
                .map(ExplainableRecommendationService::formatSkillDisplay)
                .toList();

        double skillScore = jobSkills.isEmpty() ? 30.0 : (skillCredit / jobSkills.size()) * 100.0;

        // 2. Semantic TF-IDF cosine similarity (25% weight)
        String jobCorpus = jobTitle + " " + String.join(" ", jobSkills) + " " + jobDesc;
        double cosine = computeTfIdfCosine(candidate.fullCorpusText(), jobCorpus, idfMap);
        double semanticScore = Math.min(100.0, cosine * 135.0);

        // 3. Experience alignment (15% weight)
        double expScore = computeExperienceScore(candidate.experienceYears(), jobLevel);

        // 4. Role & domain title affinity (10% weight)
        double roleScore = computeRoleAffinity(candidate.headline() + " " + candidate.targetRole(), jobTitle);

        // 5. Location & work-mode compatibility (5% weight)
        double locationScore = computeLocationCompatibility(candidate.location(), jobLocation, jobType);

        double weightedSkill = skillScore * 0.45;
        double weightedSemantic = semanticScore * 0.25;
        double weightedExp = expScore * 0.15;
        double weightedRole = roleScore * 0.10;
        double weightedLocation = locationScore * 0.05;

        int rawMatch = (int) Math.round(weightedSkill + weightedSemantic + weightedExp + weightedRole + weightedLocation);
        int fraudRisk = asInt(job.get("fraudRiskScore"), 0);
        // Penalize verified high-risk fraud jobs so scam listings do not rank above legitimate roles
        int safetyAdjusted = fraudRisk >= 50 ? Math.max(5, rawMatch - 30) : rawMatch;
        int finalMatch = Math.max(0, Math.min(100, safetyAdjusted));

        String tier = resolveMatchTier(finalMatch, fraudRisk);
        List<Map<String, Object>> factors = List.of(
                factor("Skill Taxonomy Overlap", 45, skillScore, weightedSkill,
                        matchedSkills.size() + " of " + Math.max(1, jobSkills.size()) + " required skills matched; " + missingSkills.size() + " gap(s)."),
                factor("Resume-to-JD Semantic Fit (TF-IDF)", 25, semanticScore, weightedSemantic,
                        "Cosine similarity across resume summary, skills, and job description keywords."),
                factor("Experience Level Alignment", 15, expScore, weightedExp,
                        candidate.experienceYears() + " yr(s) candidate experience vs " + jobLevel + " role expectation."),
                factor("Role & Domain Affinity", 10, roleScore, weightedRole,
                        "Headline/target role alignment with '" + jobTitle + "'."),
                factor("Location & Work-Mode Fit", 5, locationScore, weightedLocation,
                        "Evaluated candidate location against '" + jobLocation + "' (" + jobType + ").")
        );

        String humanSummary = buildHumanSummary(finalMatch, matchedSkills, missingSkills, jobLevel, fraudRisk);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("jobId", job.get("id"));
        result.put("title", jobTitle);
        result.put("company", job.get("company"));
        result.put("location", jobLocation);
        result.put("employmentType", jobType);
        result.put("experienceLevel", jobLevel);
        result.put("salaryRange", job.get("salaryRange"));
        result.put("description", jobDesc);
        result.put("skills", job.get("skills"));
        result.put("fraudRiskScore", fraudRisk);
        result.put("fraudRiskLevel", Objects.toString(job.get("fraudRiskLevel"), "LOW"));
        result.put("fraudVerdict", Objects.toString(job.get("fraudVerdict"), "AUTHENTIC"));
        result.put("recruiterTrustScore", asInt(job.get("recruiterTrustScore"), 90));
        result.put("matchScore", finalMatch);
        result.put("matchTier", tier);
        result.put("matchedSkills", matchedSkills);
        result.put("missingSkills", missingSkills);
        result.put("bonusSkills", bonusSkills);
        result.put("explainabilityFactors", factors);
        result.put("humanSummary", humanSummary);
        return result;
    }

    private CandidateSnapshot buildCandidateSnapshot(
            Map<String, Object> input,
            List<Map<String, Object>> jobs) {
        String fullName = Objects.toString(input.get("fullName"), "Candidate");
        String headline = Objects.toString(input.get("headline"), "");
        String targetRole = Objects.toString(input.get("targetRole"), "");
        String location = Objects.toString(input.get("location"), "");
        String summary = Objects.toString(input.get("summary"), "");
        String resumeText = Objects.toString(input.get("resumeText"), "");
        int expYears = asInt(input.get("experienceYears"), 0);

        List<String> declared = parseSkills(Objects.toString(input.get("skills"), ""));
        Set<String> vocab = new LinkedHashSet<>(KNOWN_SKILLS_VOCAB);
        for (Map<String, Object> job : jobs) {
            vocab.addAll(parseSkills(Objects.toString(job.get("skills"), "")));
        }

        String unstructured = headline + " " + targetRole + " " + summary + " " + resumeText;
        List<String> extracted = extractSkillsFromText(unstructured, new ArrayList<>(vocab)).stream()
                .filter(s -> !declared.contains(s))
                .toList();

        Set<String> combined = new LinkedHashSet<>(declared);
        combined.addAll(extracted);

        String fullCorpusText = String.join(" ",
                headline, targetRole, String.join(" ", combined), summary, resumeText);

        return new CandidateSnapshot(
                fullName, headline, targetRole, location, expYears,
                declared, extracted, new ArrayList<>(combined), fullCorpusText
        );
    }

    private List<String> parseSkills(String rawSkills) {
        if (rawSkills == null || rawSkills.isBlank()) {
            return Collections.emptyList();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String token : rawSkills.split("[,;|\\n]+")) {
            String clean = normalizeSkill(token);
            if (!clean.isEmpty()) {
                normalized.add(clean);
            }
        }
        return new ArrayList<>(normalized);
    }

    private List<String> extractSkillsFromText(String text, List<String> vocab) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }
        String lower = text.toLowerCase(Locale.ROOT);
        Set<String> found = new LinkedHashSet<>();
        for (String skill : vocab) {
            String canonical = normalizeSkill(skill);
            if (canonical.length() < 2) continue;
            Pattern pattern = Pattern.compile("(?<![a-z0-9+#])" + Pattern.quote(canonical) + "(?![a-z0-9+#])");
            if (pattern.matcher(lower).find()) {
                found.add(canonical);
            }
        }
        for (Map.Entry<String, String> entry : SKILL_SYNONYMS.entrySet()) {
            Pattern pattern = Pattern.compile("(?<![a-z0-9+#])" + Pattern.quote(entry.getKey()) + "(?![a-z0-9+#])");
            if (pattern.matcher(lower).find()) {
                found.add(entry.getValue());
            }
        }
        return new ArrayList<>(found);
    }

    private static String normalizeSkill(String raw) {
        if (raw == null) return "";
        String clean = raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return SKILL_SYNONYMS.getOrDefault(clean, clean);
    }

    private static String findRelatedCandidateSkill(String requiredSkill, Set<String> candidateSkills) {
        Set<String> related = RELATED_SKILL_FAMILIES.getOrDefault(requiredSkill, Collections.emptySet());
        for (String cand : candidateSkills) {
            if (related.contains(cand)) {
                return cand;
            }
            Set<String> candRelated = RELATED_SKILL_FAMILIES.getOrDefault(cand, Collections.emptySet());
            if (candRelated.contains(requiredSkill)) {
                return cand;
            }
        }
        return null;
    }

    private static Map<String, Object> buildMissingSkillGap(String skill, String priority) {
        String guide = LEARNING_GUIDE.getOrDefault(skill,
                "Complete a hands-on mini-project and review production best practices for " + formatSkillDisplay(skill) + " (1-2 weeks).");
        int estWeeks = "HIGH".equals(priority) ? 2 : 1;
        Map<String, Object> gap = new LinkedHashMap<>();
        gap.put("skill", formatSkillDisplay(skill));
        gap.put("priority", priority);
        gap.put("estimatedWeeks", estWeeks);
        gap.put("learningSuggestion", guide);
        return gap;
    }

    private static Map<String, Double> computeIdf(List<Map<String, Object>> jobs, String candidateText) {
        List<Set<String>> docs = new ArrayList<>();
        docs.add(new HashSet<>(tokenize(candidateText)));
        for (Map<String, Object> job : jobs) {
            String doc = Objects.toString(job.get("title"), "") + " "
                    + Objects.toString(job.get("skills"), "") + " "
                    + Objects.toString(job.get("description"), "");
            docs.add(new HashSet<>(tokenize(doc)));
        }
        Map<String, Integer> df = new HashMap<>();
        for (Set<String> doc : docs) {
            for (String token : doc) {
                df.merge(token, 1, Integer::sum);
            }
        }
        Map<String, Double> idf = new HashMap<>();
        int n = docs.size();
        for (Map.Entry<String, Integer> e : df.entrySet()) {
            idf.put(e.getKey(), Math.log((n + 1.0) / (e.getValue() + 1.0)) + 1.0);
        }
        return idf;
    }

    private static double computeTfIdfCosine(String textA, String textB, Map<String, Double> idfMap) {
        List<String> tokensA = tokenize(textA);
        List<String> tokensB = tokenize(textB);
        if (tokensA.isEmpty() || tokensB.isEmpty()) {
            return 0.0;
        }
        Map<String, Double> vecA = toTfIdfVector(tokensA, idfMap);
        Map<String, Double> vecB = toTfIdfVector(tokensB, idfMap);

        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (Map.Entry<String, Double> e : vecA.entrySet()) {
            normA += e.getValue() * e.getValue();
            if (vecB.containsKey(e.getKey())) {
                dot += e.getValue() * vecB.get(e.getKey());
            }
        }
        for (double v : vecB.values()) {
            normB += v * v;
        }
        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private static Map<String, Double> toTfIdfVector(List<String> tokens, Map<String, Double> idfMap) {
        Map<String, Integer> counts = new HashMap<>();
        for (String t : tokens) {
            counts.merge(t, 1, Integer::sum);
        }
        Map<String, Double> vec = new HashMap<>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            double tf = 1.0 + Math.log(e.getValue());
            double idf = idfMap.getOrDefault(e.getKey(), 1.0);
            vec.put(e.getKey(), tf * idf);
        }
        return vec;
    }

    private static List<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Collections.emptyList();
        }
        String[] raw = text.toLowerCase(Locale.ROOT).split("[^a-z0-9+#/]+");
        List<String> tokens = new ArrayList<>();
        for (String t : raw) {
            if (t.length() >= 2 && !STOP_WORDS.contains(t)) {
                tokens.add(t);
            }
        }
        return tokens;
    }

    private static double computeExperienceScore(int years, String level) {
        return switch (level) {
            case "ENTRY" -> years <= 2 ? 100.0 : (years <= 4 ? 80.0 : 65.0);
            case "MID" -> (years >= 2 && years <= 5) ? 100.0 : (years == 1 || years == 6 ? 78.0 : 50.0);
            case "SENIOR" -> years >= 5 ? 100.0 : (years >= 3 ? 74.0 : 40.0);
            case "LEAD" -> years >= 7 ? 100.0 : (years >= 5 ? 72.0 : 35.0);
            default -> 75.0;
        };
    }

    private static double computeRoleAffinity(String candidateRoleText, String jobTitle) {
        Set<String> candTokens = new HashSet<>(tokenize(candidateRoleText));
        Set<String> titleTokens = new HashSet<>(tokenize(jobTitle));
        if (candTokens.isEmpty() || titleTokens.isEmpty()) {
            return 40.0;
        }
        long overlap = titleTokens.stream().filter(candTokens::contains).count();
        return Math.min(100.0, 25.0 + ((double) overlap / titleTokens.size()) * 75.0);
    }

    private static double computeLocationCompatibility(String candLocation, String jobLocation, String jobType) {
        if ("REMOTE".equalsIgnoreCase(jobType) || jobLocation.toLowerCase(Locale.ROOT).contains("remote")) {
            return 100.0;
        }
        if (candLocation.isBlank() || jobLocation.isBlank()) {
            return 65.0;
        }
        String candCity = candLocation.toLowerCase(Locale.ROOT).split(",")[0].trim();
        if (!candCity.isEmpty() && jobLocation.toLowerCase(Locale.ROOT).contains(candCity)) {
            return 100.0;
        }
        return 55.0;
    }

    private static String resolveMatchTier(int score, int fraudRisk) {
        if (fraudRisk >= 50) return "SAFETY_WARNING";
        if (score >= 80) return "EXCELLENT_MATCH";
        if (score >= 62) return "STRONG_MATCH";
        if (score >= 42) return "MODERATE_MATCH";
        return "GROWTH_OPPORTUNITY";
    }

    private static String buildHumanSummary(
            int matchScore,
            List<Map<String, String>> matched,
            List<Map<String, Object>> missing,
            String level,
            int fraudRisk) {
        if (fraudRisk >= 50) {
            return "AI-RFDS Caution: This posting triggered high fraud risk indicators (" + fraudRisk + "/100). Verify authenticity before applying.";
        }
        String matchedList = matched.stream().limit(4).map(m -> m.get("skill")).reduce((a, b) -> a + ", " + b).orElse("general engineering skills");
        if (missing.isEmpty()) {
            return "Strong " + matchScore + "% match for this " + level + " role across " + matchedList + " with zero critical skill gaps.";
        }
        String topGap = missing.stream().limit(2).map(m -> Objects.toString(m.get("skill"))).reduce((a, b) -> a + ", " + b).orElse("");
        return matchScore + "% match driven by " + matchedList + ". Closing gap(s) in " + topGap + " will raise competitiveness.";
    }

    private static Map<String, Object> factor(String name, int weightPct, double rawScore, double weightedPts, String explanation) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("factor", name);
        map.put("weightPct", weightPct);
        map.put("rawScore", Math.round(rawScore));
        map.put("weightedContribution", Math.round(weightedPts * 10.0) / 10.0);
        map.put("explanation", explanation);
        return map;
    }

    private static String formatSkillDisplay(String skill) {
        return switch (skill) {
            case "sql" -> "SQL";
            case "jwt" -> "JWT";
            case "aws" -> "AWS";
            case "nlp" -> "NLP";
            case "ci/cd" -> "CI/CD";
            case "rest apis" -> "REST APIs";
            case "mlops" -> "MLOps";
            case "siem" -> "SIEM";
            case "appsec" -> "AppSec";
            case "oauth2" -> "OAuth2";
            case "css" -> "CSS";
            default -> Arrays.stream(skill.split(" "))
                    .map(w -> w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1))
                    .reduce((a, b) -> a + " " + b)
                    .orElse(skill);
        };
    }

    private static int asInt(Object val, int fallback) {
        if (val instanceof Number num) {
            return num.intValue();
        }
        if (val instanceof String str && !str.isBlank()) {
            try {
                return Integer.parseInt(str.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return fallback;
    }

    private record CandidateSnapshot(
            String fullName,
            String headline,
            String targetRole,
            String location,
            int experienceYears,
            List<String> declaredSkills,
            List<String> extractedSkills,
            List<String> combinedSkills,
            String fullCorpusText
    ) {}
}
