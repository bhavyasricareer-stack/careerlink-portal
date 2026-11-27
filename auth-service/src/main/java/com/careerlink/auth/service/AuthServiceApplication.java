package com.careerlink.auth.service;

import com.careerlink.auth.model.UserAccount;
import com.careerlink.auth.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication(scanBasePackages = "com.careerlink.auth")
@EntityScan("com.careerlink.auth")
@EnableJpaRepositories("com.careerlink.auth")
public class AuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    CommandLineRunner seedDemoUsers(UserRepository repository, PasswordEncoder encoder) {
        return args -> {
            // Core demo accounts
            seedIfMissing(repository, encoder, "Priya Nair (Recruiter)", "recruiter@careerlink.io", "Demo@123", "RECRUITER");
            seedIfMissing(repository, encoder, "Aarav Sharma (Job Seeker)", "candidate@careerlink.io", "Demo@123", "JOB_SEEKER");

            // Expanded recruiter accounts (corporate + unverified/high-risk demo account for AI-RFDS)
            seedIfMissing(repository, encoder, "Vikram Mehta (FinEdge Talent)", "talent@finedge.io", "Demo@123", "RECRUITER");
            seedIfMissing(repository, encoder, "Ananya Rao (NovaScale AI)", "hiring@novascale.ai", "Demo@123", "RECRUITER");
            seedIfMissing(repository, encoder, "QuickHire Fast Deals", "fast.hiring.deals@gmail.com", "Demo@123", "RECRUITER");

            // Expanded job seeker accounts across varied technical domains for EA-JRS
            seedIfMissing(repository, encoder, "Meera Krishnan (ML Engineer)", "meera.ml@careerlink.io", "Demo@123", "JOB_SEEKER");
            seedIfMissing(repository, encoder, "Rohan Kulkarni (DevOps SRE)", "rohan.devops@careerlink.io", "Demo@123", "JOB_SEEKER");
            seedIfMissing(repository, encoder, "Sneha Patel (Frontend Lead)", "sneha.frontend@careerlink.io", "Demo@123", "JOB_SEEKER");
        };
    }

    private static void seedIfMissing(
            UserRepository repository,
            PasswordEncoder encoder,
            String name,
            String email,
            String rawPassword,
            String role) {
        if (repository.existsByEmailIgnoreCase(email)) {
            return;
        }
        UserAccount user = new UserAccount();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(rawPassword));
        user.setRole(role);
        repository.save(user);
    }
}
