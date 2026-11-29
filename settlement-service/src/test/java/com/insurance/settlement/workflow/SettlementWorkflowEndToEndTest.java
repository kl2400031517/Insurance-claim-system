package com.insurance.settlement.workflow;

import com.insurance.settlement.client.PolicyClient;
import com.insurance.settlement.dto.DeductCoverageRequest;
import com.insurance.settlement.dto.SettlementRequest;
import com.insurance.settlement.entity.Settlement;
import com.insurance.settlement.repository.SettlementRepository;
import com.insurance.settlement.service.SettlementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class SettlementWorkflowEndToEndTest {

    @Autowired
    private SettlementService settlementService;

    @Autowired
    private SettlementRepository settlementRepository;

    @MockBean
    private PolicyClient policyClient;

    @BeforeEach
    void setUp() {
        settlementRepository.deleteAll();
    }

    @Test
    @DisplayName("E2E Settlement Workflow 1: Successful Settlement -> Payment SUCCESS -> Policy Coverage Deducted -> DB Verified")
    void testEndToEnd_SuccessfulSettlementWorkflow() {
        Long claimId = 101L;
        Long policyId = 201L;
        BigDecimal approvedAmount = new BigDecimal("45000.00");

        when(policyClient.deductCoverage(eq(policyId), any(DeductCoverageRequest.class)))
                .thenReturn("Deduction Successful");

        SettlementRequest request = new SettlementRequest(claimId, policyId, approvedAmount);
        request.setSimulateFailure(false);
        Settlement result = settlementService.processSettlement(request);

        assertNotNull(result);
        assertNotNull(result.getSettlementId());
        assertEquals("SUCCESS", result.getPaymentStatus());
        assertEquals(approvedAmount, result.getApprovedAmount());
        assertEquals(claimId, result.getClaimId());
        assertEquals(policyId, result.getPolicyId());

        // Validate actual database record in H2
        Optional<Settlement> dbRecord = settlementRepository.findById(result.getSettlementId());
        assertTrue(dbRecord.isPresent());
        assertEquals("SUCCESS", dbRecord.get().getPaymentStatus());
        assertEquals(approvedAmount, dbRecord.get().getApprovedAmount());
        assertNotNull(dbRecord.get().getProcessedAt());

        // Verify Feign PolicyClient was called for coverage deduction
        verify(policyClient, times(1)).deductCoverage(eq(policyId), any(DeductCoverageRequest.class));
    }

    @Test
    @DisplayName("E2E Settlement Workflow 2: Failed Payment Workflow -> Payment FAILED -> Coverage NOT Deducted -> DB Verified")
    void testEndToEnd_FailedPaymentWorkflow() {
        Long claimId = 102L;
        Long policyId = 202L;
        BigDecimal approvedAmount = new BigDecimal("15000.00");

        SettlementRequest request = new SettlementRequest(claimId, policyId, approvedAmount);
        request.setSimulateFailure(true);
        Settlement result = settlementService.processSettlement(request);

        assertNotNull(result);
        assertEquals("FAILED", result.getPaymentStatus());

        // Validate actual database record in H2
        Optional<Settlement> dbRecord = settlementRepository.findById(result.getSettlementId());
        assertTrue(dbRecord.isPresent());
        assertEquals("FAILED", dbRecord.get().getPaymentStatus());

        // Verify Feign PolicyClient was NEVER called
        verify(policyClient, never()).deductCoverage(any(), any());
    }

    @Test
    @DisplayName("E2E Settlement Workflow 3: Duplicate Settlement Workflow -> Idempotency Guaranteed -> Exactly 1 DB Record")
    void testEndToEnd_DuplicateSettlementWorkflow_Idempotency() {
        Long claimId = 103L;
        Long policyId = 203L;
        BigDecimal approvedAmount = new BigDecimal("30000.00");

        when(policyClient.deductCoverage(eq(policyId), any(DeductCoverageRequest.class)))
                .thenReturn("Deduction Successful");

        // First execution
        SettlementRequest firstRequest = new SettlementRequest(claimId, policyId, approvedAmount);
        firstRequest.setSimulateFailure(false);
        Settlement firstResult = settlementService.processSettlement(firstRequest);
        assertNotNull(firstResult);
        assertEquals("SUCCESS", firstResult.getPaymentStatus());

        // Second duplicate execution
        SettlementRequest secondRequest = new SettlementRequest(claimId, policyId, approvedAmount);
        secondRequest.setSimulateFailure(false);
        Settlement secondResult = settlementService.processSettlement(secondRequest);

        // Verify both returned instances refer to the same settlement ID
        assertEquals(firstResult.getSettlementId(), secondResult.getSettlementId());
        assertEquals(firstResult.getClaimId(), secondResult.getClaimId());

        // Verify exactly one record exists in database
        Optional<Settlement> dbRecord = settlementRepository.findByClaimId(claimId);
        assertTrue(dbRecord.isPresent());
        assertEquals(firstResult.getSettlementId(), dbRecord.get().getSettlementId());

        // Verify PolicyClient was only called once, not twice
        verify(policyClient, times(1)).deductCoverage(eq(policyId), any(DeductCoverageRequest.class));
    }

    @Test
    @DisplayName("E2E Settlement Workflow 4: Policy Service Deduct Failure -> Compensating State FAILED in DB")
    void testEndToEnd_PolicyDeductionFailure_CompensatingState() {
        Long claimId = 104L;
        Long policyId = 204L;
        BigDecimal approvedAmount = new BigDecimal("25000.00");

        doThrow(new RuntimeException("Policy Service Down"))
                .when(policyClient).deductCoverage(eq(policyId), any(DeductCoverageRequest.class));

        SettlementRequest request = new SettlementRequest(claimId, policyId, approvedAmount);
        request.setSimulateFailure(false);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                settlementService.processSettlement(request));
        assertTrue(ex.getMessage().contains("Payment succeeded but coverage deduction failed"));

        // Verify database settlement record reflects FAILED
        Optional<Settlement> dbRecord = settlementRepository.findByClaimId(claimId);
        assertTrue(dbRecord.isPresent());
        assertEquals("FAILED", dbRecord.get().getPaymentStatus());
    }
}

