package com.insurance.policy.workflow;

import com.insurance.policy.dto.DeductCoverageRequest;
import com.insurance.policy.dto.PolicyCreateRequest;
import com.insurance.policy.dto.PolicyValidationResponse;
import com.insurance.policy.entity.Policy;
import com.insurance.policy.repository.PolicyRepository;
import com.insurance.policy.service.PolicyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PolicyWorkflowEndToEndTest {

    @Autowired
    private PolicyService policyService;

    @Autowired
    private PolicyRepository policyRepository;

    @BeforeEach
    void setUp() {
        policyRepository.deleteAll();
    }

    @Test
    @DisplayName("E2E Policy Workflow 1: Policy Creation -> Claim Validation -> Coverage Deduction -> DB State Validation")
    void testEndToEnd_PolicyCreationAndDeductionLifecycle() {
        // Step 1: Create Policy with 500,000 coverage
        PolicyCreateRequest createReq = new PolicyCreateRequest("workflow_user_1", new BigDecimal("500000.00"));
        Policy created = policyService.createPolicy(createReq);

        assertNotNull(created);
        assertNotNull(created.getPolicyId());
        assertEquals("workflow_user_1", created.getUserId());
        assertEquals(new BigDecimal("500000.00"), created.getCoverageAmount());
        assertEquals(new BigDecimal("500000.00"), created.getRemainingCoverage());
        assertEquals("ACTIVE", created.getPolicyStatus());

        Long policyId = created.getPolicyId();

        // Step 2: Validate Policy for claim of 150,000 -> Success
        PolicyValidationResponse val1 = policyService.validatePolicyForClaim(policyId, new BigDecimal("150000.00"));
        assertTrue(val1.isValid());
        assertEquals("ACTIVE", val1.getStatus());
        assertEquals("Policy is valid for claim", val1.getReason());

        // Step 3: Deduct 150,000 from Policy
        Policy afterDeduct1 = policyService.deductRemainingCoverage(policyId, new DeductCoverageRequest(new BigDecimal("150000.00")));
        assertEquals(new BigDecimal("350000.00"), afterDeduct1.getRemainingCoverage());

        // Step 4: Verify Database Persistence
        Optional<Policy> dbPolicy1 = policyRepository.findById(policyId);
        assertTrue(dbPolicy1.isPresent());
        assertEquals(new BigDecimal("350000.00"), dbPolicy1.get().getRemainingCoverage());

        // Step 5: Second Claim Deduction of 200,000
        Policy afterDeduct2 = policyService.deductRemainingCoverage(policyId, new DeductCoverageRequest(new BigDecimal("200000.00")));
        assertEquals(new BigDecimal("150000.00"), afterDeduct2.getRemainingCoverage());

        // Step 6: Validate claim exceeding remaining coverage (200,000 > 150,000)
        PolicyValidationResponse val2 = policyService.validatePolicyForClaim(policyId, new BigDecimal("200000.00"));
        assertFalse(val2.isValid());
        assertEquals("Claim amount exceeds remaining coverage", val2.getReason());

        // Step 7: Attempt deduction exceeding coverage -> Exception thrown
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                policyService.deductRemainingCoverage(policyId, new DeductCoverageRequest(new BigDecimal("200000.00"))));
        assertTrue(ex.getMessage().contains("Insufficient remaining coverage"));

        // Step 8: Final DB Check - ensure remaining coverage was NOT modified during failed deduction
        Optional<Policy> dbPolicyFinal = policyRepository.findById(policyId);
        assertTrue(dbPolicyFinal.isPresent());
        assertEquals(new BigDecimal("150000.00"), dbPolicyFinal.get().getRemainingCoverage());
    }

    @Test
    @DisplayName("E2E Policy Workflow 2: Inactive Policy Workflow -> EXPIRED Policy cannot validate claims")
    void testEndToEnd_InactivePolicyWorkflow() {
        PolicyCreateRequest createReq = new PolicyCreateRequest("expired_user", new BigDecimal("100000.00"));
        Policy created = policyService.createPolicy(createReq);

        // Transition policy status to EXPIRED
        created.setPolicyStatus("EXPIRED");
        policyRepository.save(created);

        // Validate claim -> should fail with "Policy is not ACTIVE"
        PolicyValidationResponse val = policyService.validatePolicyForClaim(created.getPolicyId(), new BigDecimal("10000.00"));
        assertFalse(val.isValid());
        assertEquals("EXPIRED", val.getStatus());
        assertEquals("Policy is not ACTIVE", val.getReason());
    }

    @Test
    @DisplayName("E2E Policy Workflow 3: Full Coverage Exhaustion to Zero Boundary")
    void testEndToEnd_FullCoverageExhaustionToZero() {
        PolicyCreateRequest createReq = new PolicyCreateRequest("zero_user", new BigDecimal("50000.00"));
        Policy created = policyService.createPolicy(createReq);

        // Deduct exactly the full coverage amount
        Policy afterDeduct = policyService.deductRemainingCoverage(created.getPolicyId(), new DeductCoverageRequest(new BigDecimal("50000.00")));
        assertEquals(0, BigDecimal.ZERO.compareTo(afterDeduct.getRemainingCoverage()));

        // Now any further claim validation must fail
        PolicyValidationResponse val = policyService.validatePolicyForClaim(created.getPolicyId(), new BigDecimal("1.00"));
        assertFalse(val.isValid());
        assertEquals("Claim amount exceeds remaining coverage", val.getReason());
    }
}

