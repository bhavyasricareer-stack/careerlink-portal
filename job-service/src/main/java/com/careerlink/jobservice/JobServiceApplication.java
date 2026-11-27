package com.careerlink.jobservice;

import com.careerlink.jobservice.model.FraudReport;
import com.careerlink.jobservice.model.JobPosting;
import com.careerlink.jobservice.repository.FraudReportRepository;
import com.careerlink.jobservice.repository.JobRepository;
import com.careerlink.jobservice.service.FraudDetectionService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@SpringBootApplication
public class JobServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(JobServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner seedJobs(
            JobRepository repository,
            FraudReportRepository reportRepository,
            FraudDetectionService fraudDetectionService) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            Instant now = Instant.now();
            List<JobPosting> seedList = List.of(
                createSeedJob(
                    "Senior Java Microservices Engineer",
                    "CareerLink Cloud Systems",
                    "Bengaluru, India (Hybrid)",
                    "FULL_TIME",
                    "$90k - $125k",
                    "SENIOR",
                    "Java 17, Spring Boot, Spring Cloud, Eureka, Docker, REST APIs, SQL",
                    "Design and scale distributed backend services for our enterprise talent platform using Spring Boot, API Gateway, and service discovery.",
                    "recruiter@careerlink.io",
                    now.minus(1, ChronoUnit.DAYS)
                ),
                createSeedJob(
                    "Full-Stack React & Spring Developer",
                    "FinEdge Technologies",
                    "Remote",
                    "REMOTE",
                    "$75k - $105k",
                    "MID",
                    "React, Vite, JavaScript, Spring Boot, PostgreSQL, JWT, REST APIs",
                    "Build responsive candidate and recruiter dashboards integrated with secure microservices APIs and real-time analytics.",
                    "recruiter@careerlink.io",
                    now.minus(2, ChronoUnit.DAYS)
                ),
                createSeedJob(
                    "Cloud DevOps & Kubernetes Engineer",
                    "NovaScale Infrastructure",
                    "Hyderabad, India",
                    "FULL_TIME",
                    "$85k - $115k",
                    "MID",
                    "Docker, Kubernetes, CI/CD, Linux, Terraform, Prometheus, Grafana",
                    "Automate multi-service container builds, service health monitoring, and zero-downtime Kubernetes deployments.",
                    "recruiter@careerlink.io",
                    now.minus(3, ChronoUnit.DAYS)
                ),
                createSeedJob(
                    "Associate Software Engineer (Backend)",
                    "CareerLink Cloud Systems",
                    "Pune, India",
                    "FULL_TIME",
                    "$45k - $65k",
                    "ENTRY",
                    "Java, SQL, REST APIs, JUnit, Git, Spring Boot",
                    "Collaborate with senior engineers to implement, test, and maintain RESTful microservices and data pipelines.",
                    "recruiter@careerlink.io",
                    now.minus(4, ChronoUnit.DAYS)
                ),
                createSeedJob(
                    "Applied AI / Machine Learning Engineer",
                    "NovaScale Infrastructure",
                    "Hyderabad, India (Hybrid)",
                    "FULL_TIME",
                    "$95k - $135k",
                    "MID",
                    "Python, PyTorch, NLP, Scikit-Learn, FastAPI, Docker, SQL, MLOps",
                    "Build explainable ranking models, resume-to-job semantic retrieval pipelines, and real-time fraud anomaly scoring APIs.",
                    "hiring@novascale.ai",
                    now.minus(5, ChronoUnit.DAYS)
                ),
                createSeedJob(
                    "Senior Frontend React & TypeScript Architect",
                    "FinEdge Technologies",
                    "Remote",
                    "REMOTE",
                    "$90k - $120k",
                    "SENIOR",
                    "React, TypeScript, JavaScript, Vite, CSS, Accessibility, Jest, REST APIs",
                    "Architect accessible, high-performance FinTech web applications using React 18, TypeScript, and modular design systems.",
                    "talent@finedge.io",
                    now.minus(6, ChronoUnit.DAYS)
                ),
                createSeedJob(
                    "Data Platform & ETL Engineer",
                    "FinEdge Technologies",
                    "Mumbai, India",
                    "FULL_TIME",
                    "$70k - $98k",
                    "MID",
                    "Python, SQL, PostgreSQL, Apache Spark, Kafka, Docker, AWS",
                    "Design fault-tolerant batch and streaming ingestion pipelines powering fraud detection and financial risk analytics.",
                    "talent@finedge.io",
                    now.minus(7, ChronoUnit.DAYS)
                ),
                createSeedJob(
                    "Site Reliability Engineer (SRE)",
                    "NovaScale Infrastructure",
                    "Remote",
                    "REMOTE",
                    "$100k - $135k",
                    "SENIOR",
                    "Kubernetes, Terraform, AWS, Linux, Prometheus, Grafana, Python, CI/CD",
                    "Own production reliability, SLO alerting, incident automation, and multi-region cloud failover across platform clusters.",
                    "hiring@novascale.ai",
                    now.minus(8, ChronoUnit.DAYS)
                ),
                createSeedJob(
                    "Application Security & Fraud Analyst",
                    "FinEdge Technologies",
                    "Mumbai, India (Hybrid)",
                    "FULL_TIME",
                    "$80k - $110k",
                    "MID",
                    "AppSec, OAuth2, JWT, Python, SQL, Threat Modeling, SIEM",
                    "Investigate anomalous authentication flows, review API Gateway security controls, and harden microservices against abuse.",
                    "talent@finedge.io",
                    now.minus(9, ChronoUnit.DAYS)
                ),
                createSeedJob(
                    "QA Automation Engineer (SDET)",
                    "CareerLink Cloud Systems",
                    "Bengaluru, India",
                    "FULL_TIME",
                    "$55k - $78k",
                    "MID",
                    "Java, JUnit, Selenium, Playwright, REST APIs, CI/CD, Git",
                    "Automate end-to-end API and React UI regression suites integrated into continuous delivery pipelines.",
                    "recruiter@careerlink.io",
                    now.minus(10, ChronoUnit.DAYS)
                ),
                createSeedJob(
                    "Cloud Engineering Intern",
                    "NovaScale Infrastructure",
                    "Bengaluru, India",
                    "INTERNSHIP",
                    "$25k - $35k",
                    "ENTRY",
                    "Linux, Docker, Git, Python, SQL",
                    "Shadow senior SREs to automate container health checks, CI pipelines, and developer tooling.",
                    "hiring@novascale.ai",
                    now.minus(11, ChronoUnit.DAYS)
                ),
                // Seeded suspicious / fraudulent postings for AI-RFDS demonstration
                createSeedJob(
                    "URGENT!! Remote Data Entry - Earn Fast Daily Payout",
                    "Global QuickCash Staffing",
                    "Remote",
                    "REMOTE",
                    "$140/hr",
                    "ENTRY",
                    "",
                    "NO EXPERIENCE NEEDED! Guaranteed job with instant joining without interview. Earn $600 daily working 1 hour from home. Send WhatsApp message on wa.me/999000111 or Telegram t.me/quickhire_jobs and pay a small $45 refundable registration fee for starter kit setup!!!",
                    "fast.hiring.deals@gmail.com",
                    now.minus(12, ChronoUnit.HOURS)
                ),
                createSeedJob(
                    "Crypto Payment & Wire Transfer Coordinator",
                    "Apex Digital Holdings LLC",
                    "Remote",
                    "CONTRACT",
                    "$4500/week",
                    "ENTRY",
                    "",
                    "Immediate start no interview required. Process client crypto payment and wire transfer orders using your bank account details and passport copy. Contact hr.fastdeals@yahoo.com or Telegram for instant offer.",
                    "fast.hiring.deals@gmail.com",
                    now.minus(18, ChronoUnit.HOURS)
                ),
                createSeedJob(
                    "Work From Home Package Inspector",
                    "Metro Logistics Express",
                    "Remote",
                    "PART_TIME",
                    "$95/hr",
                    "ENTRY",
                    "Typing",
                    "100% legit weekly cash payout, no experience required! Applicants must pay for laptop shipping security deposit via gift card and message on WhatsApp to claim limited slots.",
                    "fast.hiring.deals@gmail.com",
                    now.minus(24, ChronoUnit.HOURS)
                )
            );

            List<JobPosting> savedJobs = repository.saveAll(seedList);

            // Seed community fraud reports on the suspicious postings
            JobPosting firstSuspicious = savedJobs.stream()
                    .filter(j -> "fast.hiring.deals@gmail.com".equalsIgnoreCase(j.getRecruiterEmail()))
                    .findFirst()
                    .orElse(null);

            if (firstSuspicious != null && reportRepository.count() == 0) {
                FraudReport r1 = new FraudReport();
                r1.setJobId(firstSuspicious.getId());
                r1.setReporterEmail("candidate@careerlink.io");
                r1.setReason("PAYMENT_SCAM");
                r1.setDetails("Asked for a $45 registration fee over WhatsApp before any interview.");
                r1.setCreatedAt(now.minus(4, ChronoUnit.HOURS));
                reportRepository.save(r1);

                FraudReport r2 = new FraudReport();
                r2.setJobId(firstSuspicious.getId());
                r2.setReporterEmail("sneha.frontend@careerlink.io");
                r2.setReason("OFF_PLATFORM_PHISHING");
                r2.setDetails("Redirected candidates to Telegram link and requested personal ID.");
                r2.setCreatedAt(now.minus(2, ChronoUnit.HOURS));
                reportRepository.save(r2);
            }

            // Run AI-RFDS evaluation across all seeded postings so recruiter behavioral history is reflected
            for (JobPosting job : savedJobs) {
                fraudDetectionService.evaluateAndApply(job);
            }
            repository.saveAll(savedJobs);
        };
    }

    private static JobPosting createSeedJob(
            String title,
            String company,
            String location,
            String employmentType,
            String salaryRange,
            String experienceLevel,
            String skills,
            String description,
            String recruiterEmail,
            Instant createdAt) {
        JobPosting job = new JobPosting();
        job.setTitle(title);
        job.setCompany(company);
        job.setLocation(location);
        job.setEmploymentType(employmentType);
        job.setSalaryRange(salaryRange);
        job.setExperienceLevel(experienceLevel);
        job.setSkills(skills);
        job.setDescription(description);
        job.setStatus("OPEN");
        job.setRecruiterEmail(recruiterEmail);
        job.setCreatedAt(createdAt);
        return job;
    }
}
