package com.insurance.claim.dto;

import com.insurance.claim.entity.Claim;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ClaimDtoAndEntityTest {

    @Test
    @DisplayName("Claim Entity: Full getter, setter, constructor verification")
    void testClaimEntity() {
        Claim claim = new Claim();
        claim.setClaimId(1L);
        claim.setPolicyId(100L);
        claim.setClaimAmount(new BigDecimal("50000.00"));
        claim.setStatus("APPROVED");
        claim.setRemarks("Claim approved");
        LocalDateTime now = LocalDateTime.now();
        claim.setCreatedAt(now);

        assertEquals(1L, claim.getClaimId());
        assertEquals(100L, claim.getPolicyId());
        assertEquals(new BigDecimal("50000.00"), claim.getClaimAmount());
        assertEquals("APPROVED", claim.getStatus());
        assertEquals("Claim approved", claim.getRemarks());
        assertEquals(now, claim.getCreatedAt());

        Claim paramClaim = new Claim(200L, new BigDecimal("25000.00"), "REJECTED", "Coverage exceeded");
        assertEquals(200L, paramClaim.getPolicyId());
        assertEquals(new BigDecimal("25000.00"), paramClaim.getClaimAmount());
        assertEquals("REJECTED", paramClaim.getStatus());
        assertEquals("Coverage exceeded", paramClaim.getRemarks());
        assertNull(paramClaim.getCreatedAt());
        paramClaim.setCreatedAt(now);
        assertEquals(now, paramClaim.getCreatedAt());
    }

    @Test
    @DisplayName("ClaimRequest: Full getter, setter, constructor verification")
    void testClaimRequest() {
        ClaimRequest req = new ClaimRequest();
        req.setPolicyId(50L);
        req.setClaimAmount(new BigDecimal("12000.00"));
        req.setSimulatePaymentFailure(true);

        assertEquals(50L, req.getPolicyId());
        assertEquals(new BigDecimal("12000.00"), req.getClaimAmount());
        assertTrue(req.getSimulatePaymentFailure());

        ClaimRequest paramReq = new ClaimRequest(60L, new BigDecimal("18000.00"));
        assertEquals(60L, paramReq.getPolicyId());
        assertEquals(new BigDecimal("18000.00"), paramReq.getClaimAmount());
        assertFalse(paramReq.getSimulatePaymentFailure());
    }

    @Test
    @DisplayName("ClaimResponse: Full getter, setter, constructor verification")
    void testClaimResponse() {
        Claim claim = new Claim(1L, new BigDecimal("1000.00"), "APPROVED", "OK");
        SettlementResponse settlement = new SettlementResponse();
        settlement.setSettlementId(99L);

        ClaimResponse resp = new ClaimResponse();
        resp.setClaim(claim);
        resp.setSettlement(settlement);

        assertEquals(claim, resp.getClaim());
        assertEquals(settlement, resp.getSettlement());

        ClaimResponse paramResp = new ClaimResponse(claim, settlement);
        assertEquals(claim, paramResp.getClaim());
        assertEquals(settlement, paramResp.getSettlement());
    }

    @Test
    @DisplayName("SettlementRequest and SettlementResponse DTOs: Full getter, setter, constructor verification")
    void testSettlementDtos() {
        SettlementRequest req = new SettlementRequest();
        req.setClaimId(10L);
        req.setPolicyId(20L);
        req.setApprovedAmount(new BigDecimal("5000.00"));
        req.setSimulateFailure(true);

        assertEquals(10L, req.getClaimId());
        assertEquals(20L, req.getPolicyId());
        assertEquals(new BigDecimal("5000.00"), req.getApprovedAmount());
        assertTrue(req.getSimulateFailure());

        SettlementRequest paramReq = new SettlementRequest(11L, 21L, new BigDecimal("7000.00"), false);
        assertEquals(11L, paramReq.getClaimId());
        assertFalse(paramReq.getSimulateFailure());

        SettlementResponse resp = new SettlementResponse();
        resp.setSettlementId(101L);
        resp.setClaimId(10L);
        resp.setPolicyId(20L);
        resp.setApprovedAmount(new BigDecimal("5000.00"));
        resp.setPaymentStatus("SUCCESS");
        LocalDateTime now = LocalDateTime.now();
        resp.setProcessedAt(now);

        assertEquals(101L, resp.getSettlementId());
        assertEquals(10L, resp.getClaimId());
        assertEquals(20L, resp.getPolicyId());
        assertEquals(new BigDecimal("5000.00"), resp.getApprovedAmount());
        assertEquals("SUCCESS", resp.getPaymentStatus());
        assertEquals(now, resp.getProcessedAt());
    }

    @Test
    @DisplayName("PolicyValidationResponse DTO in Claim Service: Full getter, setter, constructor verification")
    void testPolicyValidationResponseDto() {
        PolicyValidationResponse val = new PolicyValidationResponse();
        val.setValid(true);
        val.setPolicyId(1L);
        val.setStatus("ACTIVE");
        val.setRemainingCoverage(new BigDecimal("100000.00"));
        val.setReason("Valid");

        assertTrue(val.isValid());
        assertEquals(1L, val.getPolicyId());
        assertEquals("ACTIVE", val.getStatus());
        assertEquals(new BigDecimal("100000.00"), val.getRemainingCoverage());
        assertEquals("Valid", val.getReason());

        PolicyValidationResponse paramVal = new PolicyValidationResponse(false, 2L, "EXPIRED", BigDecimal.ZERO, "Expired");
        assertFalse(paramVal.isValid());
        assertEquals("EXPIRED", paramVal.getStatus());
    }
}
