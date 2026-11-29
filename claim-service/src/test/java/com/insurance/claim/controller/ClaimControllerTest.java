package com.insurance.claim.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.claim.dto.ClaimRequest;
import com.insurance.claim.dto.ClaimResponse;
import com.insurance.claim.dto.SettlementResponse;
import com.insurance.claim.entity.Claim;
import com.insurance.claim.exception.GlobalExceptionHandler;
import com.insurance.claim.service.ClaimService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClaimController.class)
@Import(GlobalExceptionHandler.class)
class ClaimControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClaimService claimService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("POST /api/v1/claims - Returns 201 Created when claim is APPROVED")
    void testSubmitClaim_Approved_ReturnsCreated() throws Exception {
        ClaimRequest request = new ClaimRequest(37L, new BigDecimal("5000.00"));
        Claim approvedClaim = new Claim(37L, new BigDecimal("5000.00"), "APPROVED", "Claim validated and approved");
        approvedClaim.setClaimId(10L);

        SettlementResponse settlementResponse = new SettlementResponse();
        settlementResponse.setSettlementId(1L);
        settlementResponse.setPaymentStatus("SUCCESS");

        ClaimResponse claimResponse = new ClaimResponse(approvedClaim, settlementResponse);

        when(claimService.submitClaim(any(ClaimRequest.class))).thenReturn(claimResponse);

        mockMvc.perform(post("/api/v1/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.claim.claimId").value(10L))
                .andExpect(jsonPath("$.claim.status").value("APPROVED"))
                .andExpect(jsonPath("$.settlement.paymentStatus").value("SUCCESS"));
    }

    @Test
    @DisplayName("POST /api/v1/claims - Returns 200 OK when claim is REJECTED")
    void testSubmitClaim_Rejected_ReturnsOk() throws Exception {
        ClaimRequest request = new ClaimRequest(39L, new BigDecimal("30000.00"));
        Claim rejectedClaim = new Claim(39L, new BigDecimal("30000.00"), "REJECTED", "Claim amount exceeds remaining coverage");
        rejectedClaim.setClaimId(37L);

        ClaimResponse claimResponse = new ClaimResponse(rejectedClaim, null);

        when(claimService.submitClaim(any(ClaimRequest.class))).thenReturn(claimResponse);

        mockMvc.perform(post("/api/v1/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claim.claimId").value(37L))
                .andExpect(jsonPath("$.claim.status").value("REJECTED"))
                .andExpect(jsonPath("$.claim.remarks").value("Claim amount exceeds remaining coverage"));
    }

    @Test
    @DisplayName("POST /api/v1/claims - Returns 400 Bad Request when validation fails")
    void testSubmitClaim_InvalidInput_ReturnsBadRequest() throws Exception {
        ClaimRequest request = new ClaimRequest(null, new BigDecimal("5000.00"));

        when(claimService.submitClaim(any(ClaimRequest.class)))
                .thenThrow(new IllegalArgumentException("Policy ID is required"));

        mockMvc.perform(post("/api/v1/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Policy ID is required"));
    }

    @Test
    @DisplayName("POST /api/v1/claims - Returns 422 Unprocessable Content on service communication failure")
    void testSubmitClaim_IllegalState_ReturnsUnprocessableEntity() throws Exception {
        ClaimRequest request = new ClaimRequest(1L, new BigDecimal("5000.00"));

        when(claimService.submitClaim(any(ClaimRequest.class)))
                .thenThrow(new IllegalStateException("Failed to communicate with Policy Service: Connection refused"));

        mockMvc.perform(post("/api/v1/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("Unprocessable Content"))
                .andExpect(jsonPath("$.message").value("Failed to communicate with Policy Service: Connection refused"));
    }

    @Test
    @DisplayName("POST /api/v1/claims - Returns 500 Internal Server Error on unexpected system exception")
    void testSubmitClaim_UnexpectedException_ReturnsInternalServerError() throws Exception {
        ClaimRequest request = new ClaimRequest(1L, new BigDecimal("5000.00"));

        when(claimService.submitClaim(any(ClaimRequest.class)))
                .thenThrow(new RuntimeException("Database connectivity lost unexpectedly"));

        mockMvc.perform(post("/api/v1/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("Database connectivity lost unexpectedly"));
    }

    @Test
    @DisplayName("GET /api/v1/claims/{claimId} - Returns 200 OK when found")
    void testGetClaimById_ReturnsOk() throws Exception {
        Claim claim = new Claim(37L, new BigDecimal("15000.00"), "APPROVED", "Approved");
        claim.setClaimId(34L);

        when(claimService.getClaimById(34L)).thenReturn(claim);

        mockMvc.perform(get("/api/v1/claims/34"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.claimId").value(34L))
                .andExpect(jsonPath("$.claimAmount").value(15000.00))
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    @DisplayName("GET /api/v1/claims/{claimId} - Returns 400 Bad Request when not found")
    void testGetClaimById_NotFound_ReturnsBadRequest() throws Exception {
        when(claimService.getClaimById(999L))
                .thenThrow(new IllegalArgumentException("Claim not found with ID: 999"));

        mockMvc.perform(get("/api/v1/claims/999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Claim not found with ID: 999"));
    }

    @Test
    @DisplayName("GET /api/v1/claims/policy/{policyId} - Returns 200 OK with list")
    void testGetClaimsByPolicyId_ReturnsOk() throws Exception {
        Claim claim = new Claim(37L, new BigDecimal("15000.00"), "APPROVED", "Approved");
        claim.setClaimId(34L);

        when(claimService.getClaimsByPolicyId(37L)).thenReturn(List.of(claim));

        mockMvc.perform(get("/api/v1/claims/policy/37"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].claimId").value(34L))
                .andExpect(jsonPath("$[0].policyId").value(37L));
    }
}
