package com.insurance.policy.service;

import com.insurance.policy.dto.DeductCoverageRequest;
import com.insurance.policy.dto.PolicyCreateRequest;
import com.insurance.policy.dto.PolicyValidationResponse;
import com.insurance.policy.entity.Policy;
import com.insurance.policy.repository.PolicyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PolicyServiceTest {

    @Mock
    private PolicyRepository policyRepository;

    @InjectMocks
    private PolicyService policyService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    // =========================================================================
    // 1. Policy Creation Tests
    // =========================================================================

    @Test
    @DisplayName("Create Policy - Success (Positive Scenario)")
    void testCreatePolicy_Success() {
        PolicyCreateRequest req = new PolicyCreateRequest("USER100", new BigDecimal("500000.00"));
        Policy mockSaved = new Policy("USER100", new BigDecimal("500000.00"));
        mockSaved.setPolicyId(1L);

        when(policyRepository.save(any(Policy.class))).thenReturn(mockSaved);

        Policy created = policyService.createPolicy(req);

        assertNotNull(created);
        assertEquals(1L, created.getPolicyId());
        assertEquals("USER100", created.getUserId());
        assertEquals(new BigDecimal("500000.00"), created.getCoverageAmount());
        assertEquals(new BigDecimal("500000.00"), created.getRemainingCoverage());
        assertEquals("ACTIVE", created.getPolicyStatus());
        verify(policyRepository, times(1)).save(any(Policy.class));
    }

    @Test
    @DisplayName("Create Policy - Null Coverage Amount Throws IllegalArgumentException")
    void testCreatePolicy_NullCoverageAmount_ThrowsException() {
        PolicyCreateRequest req = new PolicyCreateRequest("USER100", null);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> policyService.createPolicy(req));
        assertEquals("Coverage amount must be greater than zero", ex.getMessage());
        verify(policyRepository, never()).save(any());
    }

    @Test
    @DisplayName("Create Policy - Zero Coverage Amount Throws IllegalArgumentException (Boundary Negative)")
    void testCreatePolicy_ZeroCoverageAmount_ThrowsException() {
        PolicyCreateRequest req = new PolicyCreateRequest("USER100", BigDecimal.ZERO);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> policyService.createPolicy(req));
        assertEquals("Coverage amount must be greater than zero", ex.getMessage());
        verify(policyRepository, never()).save(any());
    }

    @Test
    @DisplayName("Create Policy - Negative Coverage Amount Throws IllegalArgumentException (Negative Scenario)")
    void testCreatePolicy_NegativeCoverageAmount_ThrowsException() {
        PolicyCreateRequest req = new PolicyCreateRequest("USER100", new BigDecimal("-1000.00"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> policyService.createPolicy(req));
        assertEquals("Coverage amount must be greater than zero", ex.getMessage());
        verify(policyRepository, never()).save(any());
    }

    // =========================================================================
    // 2. Get Policy By ID Tests
    // =========================================================================

    @Test
    @DisplayName("Get Policy by ID - Found Success (Positive Scenario)")
    void testGetPolicy_Success() {
        Policy policy = new Policy("USER100", new BigDecimal("500000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findById(1L)).thenReturn(Optional.of(policy));

        Policy found = policyService.getPolicy(1L);

        assertNotNull(found);
        assertEquals(1L, found.getPolicyId());
        assertEquals("USER100", found.getUserId());
    }

    @Test
    @DisplayName("Get Policy by ID - Not Found Throws IllegalArgumentException (Negative Scenario)")
    void testGetPolicy_NotFound_ThrowsException() {
        when(policyRepository.findById(999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> policyService.getPolicy(999L));
        assertTrue(ex.getMessage().contains("Policy not found with ID: 999"));
    }

    // =========================================================================
    // 3. Get Policies By User ID Tests
    // =========================================================================

    @Test
    @DisplayName("Get Policies By User ID - Returns Matching Policies")
    void testGetPoliciesByUserId_Found() {
        Policy policy1 = new Policy("alice", new BigDecimal("100000.00"));
        policy1.setPolicyId(1L);
        Policy policy2 = new Policy("alice", new BigDecimal("200000.00"));
        policy2.setPolicyId(2L);

        when(policyRepository.findByUserId("alice")).thenReturn(List.of(policy1, policy2));

        List<Policy> result = policyService.getPoliciesByUserId("alice");

        assertEquals(2, result.size());
        assertEquals("alice", result.get(0).getUserId());
    }

    @Test
    @DisplayName("Get Policies By User ID - No Policies Returns Empty List")
    void testGetPoliciesByUserId_Empty() {
        when(policyRepository.findByUserId("unknown_user")).thenReturn(Collections.emptyList());

        List<Policy> result = policyService.getPoliciesByUserId("unknown_user");

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // =========================================================================
    // 4. Policy Validation For Claim Tests
    // =========================================================================

    @Test
    @DisplayName("Validate Policy - Valid and Sufficient Coverage (Positive Scenario)")
    void testValidatePolicyForClaim_Valid() {
        Policy policy = new Policy("USER100", new BigDecimal("500000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findById(1L)).thenReturn(Optional.of(policy));

        PolicyValidationResponse response = policyService.validatePolicyForClaim(1L, new BigDecimal("200000.00"));

        assertTrue(response.isValid());
        assertEquals("ACTIVE", response.getStatus());
        assertEquals("Policy is valid for claim", response.getReason());
        assertEquals(new BigDecimal("500000.00"), response.getRemainingCoverage());
    }

    @Test
    @DisplayName("Validate Policy - Claim Amount Exactly Equals Remaining Coverage (Boundary Positive)")
    void testValidatePolicyForClaim_ExactBoundary_Valid() {
        Policy policy = new Policy("USER100", new BigDecimal("150000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findById(1L)).thenReturn(Optional.of(policy));

        PolicyValidationResponse response = policyService.validatePolicyForClaim(1L, new BigDecimal("150000.00"));

        assertTrue(response.isValid());
        assertEquals("Policy is valid for claim", response.getReason());
    }

    @Test
    @DisplayName("Validate Policy - Policy Not Found (Negative Scenario)")
    void testValidatePolicyForClaim_PolicyNotFound() {
        when(policyRepository.findById(999L)).thenReturn(Optional.empty());

        PolicyValidationResponse response = policyService.validatePolicyForClaim(999L, new BigDecimal("10000.00"));

        assertFalse(response.isValid());
        assertEquals("NOT_FOUND", response.getStatus());
        assertEquals("Policy does not exist", response.getReason());
        assertEquals(BigDecimal.ZERO, response.getRemainingCoverage());
    }

    @Test
    @DisplayName("Validate Policy - Inactive Policy EXPIRED (Negative Scenario)")
    void testValidatePolicyForClaim_InactivePolicy_Expired() {
        Policy policy = new Policy("USER100", new BigDecimal("500000.00"));
        policy.setPolicyId(1L);
        policy.setPolicyStatus("EXPIRED");

        when(policyRepository.findById(1L)).thenReturn(Optional.of(policy));

        PolicyValidationResponse response = policyService.validatePolicyForClaim(1L, new BigDecimal("10000.00"));

        assertFalse(response.isValid());
        assertEquals("EXPIRED", response.getStatus());
        assertEquals("Policy is not ACTIVE", response.getReason());
    }

    @Test
    @DisplayName("Validate Policy - Inactive Policy CANCELLED (Negative Scenario)")
    void testValidatePolicyForClaim_InactivePolicy_Cancelled() {
        Policy policy = new Policy("USER100", new BigDecimal("500000.00"));
        policy.setPolicyId(1L);
        policy.setPolicyStatus("CANCELLED");

        when(policyRepository.findById(1L)).thenReturn(Optional.of(policy));

        PolicyValidationResponse response = policyService.validatePolicyForClaim(1L, new BigDecimal("10000.00"));

        assertFalse(response.isValid());
        assertEquals("CANCELLED", response.getStatus());
        assertEquals("Policy is not ACTIVE", response.getReason());
    }

    @Test
    @DisplayName("Validate Policy - Null Claim Amount (Negative Scenario)")
    void testValidatePolicyForClaim_NullClaimAmount() {
        Policy policy = new Policy("USER100", new BigDecimal("500000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findById(1L)).thenReturn(Optional.of(policy));

        PolicyValidationResponse response = policyService.validatePolicyForClaim(1L, null);

        assertFalse(response.isValid());
        assertEquals("Claim amount must be positive", response.getReason());
    }

    @Test
    @DisplayName("Validate Policy - Zero Claim Amount (Boundary Negative)")
    void testValidatePolicyForClaim_ZeroClaimAmount() {
        Policy policy = new Policy("USER100", new BigDecimal("500000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findById(1L)).thenReturn(Optional.of(policy));

        PolicyValidationResponse response = policyService.validatePolicyForClaim(1L, BigDecimal.ZERO);

        assertFalse(response.isValid());
        assertEquals("Claim amount must be positive", response.getReason());
    }

    @Test
    @DisplayName("Validate Policy - Negative Claim Amount (Negative Scenario)")
    void testValidatePolicyForClaim_NegativeClaimAmount() {
        Policy policy = new Policy("USER100", new BigDecimal("500000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findById(1L)).thenReturn(Optional.of(policy));

        PolicyValidationResponse response = policyService.validatePolicyForClaim(1L, new BigDecimal("-500.00"));

        assertFalse(response.isValid());
        assertEquals("Claim amount must be positive", response.getReason());
    }

    @Test
    @DisplayName("Validate Policy - Claim Amount Exceeds Remaining Coverage (Negative Scenario)")
    void testValidatePolicyForClaim_ExceedsCoverage() {
        Policy policy = new Policy("USER100", new BigDecimal("100000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findById(1L)).thenReturn(Optional.of(policy));

        PolicyValidationResponse response = policyService.validatePolicyForClaim(1L, new BigDecimal("200000.00"));

        assertFalse(response.isValid());
        assertEquals("Claim amount exceeds remaining coverage", response.getReason());
    }

    // =========================================================================
    // 5. Deduct Coverage Tests
    // =========================================================================

    @Test
    @DisplayName("Deduct Coverage - Partial Deduction Success (Positive Scenario)")
    void testDeductRemainingCoverage_Success() {
        Policy policy = new Policy("USER100", new BigDecimal("500000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findByIdWithLock(1L)).thenReturn(Optional.of(policy));
        when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArguments()[0]);

        Policy updated = policyService.deductRemainingCoverage(1L, new DeductCoverageRequest(new BigDecimal("200000.00")));

        assertEquals(new BigDecimal("300000.00"), updated.getRemainingCoverage());
        verify(policyRepository, times(1)).save(policy);
    }

    @Test
    @DisplayName("Deduct Coverage - Full Deduction Exact Boundary Success")
    void testDeductRemainingCoverage_FullDeduction_BoundarySuccess() {
        Policy policy = new Policy("USER100", new BigDecimal("100000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findByIdWithLock(1L)).thenReturn(Optional.of(policy));
        when(policyRepository.save(any(Policy.class))).thenAnswer(i -> i.getArguments()[0]);

        Policy updated = policyService.deductRemainingCoverage(1L, new DeductCoverageRequest(new BigDecimal("100000.00")));

        assertEquals(0, BigDecimal.ZERO.compareTo(updated.getRemainingCoverage()));
    }

    @Test
    @DisplayName("Deduct Coverage - Policy Not Found Throws IllegalArgumentException")
    void testDeductRemainingCoverage_PolicyNotFound_ThrowsException() {
        when(policyRepository.findByIdWithLock(999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                policyService.deductRemainingCoverage(999L, new DeductCoverageRequest(new BigDecimal("1000.00"))));

        assertTrue(ex.getMessage().contains("Policy not found with ID: 999"));
        verify(policyRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deduct Coverage - Null Deduction Amount Throws IllegalArgumentException")
    void testDeductRemainingCoverage_NullAmount_ThrowsException() {
        Policy policy = new Policy("USER100", new BigDecimal("500000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findByIdWithLock(1L)).thenReturn(Optional.of(policy));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                policyService.deductRemainingCoverage(1L, new DeductCoverageRequest(null)));

        assertEquals("Deduction amount must be positive", ex.getMessage());
        verify(policyRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deduct Coverage - Zero Deduction Amount Throws IllegalArgumentException")
    void testDeductRemainingCoverage_ZeroAmount_ThrowsException() {
        Policy policy = new Policy("USER100", new BigDecimal("500000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findByIdWithLock(1L)).thenReturn(Optional.of(policy));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                policyService.deductRemainingCoverage(1L, new DeductCoverageRequest(BigDecimal.ZERO)));

        assertEquals("Deduction amount must be positive", ex.getMessage());
        verify(policyRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deduct Coverage - Negative Deduction Amount Throws IllegalArgumentException")
    void testDeductRemainingCoverage_NegativeAmount_ThrowsException() {
        Policy policy = new Policy("USER100", new BigDecimal("500000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findByIdWithLock(1L)).thenReturn(Optional.of(policy));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                policyService.deductRemainingCoverage(1L, new DeductCoverageRequest(new BigDecimal("-50.00"))));

        assertEquals("Deduction amount must be positive", ex.getMessage());
        verify(policyRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deduct Coverage - Insufficient Coverage Throws IllegalStateException")
    void testDeductRemainingCoverage_InsufficientCoverage_ThrowsException() {
        Policy policy = new Policy("USER100", new BigDecimal("100000.00"));
        policy.setPolicyId(1L);

        when(policyRepository.findByIdWithLock(1L)).thenReturn(Optional.of(policy));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                policyService.deductRemainingCoverage(1L, new DeductCoverageRequest(new BigDecimal("200000.00"))));

        assertTrue(ex.getMessage().contains("Insufficient remaining coverage"));
        verify(policyRepository, never()).save(any());
    }
}
