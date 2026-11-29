package com.insurance.policy.dto;

import com.insurance.policy.entity.Policy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PolicyDtoAndEntityTest {

    @Test
    @DisplayName("Policy Entity: Full getter, setter, constructor verification")
    void testPolicyEntity() {
        Policy policy = new Policy();
        policy.setPolicyId(10L);
        policy.setUserId("user_abc");
        policy.setCoverageAmount(new BigDecimal("100000.00"));
        policy.setRemainingCoverage(new BigDecimal("80000.00"));
        policy.setPolicyStatus("ACTIVE");
        LocalDateTime now = LocalDateTime.now();
        policy.setCreatedAt(now);

        assertEquals(10L, policy.getPolicyId());
        assertEquals("user_abc", policy.getUserId());
        assertEquals(new BigDecimal("100000.00"), policy.getCoverageAmount());
        assertEquals(new BigDecimal("80000.00"), policy.getRemainingCoverage());
        assertEquals("ACTIVE", policy.getPolicyStatus());
        assertEquals(now, policy.getCreatedAt());

        Policy paramPolicy = new Policy("user_xyz", new BigDecimal("50000.00"));
        assertEquals("user_xyz", paramPolicy.getUserId());
        assertEquals(new BigDecimal("50000.00"), paramPolicy.getCoverageAmount());
        assertEquals(new BigDecimal("50000.00"), paramPolicy.getRemainingCoverage());
        assertEquals("ACTIVE", paramPolicy.getPolicyStatus());
        assertNull(paramPolicy.getCreatedAt());
        paramPolicy.setCreatedAt(now);
        assertEquals(now, paramPolicy.getCreatedAt());
    }

    @Test
    @DisplayName("PolicyValidationResponse: Full getter, setter, constructor verification")
    void testPolicyValidationResponse() {
        PolicyValidationResponse resp = new PolicyValidationResponse();
        resp.setValid(true);
        resp.setPolicyId(37L);
        resp.setStatus("ACTIVE");
        resp.setRemainingCoverage(new BigDecimal("50000.00"));
        resp.setReason("Policy is valid");

        assertTrue(resp.isValid());
        assertEquals(37L, resp.getPolicyId());
        assertEquals("ACTIVE", resp.getStatus());
        assertEquals(new BigDecimal("50000.00"), resp.getRemainingCoverage());
        assertEquals("Policy is valid", resp.getReason());

        PolicyValidationResponse paramResp = new PolicyValidationResponse(
                false, 99L, "NOT_FOUND", BigDecimal.ZERO, "Does not exist");
        assertFalse(paramResp.isValid());
        assertEquals(99L, paramResp.getPolicyId());
        assertEquals("NOT_FOUND", paramResp.getStatus());
        assertEquals(BigDecimal.ZERO, paramResp.getRemainingCoverage());
        assertEquals("Does not exist", paramResp.getReason());
    }

    @Test
    @DisplayName("PolicyCreateRequest: Full getter, setter, constructor verification")
    void testPolicyCreateRequest() {
        PolicyCreateRequest req = new PolicyCreateRequest();
        req.setUserId("client1");
        req.setCoverageAmount(new BigDecimal("200000.00"));

        assertEquals("client1", req.getUserId());
        assertEquals(new BigDecimal("200000.00"), req.getCoverageAmount());

        PolicyCreateRequest paramReq = new PolicyCreateRequest("client2", new BigDecimal("300000.00"));
        assertEquals("client2", paramReq.getUserId());
        assertEquals(new BigDecimal("300000.00"), paramReq.getCoverageAmount());
    }

    @Test
    @DisplayName("DeductCoverageRequest: Full getter, setter, constructor verification")
    void testDeductCoverageRequest() {
        DeductCoverageRequest req = new DeductCoverageRequest();
        req.setAmount(new BigDecimal("1500.00"));
        assertEquals(new BigDecimal("1500.00"), req.getAmount());

        DeductCoverageRequest paramReq = new DeductCoverageRequest(new BigDecimal("2500.00"));
        assertEquals(new BigDecimal("2500.00"), paramReq.getAmount());
    }
}
