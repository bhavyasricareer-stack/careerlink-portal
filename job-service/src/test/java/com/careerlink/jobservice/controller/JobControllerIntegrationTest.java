package com.careerlink.jobservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"eureka.client.enabled=false"})
@AutoConfigureMockMvc
class JobControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void recruiterCanPublishJobAndSearchFindsIt() throws Exception {
        String jobPayload = """
                {
                  "title": "Platform Architect",
                  "company": "CareerLink Cloud",
                  "location": "Remote",
                  "employmentType": "REMOTE",
                  "salaryRange": "$130k - $150k",
                  "experienceLevel": "LEAD",
                  "skills": "Spring Cloud, Kubernetes",
                  "description": "Lead platform architecture across core microservices."
                }
                """;

        mockMvc.perform(post("/api/jobs")
                        .header("X-User-Email", "lead.recruiter@careerlink.io")
                        .header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Platform Architect"))
                .andExpect(jsonPath("$.status").value("OPEN"));

        mockMvc.perform(get("/api/jobs").param("q", "Platform Architect"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].company").value("CareerLink Cloud"));
    }

    @Test
    void jobSeekerCannotCreateJobPosting() throws Exception {
        String jobPayload = """
                {
                  "title": "Unauthorized Job",
                  "company": "TestCorp",
                  "location": "Delhi",
                  "description": "Should fail"
                }
                """;

        mockMvc.perform(post("/api/jobs")
                        .header("X-User-Email", "seeker@careerlink.io")
                        .header("X-User-Role", "JOB_SEEKER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobPayload))
                .andExpect(status().isForbidden());
    }
}
