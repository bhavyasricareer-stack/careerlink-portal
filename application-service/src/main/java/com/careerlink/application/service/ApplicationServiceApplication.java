package com.careerlink.application.service;

import com.careerlink.applicationservice.model.JobApplication;
import com.careerlink.applicationservice.repository.ApplicationRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@SpringBootApplication(scanBasePackages = "com.careerlink")
@EntityScan("com.careerlink")
@EnableJpaRepositories("com.careerlink")
public class ApplicationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApplicationServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner seedApplications(ApplicationRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            Instant now = Instant.now();
            repository.saveAll(List.of(
                createSeedApplication(
                    1L,
                    "Senior Java Microservices Engineer",
                    "CareerLink Cloud Systems",
                    "recruiter@careerlink.io",
                    "candidate@careerlink.io",
                    "Aarav Sharma",
                    "Full-Stack Java & React Developer",
                    "Java 17, Spring Boot, Microservices, React, Docker, SQL, REST APIs, Git",
                    "https://careerlink.io/resumes/aarav-sharma.pdf",
                    "I have 3+ years building distributed Spring Boot and Eureka microservices and would love to scale CareerLink's core backend.",
                    "UNDER_REVIEW",
                    "Strong Spring Boot & Docker foundation; reviewing distributed systems experience.",
                    82,
                    "EXCELLENT_MATCH",
                    "Java, Spring Boot, Docker, REST APIs, SQL",
                    "Spring Cloud, Eureka",
                    "82% match driven by Java, Spring Boot, Docker, REST APIs. Closing gap(s) in Spring Cloud, Eureka will raise competitiveness.",
                    now.minus(2, ChronoUnit.DAYS)
                ),
                createSeedApplication(
                    2L,
                    "Full-Stack React & Spring Developer",
                    "FinEdge Technologies",
                    "recruiter@careerlink.io",
                    "sneha.frontend@careerlink.io",
                    "Sneha Patel",
                    "Senior Frontend React & TypeScript Engineer",
                    "React, TypeScript, JavaScript, Vite, CSS, Accessibility, REST APIs, Jest",
                    "https://careerlink.io/resumes/sneha-patel.pdf",
                    "Experienced React 18 & Vite engineer excited to collaborate on full-stack FinEdge dashboards.",
                    "SHORTLISTED",
                    "Excellent React/Vite UI portfolio; scheduling backend Spring pairing round.",
                    71,
                    "STRONG_MATCH",
                    "React, Vite, JavaScript, REST APIs",
                    "Spring Boot, PostgreSQL, JWT",
                    "71% match driven by React, Vite, JavaScript. Closing gap(s) in Spring Boot, PostgreSQL will raise competitiveness.",
                    now.minus(3, ChronoUnit.DAYS)
                ),
                createSeedApplication(
                    3L,
                    "Cloud DevOps & Kubernetes Engineer",
                    "NovaScale Infrastructure",
                    "recruiter@careerlink.io",
                    "rohan.devops@careerlink.io",
                    "Rohan Kulkarni",
                    "Cloud DevOps & Site Reliability Engineer",
                    "Docker, Kubernetes, Terraform, CI/CD, Linux, AWS, Prometheus, Grafana, Python",
                    "https://careerlink.io/resumes/rohan-kulkarni.pdf",
                    "Managed multi-region EKS clusters and Terraform IaC pipelines for 5 years.",
                    "HIRED",
                    "100% skill coverage across Kubernetes, Terraform, and observability.",
                    96,
                    "EXCELLENT_MATCH",
                    "Docker, Kubernetes, CI/CD, Linux, Terraform, Prometheus, Grafana",
                    "",
                    "Strong 96% match for this MID role across Docker, Kubernetes, CI/CD, Terraform with zero critical skill gaps.",
                    now.minus(5, ChronoUnit.DAYS)
                ),
                createSeedApplication(
                    4L,
                    "Associate Software Engineer (Backend)",
                    "CareerLink Cloud Systems",
                    "recruiter@careerlink.io",
                    "meera.ml@careerlink.io",
                    "Meera Krishnan",
                    "AI/ML & NLP Data Scientist",
                    "Python, PyTorch, TensorFlow, NLP, Scikit-Learn, SQL, FastAPI, Docker, MLOps",
                    "https://careerlink.io/resumes/meera-krishnan.pdf",
                    "Interested in backend API pipelines and data-intensive services.",
                    "SUBMITTED",
                    "",
                    48,
                    "MODERATE_MATCH",
                    "SQL, REST APIs, Docker",
                    "Java, JUnit, Git, Spring Boot",
                    "48% match driven by SQL, REST APIs. Closing gap(s) in Java, JUnit will raise competitiveness.",
                    now.minus(1, ChronoUnit.DAYS)
                ),
                createSeedApplication(
                    10L,
                    "QA Automation Engineer (SDET)",
                    "CareerLink Cloud Systems",
                    "recruiter@careerlink.io",
                    "candidate@careerlink.io",
                    "Aarav Sharma",
                    "Full-Stack Java & React Developer",
                    "Java 17, Spring Boot, Microservices, React, Docker, SQL, REST APIs, Git",
                    "https://careerlink.io/resumes/aarav-sharma.pdf",
                    "Extensive JUnit and API integration testing across Spring Boot services.",
                    "SUBMITTED",
                    "",
                    68,
                    "STRONG_MATCH",
                    "Java, REST APIs, Git",
                    "JUnit, Selenium, Playwright, CI/CD",
                    "68% match driven by Java, REST APIs, Git. Closing gap(s) in Selenium, Playwright will raise competitiveness.",
                    now.minus(10, ChronoUnit.HOURS)
                )
            ));
        };
    }

    private static JobApplication createSeedApplication(
            Long jobId,
            String jobTitle,
            String company,
            String recruiterEmail,
            String candidateEmail,
            String candidateName,
            String candidateHeadline,
            String candidateSkills,
            String resumeUrl,
            String coverNote,
            String status,
            String recruiterNotes,
            int matchScore,
            String matchTier,
            String matchedSkills,
            String missingSkills,
            String matchSummary,
            Instant createdAt) {
        JobApplication app = new JobApplication();
        app.setJobId(jobId);
        app.setJobTitle(jobTitle);
        app.setCompany(company);
        app.setRecruiterEmail(recruiterEmail);
        app.setCandidateEmail(candidateEmail);
        app.setCandidateName(candidateName);
        app.setCandidateHeadline(candidateHeadline);
        app.setCandidateSkills(candidateSkills);
        app.setResumeUrl(resumeUrl);
        app.setCoverNote(coverNote);
        app.setStatus(status);
        app.setRecruiterNotes(recruiterNotes);
        app.setMatchScore(matchScore);
        app.setMatchTier(matchTier);
        app.setMatchedSkills(matchedSkills);
        app.setMissingSkills(missingSkills);
        app.setMatchSummary(matchSummary);
        app.setCreatedAt(createdAt);
        app.setUpdatedAt(createdAt);
        return app;
    }
}
