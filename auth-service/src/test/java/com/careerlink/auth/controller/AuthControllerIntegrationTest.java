package com.careerlink.auth.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(
        classes = com.careerlink.auth.service.AuthServiceApplication.class,
        properties = {"eureka.client.enabled=false"}
)
@AutoConfigureMockMvc
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registerAndLoginReturnsJwtToken() throws Exception {
        String registerPayload = """
                {
                  "name": "Test Candidate",
                  "email": "test.candidate@careerlink.io",
                  "password": "Password123",
                  "role": "JOB_SEEKER"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("JOB_SEEKER"));

        String loginPayload = """
                {
                  "email": "test.candidate@careerlink.io",
                  "password": "Password123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email").value("test.candidate@careerlink.io"));
    }

    @Test
    void duplicateRegistrationReturnsConflict() throws Exception {
        String payload = """
                {
                  "name": "Recruiter Demo",
                  "email": "recruiter@careerlink.io",
                  "password": "Password123",
                  "role": "RECRUITER"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidPasswordReturnsUnauthorized() throws Exception {
        String payload = """
                {
                  "email": "recruiter@careerlink.io",
                  "password": "wrong-password"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());
    }
}
