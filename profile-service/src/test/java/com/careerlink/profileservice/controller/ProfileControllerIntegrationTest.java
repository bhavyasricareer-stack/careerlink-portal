package com.careerlink.profileservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"eureka.client.enabled=false"})
@AutoConfigureMockMvc
class ProfileControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void candidateCanCreateAndReadOwnProfile() throws Exception {
        String payload = """
                {
                  "fullName": "Neha Verma",
                  "headline": "Backend Java Developer",
                  "location": "Pune, India",
                  "skills": "Java, Spring Boot, Microservices",
                  "experienceYears": 4,
                  "resumeUrl": "https://example.com/neha.pdf"
                }
                """;

        mockMvc.perform(put("/api/profiles/me")
                        .header("X-User-Email", "neha@careerlink.io")
                        .header("X-User-Role", "JOB_SEEKER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Neha Verma"))
                .andExpect(jsonPath("$.profileComplete").value(true));

        mockMvc.perform(get("/api/profiles/me")
                        .header("X-User-Email", "neha@careerlink.io")
                        .header("X-User-Role", "JOB_SEEKER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills").value("Java, Spring Boot, Microservices"));
    }

    @Test
    void unauthorizedRoleCannotQueryCandidateEndpoint() throws Exception {
        mockMvc.perform(get("/api/profiles/candidate")
                        .param("email", "candidate@careerlink.io")
                        .header("X-User-Email", "other@careerlink.io")
                        .header("X-User-Role", "JOB_SEEKER"))
                .andExpect(status().isForbidden());
    }
}
