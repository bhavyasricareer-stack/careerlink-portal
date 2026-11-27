package com.careerlink.profileservice;

import com.careerlink.profileservice.model.UserProfile;
import com.careerlink.profileservice.repository.ProfileRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Instant;

@SpringBootApplication
public class ProfileServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProfileServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner seedProfiles(ProfileRepository repository) {
        return args -> {
            seedProfileIfMissing(repository,
                    "candidate@careerlink.io",
                    "JOB_SEEKER",
                    "Aarav Sharma",
                    "Full-Stack Java & React Developer",
                    "Senior Java Microservices Engineer",
                    "+91-9876543210",
                    "Bengaluru, India",
                    "Java 17, Spring Boot, Microservices, React, Docker, SQL, REST APIs, Git",
                    3,
                    "B.Tech in Computer Science & Engineering",
                    "Backend-focused full-stack engineer experienced with Spring Cloud, Eureka, API Gateways, and modern React portals.",
                    "https://careerlink.io/resumes/aarav-sharma.pdf",
                    "Aarav Sharma - Full-Stack Java & React Developer with 3+ years building distributed Spring Boot microservices, Spring Cloud Eureka discovery, JWT API Gateways, PostgreSQL/SQL schemas, Docker containers, and React + Vite dashboards.",
                    "");

            seedProfileIfMissing(repository,
                    "meera.ml@careerlink.io",
                    "JOB_SEEKER",
                    "Meera Krishnan",
                    "AI/ML & NLP Data Scientist",
                    "Applied AI / Machine Learning Engineer",
                    "+91-9822011223",
                    "Hyderabad, India",
                    "Python, PyTorch, TensorFlow, NLP, Scikit-Learn, SQL, FastAPI, Docker, MLOps",
                    4,
                    "M.Tech in Artificial Intelligence",
                    "Machine learning practitioner specializing in NLP ranking models, explainable AI feature attribution, and scalable inference pipelines.",
                    "https://careerlink.io/resumes/meera-krishnan.pdf",
                    "Meera Krishnan - 4 years designing NLP transformer pipelines, TF-IDF retrieval systems, fraud anomaly classifiers in Python, PyTorch, Scikit-Learn, FastAPI, Docker, and cloud ML deployments.",
                    "");

            seedProfileIfMissing(repository,
                    "rohan.devops@careerlink.io",
                    "JOB_SEEKER",
                    "Rohan Kulkarni",
                    "Cloud DevOps & Site Reliability Engineer",
                    "Cloud DevOps & Kubernetes Engineer",
                    "+91-9765409876",
                    "Pune, India",
                    "Docker, Kubernetes, Terraform, CI/CD, Linux, AWS, Prometheus, Grafana, Python",
                    5,
                    "B.E. in Information Technology",
                    "SRE and DevOps engineer automating Kubernetes clusters, Terraform IaC, GitHub Actions CI/CD, and observability stacks.",
                    "https://careerlink.io/resumes/rohan-kulkarni.pdf",
                    "Rohan Kulkarni - 5 years managing production Kubernetes clusters, multi-region AWS infrastructure with Terraform, CI/CD automation, Prometheus/Grafana observability, and Linux hardening.",
                    "");

            seedProfileIfMissing(repository,
                    "sneha.frontend@careerlink.io",
                    "JOB_SEEKER",
                    "Sneha Patel",
                    "Senior Frontend React & TypeScript Engineer",
                    "Full-Stack React & TypeScript Developer",
                    "+91-9911223344",
                    "Remote",
                    "React, TypeScript, JavaScript, Vite, CSS, Tailwind, Accessibility, REST APIs, Jest",
                    4,
                    "B.Tech in Software Engineering",
                    "Frontend specialist building accessible, high-throughput enterprise portals with React 18, TypeScript, and modern design systems.",
                    "https://careerlink.io/resumes/sneha-patel.pdf",
                    "Sneha Patel - 4 years crafting enterprise React and TypeScript applications, Vite build optimization, interactive analytics dashboards, Jest/Playwright testing, and REST/GraphQL integration.",
                    "");

            seedProfileIfMissing(repository,
                    "recruiter@careerlink.io",
                    "RECRUITER",
                    "Priya Nair",
                    "Lead Technical Recruiter at CareerLink Cloud Systems",
                    "",
                    "+91-8044556677",
                    "Bengaluru, India",
                    "Technical Recruiting, Distributed Systems Hiring, Talent Assessment",
                    7,
                    "MBA in Human Resources",
                    "Corporate talent partner leading engineering hiring across microservices, cloud infrastructure, and full-stack product teams.",
                    "",
                    "",
                    "CareerLink Cloud Systems");

            seedProfileIfMissing(repository,
                    "talent@finedge.io",
                    "RECRUITER",
                    "Vikram Mehta",
                    "Engineering Talent Partner at FinEdge Technologies",
                    "",
                    "+91-2233445566",
                    "Mumbai, India",
                    "FinTech Hiring, Security & Full-Stack Recruiting",
                    6,
                    "PGDM HR",
                    "Verified corporate recruiter hiring for FinEdge's core banking, security, and React platform groups.",
                    "",
                    "",
                    "FinEdge Technologies");

            seedProfileIfMissing(repository,
                    "hiring@novascale.ai",
                    "RECRUITER",
                    "Ananya Rao",
                    "AI Talent Acquisition Lead at NovaScale Infrastructure",
                    "",
                    "+91-4099887766",
                    "Hyderabad, India",
                    "AI/ML Recruiting, Cloud SRE Talent",
                    5,
                    "B.Tech + HR Leadership",
                    "Hiring AI/ML researchers, platform SREs, and data engineers for NovaScale.",
                    "",
                    "",
                    "NovaScale Infrastructure");
        };
    }

    private static void seedProfileIfMissing(
            ProfileRepository repository,
            String email,
            String role,
            String fullName,
            String headline,
            String targetRole,
            String phone,
            String location,
            String skills,
            int experienceYears,
            String education,
            String summary,
            String resumeUrl,
            String resumeText,
            String companyName) {
        if (repository.findByEmailIgnoreCase(email).isPresent()) {
            return;
        }
        UserProfile profile = new UserProfile();
        profile.setEmail(email);
        profile.setRole(role);
        profile.setFullName(fullName);
        profile.setHeadline(headline);
        profile.setTargetRole(targetRole);
        profile.setPhone(phone);
        profile.setLocation(location);
        profile.setSkills(skills);
        profile.setExperienceYears(experienceYears);
        profile.setEducation(education);
        profile.setSummary(summary);
        profile.setResumeUrl(resumeUrl);
        profile.setResumeText(resumeText);
        profile.setCompanyName(companyName);
        profile.setProfileComplete(true);
        profile.setUpdatedAt(Instant.now());
        repository.save(profile);
    }
}
