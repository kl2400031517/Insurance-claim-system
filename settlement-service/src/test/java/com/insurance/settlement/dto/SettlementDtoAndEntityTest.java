package com.insurance.settlement.dto;

import com.insurance.settlement.entity.Settlement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SettlementDtoAndEntityTest {

    @Test
    @DisplayName("Settlement Entity: Full getter, setter, constructor verification")
    void testSettlementEntity() {
        Settlement s = new Settlement();
        s.setSettlementId(1L);
        s.setClaimId(10L);
        s.setPolicyId(20L);
        s.setApprovedAmount(new BigDecimal("15000.00"));
        s.setPaymentStatus("SUCCESS");
        LocalDateTime now = LocalDateTime.now();
        s.setProcessedAt(now);

        assertEquals(1L, s.getSettlementId());
        assertEquals(10L, s.getClaimId());
        assertEquals(20L, s.getPolicyId());
        assertEquals(new BigDecimal("15000.00"), s.getApprovedAmount());
        assertEquals("SUCCESS", s.getPaymentStatus());
        assertEquals(now, s.getProcessedAt());

        Settlement paramS = new Settlement(11L, 21L, new BigDecimal("25000.00"), "FAILED");
        assertEquals(11L, paramS.getClaimId());
        assertEquals(21L, paramS.getPolicyId());
        assertEquals(new BigDecimal("25000.00"), paramS.getApprovedAmount());
        assertEquals("FAILED", paramS.getPaymentStatus());
        assertNull(paramS.getProcessedAt());
        paramS.setProcessedAt(now);
        assertEquals(now, paramS.getProcessedAt());
    }

    @Test
    @DisplayName("SettlementRequest: Full getter, setter, constructor verification")
    void testSettlementRequest() {
        SettlementRequest req = new SettlementRequest();
        req.setClaimId(100L);
        req.setPolicyId(200L);
        req.setApprovedAmount(new BigDecimal("8000.00"));
        req.setSimulateFailure(true);

        assertEquals(100L, req.getClaimId());
        assertEquals(200L, req.getPolicyId());
        assertEquals(new BigDecimal("8000.00"), req.getApprovedAmount());
        assertTrue(req.getSimulateFailure());

        SettlementRequest paramReq = new SettlementRequest(101L, 201L, new BigDecimal("9000.00"));
        assertEquals(101L, paramReq.getClaimId());
        assertEquals(201L, paramReq.getPolicyId());
        assertEquals(new BigDecimal("9000.00"), paramReq.getApprovedAmount());
        assertFalse(paramReq.getSimulateFailure());
    }

    @Test
    @DisplayName("DeductCoverageRequest in Settlement Service: Full getter, setter, constructor verification")
    void testDeductCoverageRequest() {
        DeductCoverageRequest req = new DeductCoverageRequest();
        req.setAmount(new BigDecimal("3500.00"));
        assertEquals(new BigDecimal("3500.00"), req.getAmount());

        DeductCoverageRequest paramReq = new DeductCoverageRequest(new BigDecimal("4500.00"));
        assertEquals(new BigDecimal("4500.00"), paramReq.getAmount());
    }
}
