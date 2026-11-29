package com.insurance.claim.workflow;

import com.insurance.claim.client.PolicyClient;
import com.insurance.claim.client.SettlementClient;
import com.insurance.claim.dto.*;
import com.insurance.claim.entity.Claim;
import com.insurance.claim.repository.ClaimRepository;
import com.insurance.claim.service.ClaimService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class ClaimWorkflowEndToEndTest {

    @Autowired
    private ClaimService claimService;

    @Autowired
    private ClaimRepository claimRepository;

    @MockBean
    private PolicyClient policyClient;

    @MockBean
    private SettlementClient settlementClient;

    @BeforeEach
    void setUp() {
        claimRepository.deleteAll();
    }

    @Test
    @DisplayName("E2E Workflow 1: Successful Claim Submission -> Validation -> Approval -> Settlement -> Payment SUCCESS")
    void testEndToEnd_SuccessfulClaimAndSettlementWorkflow() {
        Long policyId = 101L;
        BigDecimal claimAmount = new BigDecimal("25000.00");

        // Step 1: Simulate Policy Service validation success
        PolicyValidationResponse validPolicyResponse = new PolicyValidationResponse(
                true, policyId, "ACTIVE", new BigDecimal("100000.00"), "Policy is valid for claim");
        when(policyClient.validatePolicyForClaim(eq(policyId), eq(claimAmount))).thenReturn(validPolicyResponse);

        // Step 2: Simulate Settlement Service processing payment success
        when(settlementClient.processSettlement(any(SettlementRequest.class)))
                .thenAnswer(invocation -> {
                    SettlementRequest req = invocation.getArgument(0);
                    SettlementResponse resp = new SettlementResponse();
                    resp.setSettlementId(501L);
                    resp.setClaimId(req.getClaimId());
                    resp.setPolicyId(req.getPolicyId());
                    resp.setApprovedAmount(req.getApprovedAmount());
                    resp.setPaymentStatus("SUCCESS");
                    resp.setProcessedAt(LocalDateTime.now());
                    return resp;
                });

        // Step 3: Trigger Claim Submission via ClaimService
        ClaimRequest request = new ClaimRequest(policyId, claimAmount);
        ClaimResponse response = claimService.submitClaim(request);

        // Step 4: Validate Workflow Output
        assertNotNull(response);
        assertNotNull(response.getClaim());
        assertNotNull(response.getClaim().getClaimId());
        assertEquals("APPROVED", response.getClaim().getStatus());
        assertEquals("Claim validated and approved", response.getClaim().getRemarks());

        assertNotNull(response.getSettlement());
        assertEquals(501L, response.getSettlement().getSettlementId());
        assertEquals("SUCCESS", response.getSettlement().getPaymentStatus());
        assertEquals(claimAmount, response.getSettlement().getApprovedAmount());

        // Step 5: Verify Actual Database Persistence in H2
        Optional<Claim> persistedClaim = claimRepository.findById(response.getClaim().getClaimId());
        assertTrue(persistedClaim.isPresent());
        assertEquals(policyId, persistedClaim.get().getPolicyId());
        assertEquals(claimAmount, persistedClaim.get().getClaimAmount());
        assertEquals("APPROVED", persistedClaim.get().getStatus());
        assertNotNull(persistedClaim.get().getCreatedAt());

        // Step 6: Verify Inter-Service Interactions
        verify(policyClient, times(1)).validatePolicyForClaim(eq(policyId), eq(claimAmount));
        verify(settlementClient, times(1)).processSettlement(any(SettlementRequest.class));
    }

    @Test
    @DisplayName("E2E Workflow 2: Rejected Claim Workflow (Coverage Exceeded) -> Claim REJECTED, No Settlement")
    void testEndToEnd_RejectedClaimDueToExceededCoverage() {
        Long policyId = 102L;
        BigDecimal claimAmount = new BigDecimal("90000.00");

        // Step 1: Simulate Policy Service rejection due to insufficient coverage
        PolicyValidationResponse rejectedPolicyResponse = new PolicyValidationResponse(
                false, policyId, "ACTIVE", new BigDecimal("50000.00"), "Claim amount exceeds remaining coverage");
        when(policyClient.validatePolicyForClaim(eq(policyId), eq(claimAmount))).thenReturn(rejectedPolicyResponse);

        // Step 2: Trigger Claim Submission
        ClaimRequest request = new ClaimRequest(policyId, claimAmount);
        ClaimResponse response = claimService.submitClaim(request);

        // Step 3: Validate Workflow Output
        assertNotNull(response);
        assertNotNull(response.getClaim());
        assertEquals("REJECTED", response.getClaim().getStatus());
        assertEquals("Claim amount exceeds remaining coverage", response.getClaim().getRemarks());
        assertNull(response.getSettlement());

        // Step 4: Verify Actual Database Record
        Optional<Claim> persistedClaim = claimRepository.findById(response.getClaim().getClaimId());
        assertTrue(persistedClaim.isPresent());
        assertEquals("REJECTED", persistedClaim.get().getStatus());
        assertEquals("Claim amount exceeds remaining coverage", persistedClaim.get().getRemarks());

        // Step 5: Verify Settlement Service is NEVER invoked
        verify(settlementClient, never()).processSettlement(any());
    }

    @Test
    @DisplayName("E2E Workflow 3: Failed Payment Workflow -> Claim APPROVED, Settlement FAILED")
    void testEndToEnd_FailedPaymentWorkflow() {
        Long policyId = 103L;
        BigDecimal claimAmount = new BigDecimal("15000.00");

        PolicyValidationResponse validPolicyResponse = new PolicyValidationResponse(
                true, policyId, "ACTIVE", new BigDecimal("50000.00"), "Policy is valid for claim");
        when(policyClient.validatePolicyForClaim(eq(policyId), eq(claimAmount))).thenReturn(validPolicyResponse);

        when(settlementClient.processSettlement(any(SettlementRequest.class)))
                .thenAnswer(invocation -> {
                    SettlementRequest req = invocation.getArgument(0);
                    SettlementResponse resp = new SettlementResponse();
                    resp.setSettlementId(502L);
                    resp.setClaimId(req.getClaimId());
                    resp.setPolicyId(req.getPolicyId());
                    resp.setApprovedAmount(req.getApprovedAmount());
                    resp.setPaymentStatus("FAILED");
                    resp.setProcessedAt(LocalDateTime.now());
                    return resp;
                });

        ClaimRequest request = new ClaimRequest(policyId, claimAmount);
        request.setSimulatePaymentFailure(true);

        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("APPROVED", response.getClaim().getStatus());
        assertNotNull(response.getSettlement());
        assertEquals("FAILED", response.getSettlement().getPaymentStatus());

        // Verify DB record
        Optional<Claim> persisted = claimRepository.findById(response.getClaim().getClaimId());
        assertTrue(persisted.isPresent());
        assertEquals("APPROVED", persisted.get().getStatus());
    }

    @Test
    @DisplayName("E2E Workflow 4: Invalid Policy Workflow -> Non-existent Policy returns REJECTED")
    void testEndToEnd_InvalidPolicyWorkflow() {
        Long invalidPolicyId = 99999L;
        BigDecimal claimAmount = new BigDecimal("5000.00");

        PolicyValidationResponse notFoundResponse = new PolicyValidationResponse(
                false, invalidPolicyId, "NOT_FOUND", BigDecimal.ZERO, "Policy does not exist");
        when(policyClient.validatePolicyForClaim(eq(invalidPolicyId), eq(claimAmount))).thenReturn(notFoundResponse);

        ClaimRequest request = new ClaimRequest(invalidPolicyId, claimAmount);
        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("REJECTED", response.getClaim().getStatus());
        assertEquals("Policy does not exist", response.getClaim().getRemarks());
        assertNull(response.getSettlement());

        Optional<Claim> persisted = claimRepository.findById(response.getClaim().getClaimId());
        assertTrue(persisted.isPresent());
        assertEquals("REJECTED", persisted.get().getStatus());
        verify(settlementClient, never()).processSettlement(any());
    }

    @Test
    @DisplayName("E2E Workflow 5: Inactive Policy Workflow -> Cancelled/Expired Policy returns REJECTED")
    void testEndToEnd_InactivePolicyWorkflow() {
        Long inactivePolicyId = 104L;
        BigDecimal claimAmount = new BigDecimal("5000.00");

        PolicyValidationResponse inactiveResponse = new PolicyValidationResponse(
                false, inactivePolicyId, "CANCELLED", new BigDecimal("50000.00"), "Policy is not ACTIVE");
        when(policyClient.validatePolicyForClaim(eq(inactivePolicyId), eq(claimAmount))).thenReturn(inactiveResponse);

        ClaimRequest request = new ClaimRequest(inactivePolicyId, claimAmount);
        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("REJECTED", response.getClaim().getStatus());
        assertEquals("Policy is not ACTIVE", response.getClaim().getRemarks());
        assertNull(response.getSettlement());

        Optional<Claim> persisted = claimRepository.findById(response.getClaim().getClaimId());
        assertTrue(persisted.isPresent());
        assertEquals("REJECTED", persisted.get().getStatus());
    }

    @Test
    @DisplayName("E2E Workflow 6: Policy Service Communication Failure -> Throws Exception, No Claim Saved")
    void testEndToEnd_PolicyServiceCommunicationFailureWorkflow() {
        Long policyId = 105L;
        BigDecimal claimAmount = new BigDecimal("10000.00");

        when(policyClient.validatePolicyForClaim(eq(policyId), eq(claimAmount)))
                .thenThrow(new RuntimeException("Connection timeout to POLICY-SERVICE"));

        ClaimRequest request = new ClaimRequest(policyId, claimAmount);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                claimService.submitClaim(request));
        assertTrue(ex.getMessage().contains("Failed to communicate with Policy Service"));

        // Verify no claim record was committed
        assertEquals(0, claimRepository.count());
        verify(settlementClient, never()).processSettlement(any());
    }

    @Test
    @DisplayName("E2E Workflow 7: Settlement Service Failure -> Claim Saved as APPROVED with Issue Remarks")
    void testEndToEnd_SettlementServiceFailureWorkflow() {
        Long policyId = 106L;
        BigDecimal claimAmount = new BigDecimal("20000.00");

        PolicyValidationResponse validResponse = new PolicyValidationResponse(
                true, policyId, "ACTIVE", new BigDecimal("100000.00"), "Policy is valid for claim");
        when(policyClient.validatePolicyForClaim(eq(policyId), eq(claimAmount))).thenReturn(validResponse);

        when(settlementClient.processSettlement(any(SettlementRequest.class)))
                .thenThrow(new RuntimeException("Payment Gateway Timeout"));

        ClaimRequest request = new ClaimRequest(policyId, claimAmount);
        ClaimResponse response = claimService.submitClaim(request);

        assertNotNull(response);
        assertEquals("APPROVED", response.getClaim().getStatus());
        assertNull(response.getSettlement());
        assertTrue(response.getClaim().getRemarks().contains("settlement execution encountered an issue"));

        // Verify DB record exists with updated remarks
        Optional<Claim> persisted = claimRepository.findById(response.getClaim().getClaimId());
        assertTrue(persisted.isPresent());
        assertEquals("APPROVED", persisted.get().getStatus());
        assertTrue(persisted.get().getRemarks().contains("settlement execution encountered an issue"));
    }
}
