package com.insurance.policy.repository;

import com.insurance.policy.entity.Policy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class PolicyRepositoryTest {

    @Autowired
    private PolicyRepository policyRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("Repository: Save and findById successfully persists policy")
    void testSaveAndFindById() {
        Policy policy = new Policy("john_doe", new BigDecimal("750000.00"));
        Policy saved = policyRepository.save(policy);

        assertNotNull(saved.getPolicyId());
        Optional<Policy> found = policyRepository.findById(saved.getPolicyId());

        assertTrue(found.isPresent());
        assertEquals("john_doe", found.get().getUserId());
        assertEquals(new BigDecimal("750000.00"), found.get().getCoverageAmount());
        assertEquals(new BigDecimal("750000.00"), found.get().getRemainingCoverage());
        assertEquals("ACTIVE", found.get().getPolicyStatus());
        assertNotNull(found.get().getCreatedAt());
    }

    @Test
    @DisplayName("Repository: findByUserId returns all policies belonging to the user")
    void testFindByUserId() {
        Policy p1 = new Policy("alice_repo", new BigDecimal("100000.00"));
        Policy p2 = new Policy("alice_repo", new BigDecimal("200000.00"));
        Policy p3 = new Policy("bob_repo", new BigDecimal("300000.00"));

        policyRepository.saveAll(List.of(p1, p2, p3));

        List<Policy> alicePolicies = policyRepository.findByUserId("alice_repo");
        assertEquals(2, alicePolicies.size());

        List<Policy> bobPolicies = policyRepository.findByUserId("bob_repo");
        assertEquals(1, bobPolicies.size());

        List<Policy> unknownPolicies = policyRepository.findByUserId("unknown_repo_user");
        assertTrue(unknownPolicies.isEmpty());
    }

    @Test
    @DisplayName("Repository: findByIdWithLock retrieves policy with pessimistic lock")
    void testFindByIdWithLock() {
        Policy policy = new Policy("locked_user", new BigDecimal("50000.00"));
        Policy saved = policyRepository.saveAndFlush(policy);

        Optional<Policy> lockedPolicy = policyRepository.findByIdWithLock(saved.getPolicyId());

        assertTrue(lockedPolicy.isPresent());
        assertEquals("locked_user", lockedPolicy.get().getUserId());
        assertEquals(saved.getPolicyId(), lockedPolicy.get().getPolicyId());
    }

    @Test
    @DisplayName("Repository: findById returns empty optional for non-existing ID")
    void testFindById_NonExistent() {
        Optional<Policy> notFound = policyRepository.findById(999999L);
        assertFalse(notFound.isPresent());
    }
}
