package com.insurance.settlement.service;

import com.insurance.settlement.client.PolicyClient;
import com.insurance.settlement.dto.DeductCoverageRequest;
import com.insurance.settlement.dto.SettlementRequest;
import com.insurance.settlement.entity.Settlement;
import com.insurance.settlement.repository.SettlementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class SettlementServiceTest {

    @Mock
    private SettlementRepository settlementRepository;

    @Mock
    private PolicyClient policyClient;

    @InjectMocks
    private SettlementService settlementService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    // =========================================================================
    // 1. Process Settlement Tests (Positive & Negative)
    // =========================================================================

    @Test
    @DisplayName("Process Settlement - Successful Payment Deducts Coverage (Positive Scenario)")
    void testProcessSettlement_SuccessfulPayment_DeductsCoverage() {
        SettlementRequest req = new SettlementRequest(10L, 1L, new BigDecimal("200000.00"));
        req.setSimulateFailure(false);

        Settlement mockSaved = new Settlement(10L, 1L, new BigDecimal("200000.00"), "SUCCESS");
        mockSaved.setSettlementId(100L);

        when(settlementRepository.findByClaimId(10L)).thenReturn(Optional.empty());
        when(settlementRepository.save(any(Settlement.class))).thenReturn(mockSaved);

        Settlement result = settlementService.processSettlement(req);

        assertNotNull(result);
        assertEquals(100L, result.getSettlementId());
        assertEquals("SUCCESS", result.getPaymentStatus());
        assertEquals(new BigDecimal("200000.00"), result.getApprovedAmount());
        verify(policyClient, times(1)).deductCoverage(eq(1L), any(DeductCoverageRequest.class));
        verify(settlementRepository, times(1)).save(any(Settlement.class));
    }

    @Test
    @DisplayName("Process Settlement - Payment Failure Does NOT Deduct Coverage (Negative Scenario)")
    void testProcessSettlement_PaymentFailure_DoesNotDeductCoverage() {
        SettlementRequest req = new SettlementRequest(10L, 1L, new BigDecimal("200000.00"));
        req.setSimulateFailure(true);

        Settlement mockSaved = new Settlement(10L, 1L, new BigDecimal("200000.00"), "FAILED");
        mockSaved.setSettlementId(101L);

        when(settlementRepository.findByClaimId(10L)).thenReturn(Optional.empty());
        when(settlementRepository.save(any(Settlement.class))).thenReturn(mockSaved);

        Settlement result = settlementService.processSettlement(req);

        assertNotNull(result);
        assertEquals(101L, result.getSettlementId());
        assertEquals("FAILED", result.getPaymentStatus());
        verify(policyClient, never()).deductCoverage(any(), any());
    }

    @Test
    @DisplayName("Process Settlement - Duplicate Request Returns Existing Settlement Idempotently")
    void testProcessSettlement_ExistingSettlement_IdempotentDuplicateReturnsExisting() {
        Settlement existing = new Settlement(10L, 1L, new BigDecimal("200000.00"), "SUCCESS");
        existing.setSettlementId(50L);

        when(settlementRepository.findByClaimId(10L)).thenReturn(Optional.of(existing));

        SettlementRequest req = new SettlementRequest(10L, 1L, new BigDecimal("200000.00"));
        Settlement result = settlementService.processSettlement(req);

        assertNotNull(result);
        assertEquals(50L, result.getSettlementId());
        assertEquals("SUCCESS", result.getPaymentStatus());
        verify(settlementRepository, never()).save(any());
        verify(policyClient, never()).deductCoverage(any(), any());
    }

    @Test
    @DisplayName("Process Settlement - Null Approved Amount Throws IllegalArgumentException")
    void testProcessSettlement_NullApprovedAmount_ThrowsException() {
        SettlementRequest req = new SettlementRequest(10L, 1L, null);
        when(settlementRepository.findByClaimId(10L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> settlementService.processSettlement(req));
        assertEquals("Approved settlement amount must be positive", ex.getMessage());
        verify(settlementRepository, never()).save(any());
        verify(policyClient, never()).deductCoverage(any(), any());
    }

    @Test
    @DisplayName("Process Settlement - Zero Approved Amount Throws IllegalArgumentException (Boundary Negative)")
    void testProcessSettlement_ZeroApprovedAmount_ThrowsException() {
        SettlementRequest req = new SettlementRequest(10L, 1L, BigDecimal.ZERO);
        when(settlementRepository.findByClaimId(10L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> settlementService.processSettlement(req));
        assertEquals("Approved settlement amount must be positive", ex.getMessage());
        verify(settlementRepository, never()).save(any());
    }

    @Test
    @DisplayName("Process Settlement - Negative Approved Amount Throws IllegalArgumentException (Negative Scenario)")
    void testProcessSettlement_NegativeApprovedAmount_ThrowsException() {
        SettlementRequest req = new SettlementRequest(10L, 1L, new BigDecimal("-100.00"));
        when(settlementRepository.findByClaimId(10L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> settlementService.processSettlement(req));
        assertEquals("Approved settlement amount must be positive", ex.getMessage());
        verify(settlementRepository, never()).save(any());
    }

    @Test
    @DisplayName("Process Settlement - Policy Deduction Failure Updates Settlement to FAILED and Throws Exception")
    void testProcessSettlement_PolicyDeductFails_SettlementMarkedFailedAndThrowsException() {
        SettlementRequest req = new SettlementRequest(10L, 1L, new BigDecimal("200000.00"));
        req.setSimulateFailure(false);

        Settlement initialSettlement = new Settlement(10L, 1L, new BigDecimal("200000.00"), "SUCCESS");
        initialSettlement.setSettlementId(105L);

        when(settlementRepository.findByClaimId(10L)).thenReturn(Optional.empty());
        when(settlementRepository.save(any(Settlement.class))).thenReturn(initialSettlement);
        doThrow(new RuntimeException("Policy Service Unreachable"))
                .when(policyClient).deductCoverage(eq(1L), any(DeductCoverageRequest.class));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> settlementService.processSettlement(req));
        assertTrue(ex.getMessage().contains("Payment succeeded but coverage deduction failed"));
        assertEquals("FAILED", initialSettlement.getPaymentStatus());
        verify(settlementRepository, times(2)).save(any(Settlement.class));
    }

    // =========================================================================
    // 2. Get Settlement By ID and By Claim ID Tests
    // =========================================================================

    @Test
    @DisplayName("Get Settlement by ID - Found Success (Positive Scenario)")
    void testGetSettlementById_Success() {
        Settlement settlement = new Settlement(10L, 1L, new BigDecimal("15000.00"), "SUCCESS");
        settlement.setSettlementId(1L);

        when(settlementRepository.findById(1L)).thenReturn(Optional.of(settlement));

        Settlement found = settlementService.getSettlementById(1L);

        assertNotNull(found);
        assertEquals(1L, found.getSettlementId());
        assertEquals("SUCCESS", found.getPaymentStatus());
    }

    @Test
    @DisplayName("Get Settlement by ID - Not Found Throws IllegalArgumentException (Negative Scenario)")
    void testGetSettlementById_NotFound_ThrowsException() {
        when(settlementRepository.findById(999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> settlementService.getSettlementById(999L));
        assertTrue(ex.getMessage().contains("Settlement not found with ID: 999"));
    }

    @Test
    @DisplayName("Get Settlement by Claim ID - Found Success (Positive Scenario)")
    void testGetSettlementByClaimId_Success() {
        Settlement settlement = new Settlement(34L, 37L, new BigDecimal("15000.00"), "SUCCESS");
        settlement.setSettlementId(1L);

        when(settlementRepository.findByClaimId(34L)).thenReturn(Optional.of(settlement));

        Settlement found = settlementService.getSettlementByClaimId(34L);

        assertNotNull(found);
        assertEquals(34L, found.getClaimId());
        assertEquals(1L, found.getSettlementId());
    }

    @Test
    @DisplayName("Get Settlement by Claim ID - Not Found Throws IllegalArgumentException (Negative Scenario)")
    void testGetSettlementByClaimId_NotFound_ThrowsException() {
        when(settlementRepository.findByClaimId(999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> settlementService.getSettlementByClaimId(999L));
        assertTrue(ex.getMessage().contains("Settlement not found for claim ID: 999"));
    }
}
