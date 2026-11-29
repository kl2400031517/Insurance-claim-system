package com.insurance.claim.service;

import com.insurance.claim.client.PolicyClient;
import com.insurance.claim.client.SettlementClient;
import com.insurance.claim.dto.*;
import com.insurance.claim.entity.Claim;
import com.insurance.claim.repository.ClaimRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ClaimServiceTest {

    @Mock
    private ClaimRepository claimRepository;

    @Mock
    private PolicyClient policyClient;

    @Mock
    private SettlementClient settlementClient;

    @InjectMocks
    private ClaimService claimService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    // =========================================================================
    // 1. Submit Claim - Positive Tests
    // =========================================================================

    @Test
    @DisplayName("Submit Claim - Valid, Approved and Settled Successfully (Positive Scenario)")
    void testSubmitClaim_ApprovedAndSettled() {
        ClaimRequest request = new ClaimRequest(1L, new BigDecimal("200000.00"));

        PolicyValidationResponse validResponse = new PolicyValidationResponse();
        validResponse.setValid(true);
        validResponse.setPolicyId(1L);
        validResponse.setRemainingCoverage(new BigDecimal("500000.00"));
        validResponse.setStatus("ACTIVE");
        validResponse.setReason("Policy is valid for claim");

        when(policyClient.validatePolicyForClaim(eq(1L), any(BigDecimal.class))).thenReturn(validResponse);

        Claim mockClaim = new Claim(1L, new BigDecimal("200000.00"), "APPROVED", "Claim validated and approved");
        mockClaim.setClaimId(10L);
        when(claimRepository.save(any(Claim.class))).thenReturn(mockClaim);

        SettlementResponse settlementResponse = new SettlementResponse();
        settlementResponse.setSettlementId(100L);
        settlementResponse.setClaimId(10L);
        settlementResponse.setPolicyId(1L);
        settlementResponse.setApprovedAmount(new BigDecimal("200000.00"));
        settlementResponse.setPaymentStatus("SUCCESS");
        settlementResponse.setProcessedAt(LocalDateTime.now());

        when(settlementClient.processSettlement(any(SettlementRequest.class))).thenReturn(settlementResponse);

        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("APPROVED", response.getClaim().getStatus());
        assertNotNull(response.getSettlement());
        assertEquals("SUCCESS", response.getSettlement().getPaymentStatus());
        assertEquals(new BigDecimal("200000.00"), response.getSettlement().getApprovedAmount());
        verify(claimRepository, times(1)).save(any(Claim.class));
        verify(settlementClient, times(1)).processSettlement(any(SettlementRequest.class));
    }

    @Test
    @DisplayName("Submit Claim - Simulating Payment Failure Flag Passed to Settlement (Positive Control)")
    void testSubmitClaim_SimulatePaymentFailureFlag_PassedToSettlement() {
        ClaimRequest request = new ClaimRequest(1L, new BigDecimal("50000.00"));
        request.setSimulatePaymentFailure(true);

        PolicyValidationResponse validResponse = new PolicyValidationResponse();
        validResponse.setValid(true);
        validResponse.setPolicyId(1L);
        validResponse.setRemainingCoverage(new BigDecimal("100000.00"));

        when(policyClient.validatePolicyForClaim(eq(1L), any(BigDecimal.class))).thenReturn(validResponse);

        Claim mockClaim = new Claim(1L, new BigDecimal("50000.00"), "APPROVED", "Claim validated and approved");
        mockClaim.setClaimId(12L);
        when(claimRepository.save(any(Claim.class))).thenReturn(mockClaim);

        SettlementResponse failedSettlementResponse = new SettlementResponse();
        failedSettlementResponse.setSettlementId(102L);
        failedSettlementResponse.setClaimId(12L);
        failedSettlementResponse.setPaymentStatus("FAILED");

        ArgumentCaptor<SettlementRequest> captor = ArgumentCaptor.forClass(SettlementRequest.class);
        when(settlementClient.processSettlement(captor.capture())).thenReturn(failedSettlementResponse);

        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("APPROVED", response.getClaim().getStatus());
        assertEquals("FAILED", response.getSettlement().getPaymentStatus());
        assertTrue(captor.getValue().getSimulateFailure());
    }

    // =========================================================================
    // 2. Submit Claim - Validation and Negative Input Tests
    // =========================================================================

    @Test
    @DisplayName("Submit Claim - Null Policy ID Throws IllegalArgumentException (Negative Scenario)")
    void testSubmitClaim_NullPolicyId_ThrowsException() {
        ClaimRequest request = new ClaimRequest(null, new BigDecimal("10000.00"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> claimService.submitClaim(request));
        assertEquals("Policy ID is required", ex.getMessage());
        verify(policyClient, never()).validatePolicyForClaim(any(), any());
        verify(claimRepository, never()).save(any());
    }

    @Test
    @DisplayName("Submit Claim - Null Claim Amount Throws IllegalArgumentException (Negative Scenario)")
    void testSubmitClaim_NullClaimAmount_ThrowsException() {
        ClaimRequest request = new ClaimRequest(1L, null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> claimService.submitClaim(request));
        assertEquals("Claim amount must be positive", ex.getMessage());
        verify(policyClient, never()).validatePolicyForClaim(any(), any());
        verify(claimRepository, never()).save(any());
    }

    @Test
    @DisplayName("Submit Claim - Zero Claim Amount Throws IllegalArgumentException (Boundary Negative)")
    void testSubmitClaim_ZeroClaimAmount_ThrowsException() {
        ClaimRequest request = new ClaimRequest(1L, BigDecimal.ZERO);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> claimService.submitClaim(request));
        assertEquals("Claim amount must be positive", ex.getMessage());
        verify(policyClient, never()).validatePolicyForClaim(any(), any());
        verify(claimRepository, never()).save(any());
    }

    @Test
    @DisplayName("Submit Claim - Negative Claim Amount Throws IllegalArgumentException (Negative Scenario)")
    void testSubmitClaim_NegativeClaimAmount_ThrowsException() {
        ClaimRequest request = new ClaimRequest(1L, new BigDecimal("-500.00"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> claimService.submitClaim(request));
        assertEquals("Claim amount must be positive", ex.getMessage());
        verify(policyClient, never()).validatePolicyForClaim(any(), any());
        verify(claimRepository, never()).save(any());
    }

    // =========================================================================
    // 3. Submit Claim - Microservice Failure and Rejection Scenarios
    // =========================================================================

    @Test
    @DisplayName("Submit Claim - Policy Service Communication Failure Throws IllegalStateException")
    void testSubmitClaim_PolicyServiceFailure_ThrowsException() {
        ClaimRequest request = new ClaimRequest(1L, new BigDecimal("10000.00"));

        when(policyClient.validatePolicyForClaim(eq(1L), any(BigDecimal.class)))
                .thenThrow(new RuntimeException("Connection refused to POLICY-SERVICE"));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> claimService.submitClaim(request));
        assertTrue(ex.getMessage().contains("Failed to communicate with Policy Service"));
        verify(claimRepository, never()).save(any());
        verify(settlementClient, never()).processSettlement(any());
    }

    @Test
    @DisplayName("Submit Claim - Policy Validation Returns Null -> Claim REJECTED")
    void testSubmitClaim_PolicyValidationNull_Rejected() {
        ClaimRequest request = new ClaimRequest(1L, new BigDecimal("10000.00"));

        when(policyClient.validatePolicyForClaim(eq(1L), any(BigDecimal.class))).thenReturn(null);

        Claim mockClaim = new Claim(1L, new BigDecimal("10000.00"), "REJECTED", "Policy validation failed");
        mockClaim.setClaimId(15L);
        when(claimRepository.save(any(Claim.class))).thenReturn(mockClaim);

        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("REJECTED", response.getClaim().getStatus());
        assertEquals("Policy validation failed", response.getClaim().getRemarks());
        assertNull(response.getSettlement());
        verify(settlementClient, never()).processSettlement(any());
    }

    @Test
    @DisplayName("Submit Claim - Policy Validation Invalid With Null Reason Defaults Remarks")
    void testSubmitClaim_PolicyValidationInvalid_NullReason_DefaultsReason() {
        ClaimRequest request = new ClaimRequest(1L, new BigDecimal("10000.00"));

        PolicyValidationResponse invalidResponse = new PolicyValidationResponse();
        invalidResponse.setValid(false);
        invalidResponse.setPolicyId(1L);
        invalidResponse.setReason(null);

        when(policyClient.validatePolicyForClaim(eq(1L), any(BigDecimal.class))).thenReturn(invalidResponse);

        Claim mockClaim = new Claim(1L, new BigDecimal("10000.00"), "REJECTED", "Policy validation failed");
        mockClaim.setClaimId(18L);
        when(claimRepository.save(any(Claim.class))).thenReturn(mockClaim);

        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("REJECTED", response.getClaim().getStatus());
        assertEquals("Policy validation failed", response.getClaim().getRemarks());
        assertNull(response.getSettlement());
        verify(settlementClient, never()).processSettlement(any());
    }

    @Test
    @DisplayName("Submit Claim - Claim Exceeds Coverage -> Claim REJECTED (Negative Scenario)")
    void testSubmitClaim_RejectedDueToExceedingCoverage() {
        ClaimRequest request = new ClaimRequest(1L, new BigDecimal("600000.00"));

        PolicyValidationResponse invalidResponse = new PolicyValidationResponse();
        invalidResponse.setValid(false);
        invalidResponse.setPolicyId(1L);
        invalidResponse.setRemainingCoverage(new BigDecimal("500000.00"));
        invalidResponse.setReason("Claim amount exceeds remaining coverage");

        when(policyClient.validatePolicyForClaim(eq(1L), any(BigDecimal.class))).thenReturn(invalidResponse);

        Claim mockClaim = new Claim(1L, new BigDecimal("600000.00"), "REJECTED", "Claim amount exceeds remaining coverage");
        mockClaim.setClaimId(11L);
        when(claimRepository.save(any(Claim.class))).thenReturn(mockClaim);

        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("REJECTED", response.getClaim().getStatus());
        assertEquals("Claim amount exceeds remaining coverage", response.getClaim().getRemarks());
        assertNull(response.getSettlement());
        verify(settlementClient, never()).processSettlement(any());
    }

    @Test
    @DisplayName("Submit Claim - Inactive Policy -> Claim REJECTED (Negative Scenario)")
    void testSubmitClaim_RejectedDueToInactivePolicy() {
        ClaimRequest request = new ClaimRequest(1L, new BigDecimal("5000.00"));

        PolicyValidationResponse invalidResponse = new PolicyValidationResponse();
        invalidResponse.setValid(false);
        invalidResponse.setPolicyId(1L);
        invalidResponse.setStatus("EXPIRED");
        invalidResponse.setReason("Policy is not ACTIVE");

        when(policyClient.validatePolicyForClaim(eq(1L), any(BigDecimal.class))).thenReturn(invalidResponse);

        Claim mockClaim = new Claim(1L, new BigDecimal("5000.00"), "REJECTED", "Policy is not ACTIVE");
        mockClaim.setClaimId(16L);
        when(claimRepository.save(any(Claim.class))).thenReturn(mockClaim);

        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("REJECTED", response.getClaim().getStatus());
        assertEquals("Policy is not ACTIVE", response.getClaim().getRemarks());
        assertNull(response.getSettlement());
        verify(settlementClient, never()).processSettlement(any());
    }

    @Test
    @DisplayName("Submit Claim - Policy Not Found -> Claim REJECTED (Negative Scenario)")
    void testSubmitClaim_RejectedDueToPolicyNotFound() {
        ClaimRequest request = new ClaimRequest(999L, new BigDecimal("5000.00"));

        PolicyValidationResponse invalidResponse = new PolicyValidationResponse();
        invalidResponse.setValid(false);
        invalidResponse.setPolicyId(999L);
        invalidResponse.setStatus("NOT_FOUND");
        invalidResponse.setReason("Policy does not exist");

        when(policyClient.validatePolicyForClaim(eq(999L), any(BigDecimal.class))).thenReturn(invalidResponse);

        Claim mockClaim = new Claim(999L, new BigDecimal("5000.00"), "REJECTED", "Policy does not exist");
        mockClaim.setClaimId(17L);
        when(claimRepository.save(any(Claim.class))).thenReturn(mockClaim);

        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("REJECTED", response.getClaim().getStatus());
        assertEquals("Policy does not exist", response.getClaim().getRemarks());
        assertNull(response.getSettlement());
    }

    @Test
    @DisplayName("Submit Claim - Settlement Failure Handled Gracefully with Remarks Updated")
    void testSubmitClaim_SettlementServiceThrowsException_RemarksUpdated() {
        ClaimRequest request = new ClaimRequest(1L, new BigDecimal("20000.00"));

        PolicyValidationResponse validResponse = new PolicyValidationResponse();
        validResponse.setValid(true);
        validResponse.setPolicyId(1L);
        validResponse.setRemainingCoverage(new BigDecimal("100000.00"));

        when(policyClient.validatePolicyForClaim(eq(1L), any(BigDecimal.class))).thenReturn(validResponse);

        Claim mockClaim = new Claim(1L, new BigDecimal("20000.00"), "APPROVED", "Claim validated and approved");
        mockClaim.setClaimId(20L);
        when(claimRepository.save(any(Claim.class))).thenReturn(mockClaim);

        when(settlementClient.processSettlement(any(SettlementRequest.class)))
                .thenThrow(new RuntimeException("Payment Gateway Timeout"));

        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("APPROVED", response.getClaim().getStatus());
        assertNull(response.getSettlement());
        assertTrue(response.getClaim().getRemarks().contains("Claim APPROVED, but settlement execution encountered an issue"));
        verify(claimRepository, times(2)).save(any(Claim.class));
    }

    // =========================================================================
    // 4. Get Claim By ID and By Policy ID Tests
    // =========================================================================

    @Test
    @DisplayName("Get Claim by ID - Success (Positive Scenario)")
    void testGetClaimById_Success() {
        Claim claim = new Claim(1L, new BigDecimal("50000.00"), "APPROVED", "Claim OK");
        claim.setClaimId(34L);

        when(claimRepository.findById(34L)).thenReturn(Optional.of(claim));

        Claim found = claimService.getClaimById(34L);

        assertNotNull(found);
        assertEquals(34L, found.getClaimId());
        assertEquals(new BigDecimal("50000.00"), found.getClaimAmount());
    }

    @Test
    @DisplayName("Get Claim by ID - Not Found Throws IllegalArgumentException (Negative Scenario)")
    void testGetClaimById_NotFound_ThrowsException() {
        when(claimRepository.findById(999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> claimService.getClaimById(999L));
        assertTrue(ex.getMessage().contains("Claim not found with ID: 999"));
    }

    @Test
    @DisplayName("Get Claims by Policy ID - Returns Matching Claims (Positive Scenario)")
    void testGetClaimsByPolicyId_ReturnsList() {
        Claim c1 = new Claim(37L, new BigDecimal("10000.00"), "APPROVED", "OK");
        c1.setClaimId(1L);
        Claim c2 = new Claim(37L, new BigDecimal("20000.00"), "APPROVED", "OK");
        c2.setClaimId(2L);

        when(claimRepository.findByPolicyId(37L)).thenReturn(List.of(c1, c2));

        List<Claim> claims = claimService.getClaimsByPolicyId(37L);

        assertEquals(2, claims.size());
        assertEquals(37L, claims.get(0).getPolicyId());
    }

    @Test
    @DisplayName("Get Claims by Policy ID - Empty List When None Found")
    void testGetClaimsByPolicyId_EmptyList() {
        when(claimRepository.findByPolicyId(999L)).thenReturn(Collections.emptyList());

        List<Claim> claims = claimService.getClaimsByPolicyId(999L);

        assertNotNull(claims);
        assertTrue(claims.isEmpty());
    }
}
