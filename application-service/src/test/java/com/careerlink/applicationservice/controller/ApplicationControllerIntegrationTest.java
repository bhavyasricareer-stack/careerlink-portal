package com.careerlink.applicationservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(
        classes = com.careerlink.application.service.ApplicationServiceApplication.class,
        properties = {"eureka.client.enabled=false"}
)
@AutoConfigureMockMvc
class ApplicationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RestTemplate restTemplate;

    @Test
    void applyEnrichesFromJobAndProfileServicesAndRecruiterUpdatesStatus() throws Exception {
        when(restTemplate.getForObject("http://job-service/api/jobs/101", Map.class))
                .thenReturn(Map.of(
                        "id", 101,
                        "title", "Senior Java Engineer",
                        "company", "CareerLink",
                        "status", "OPEN",
                        "recruiterEmail", "owner.recruiter@careerlink.io"
                ));

        when(restTemplate.exchange(
                eq("http://profile-service/api/profiles/candidate?email={email}"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(Map.class),
                eq("seeker1@careerlink.io")))
                .thenReturn(ResponseEntity.ok(Map.of(
                        "fullName", "Rohan Kulkarni",
                        "headline", "Java Microservices Developer",
                        "skills", "Java 17, Spring Boot, Eureka",
                        "resumeUrl", "https://careerlink.io/rohan.pdf"
                )));

        String applyBody = """
                {
                  "jobId": 101,
                  "coverNote": "Excited to contribute to your microservices team."
                }
                """;

        MvcResult createdResult = mockMvc.perform(post("/api/applications")
                        .header("X-User-Email", "seeker1@careerlink.io")
                        .header("X-User-Role", "JOB_SEEKER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applyBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jobTitle").value("Senior Java Engineer"))
                .andExpect(jsonPath("$.candidateName").value("Rohan Kulkarni"))
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createdResult.getResponse().getContentAsString());
        long appId = createdJson.get("id").asLong();

        // Duplicate application must return 409 Conflict
        mockMvc.perform(post("/api/applications")
                        .header("X-User-Email", "seeker1@careerlink.io")
                        .header("X-User-Role", "JOB_SEEKER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applyBody))
                .andExpect(status().isConflict());

        // Non-owner recruiter cannot update application status
        mockMvc.perform(patch("/api/applications/" + appId + "/status")
                        .header("X-User-Email", "other.recruiter@careerlink.io")
                        .header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\"}"))
                .andExpect(status().isForbidden());

        // Owner recruiter can shortlist application
        mockMvc.perform(patch("/api/applications/" + appId + "/status")
                        .header("X-User-Email", "owner.recruiter@careerlink.io")
                        .header("X-User-Role", "RECRUITER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\",\"recruiterNotes\":\"Strong backend profile\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"))
                .andExpect(jsonPath("$.recruiterNotes").value("Strong backend profile"));
    }
}
