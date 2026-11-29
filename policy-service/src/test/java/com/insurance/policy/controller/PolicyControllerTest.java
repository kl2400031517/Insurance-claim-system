package com.insurance.policy.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.policy.dto.DeductCoverageRequest;
import com.insurance.policy.dto.PolicyCreateRequest;
import com.insurance.policy.dto.PolicyValidationResponse;
import com.insurance.policy.entity.Policy;
import com.insurance.policy.exception.GlobalExceptionHandler;
import com.insurance.policy.service.PolicyService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PolicyController.class)
@Import(GlobalExceptionHandler.class)
class PolicyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PolicyService policyService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("POST /api/v1/policies - Returns 201 Created on valid request")
    void testCreatePolicy_ReturnsCreated() throws Exception {
        PolicyCreateRequest req = new PolicyCreateRequest("alice", new BigDecimal("100000.00"));
        Policy savedPolicy = new Policy("alice", new BigDecimal("100000.00"));
        savedPolicy.setPolicyId(1L);

        when(policyService.createPolicy(any(PolicyCreateRequest.class))).thenReturn(savedPolicy);

        mockMvc.perform(post("/api/v1/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.policyId").value(1L))
                .andExpect(jsonPath("$.userId").value("alice"))
                .andExpect(jsonPath("$.coverageAmount").value(100000.00))
                .andExpect(jsonPath("$.remainingCoverage").value(100000.00))
                .andExpect(jsonPath("$.policyStatus").value("ACTIVE"));
    }

    @Test
    @DisplayName("POST /api/v1/policies - Returns 400 Bad Request on invalid coverage")
    void testCreatePolicy_ReturnsBadRequest() throws Exception {
        PolicyCreateRequest req = new PolicyCreateRequest("alice", new BigDecimal("-5000.00"));

        when(policyService.createPolicy(any(PolicyCreateRequest.class)))
                .thenThrow(new IllegalArgumentException("Coverage amount must be greater than zero"));

        mockMvc.perform(post("/api/v1/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Coverage amount must be greater than zero"));
    }

    @Test
    @DisplayName("GET /api/v1/policies/{policyId} - Returns 200 OK when found")
    void testGetPolicy_ReturnsOk() throws Exception {
        Policy policy = new Policy("alice", new BigDecimal("100000.00"));
        policy.setPolicyId(37L);

        when(policyService.getPolicy(37L)).thenReturn(policy);

        mockMvc.perform(get("/api/v1/policies/37"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.policyId").value(37L))
                .andExpect(jsonPath("$.userId").value("alice"));
    }

    @Test
    @DisplayName("GET /api/v1/policies/{policyId} - Returns 400 Bad Request when not found")
    void testGetPolicy_ReturnsBadRequest_WhenNotFound() throws Exception {
        when(policyService.getPolicy(999L))
                .thenThrow(new IllegalArgumentException("Policy not found with ID: 999"));

        mockMvc.perform(get("/api/v1/policies/999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Policy not found with ID: 999"));
    }

    @Test
    @DisplayName("GET /api/v1/policies/{policyId} - Returns 500 Internal Server Error on unexpected system failure")
    void testGetPolicy_ReturnsInternalServerError_OnUnexpectedException() throws Exception {
        when(policyService.getPolicy(500L))
                .thenThrow(new RuntimeException("Database connection timeout"));

        mockMvc.perform(get("/api/v1/policies/500"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("Database connection timeout"));
    }

    @Test
    @DisplayName("GET /api/v1/policies/user/{userId} - Returns 200 OK with list")
    void testGetPoliciesByUserId_ReturnsOk() throws Exception {
        Policy policy = new Policy("alice", new BigDecimal("100000.00"));
        policy.setPolicyId(1L);

        when(policyService.getPoliciesByUserId("alice")).thenReturn(List.of(policy));

        mockMvc.perform(get("/api/v1/policies/user/alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value("alice"))
                .andExpect(jsonPath("$[0].policyId").value(1L));
    }

    @Test
    @DisplayName("GET /api/v1/policies/{policyId}/validate - Returns 200 OK with validation status")
    void testValidatePolicyForClaim_ReturnsOk() throws Exception {
        PolicyValidationResponse valResponse = new PolicyValidationResponse(
                true, 37L, "ACTIVE", new BigDecimal("100000.00"), "Policy is valid for claim");

        when(policyService.validatePolicyForClaim(eq(37L), any(BigDecimal.class))).thenReturn(valResponse);

        mockMvc.perform(get("/api/v1/policies/37/validate")
                        .param("claimAmount", "5000.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.policyId").value(37L))
                .andExpect(jsonPath("$.reason").value("Policy is valid for claim"));
    }

    @Test
    @DisplayName("POST /api/v1/policies/{policyId}/deduct - Returns 200 OK on valid deduction")
    void testDeductCoverage_ReturnsOk() throws Exception {
        DeductCoverageRequest req = new DeductCoverageRequest(new BigDecimal("5000.00"));
        Policy updatedPolicy = new Policy("alice", new BigDecimal("100000.00"));
        updatedPolicy.setPolicyId(37L);
        updatedPolicy.setRemainingCoverage(new BigDecimal("95000.00"));

        when(policyService.deductRemainingCoverage(eq(37L), any(DeductCoverageRequest.class))).thenReturn(updatedPolicy);

        mockMvc.perform(post("/api/v1/policies/37/deduct")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingCoverage").value(95000.00));
    }

    @Test
    @DisplayName("POST /api/v1/policies/{policyId}/deduct - Returns 422 Unprocessable Entity when coverage insufficient")
    void testDeductCoverage_ReturnsUnprocessableEntity() throws Exception {
        DeductCoverageRequest req = new DeductCoverageRequest(new BigDecimal("500000.00"));

        when(policyService.deductRemainingCoverage(eq(37L), any(DeductCoverageRequest.class)))
                .thenThrow(new IllegalStateException("Insufficient remaining coverage. Current: 10000.00, Requested: 500000.00"));

        mockMvc.perform(post("/api/v1/policies/37/deduct")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("Unprocessable Content"))
                .andExpect(jsonPath("$.message").value("Insufficient remaining coverage. Current: 10000.00, Requested: 500000.00"));
    }
}
