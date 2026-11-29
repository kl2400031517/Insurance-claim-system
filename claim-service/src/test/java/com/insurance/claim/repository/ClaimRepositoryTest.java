package com.insurance.claim.repository;

import com.insurance.claim.entity.Claim;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class ClaimRepositoryTest {

    @Autowired
    private ClaimRepository claimRepository;

    @Test
    @DisplayName("Repository: Save and findById persists and retrieves claim correctly")
    void testSaveAndFindById() {
        Claim claim = new Claim(100L, new BigDecimal("25000.00"), "APPROVED", "Validated");
        Claim saved = claimRepository.save(claim);

        assertNotNull(saved.getClaimId());
        Optional<Claim> found = claimRepository.findById(saved.getClaimId());

        assertTrue(found.isPresent());
        assertEquals(100L, found.get().getPolicyId());
        assertEquals(new BigDecimal("25000.00"), found.get().getClaimAmount());
        assertEquals("APPROVED", found.get().getStatus());
        assertEquals("Validated", found.get().getRemarks());
        assertNotNull(found.get().getCreatedAt());
    }

    @Test
    @DisplayName("Repository: findByPolicyId returns all claims for the given policy")
    void testFindByPolicyId() {
        Claim c1 = new Claim(200L, new BigDecimal("5000.00"), "APPROVED", "Claim 1");
        Claim c2 = new Claim(200L, new BigDecimal("7500.00"), "REJECTED", "Claim 2");
        Claim c3 = new Claim(201L, new BigDecimal("10000.00"), "APPROVED", "Claim 3");

        claimRepository.saveAll(List.of(c1, c2, c3));

        List<Claim> policy200Claims = claimRepository.findByPolicyId(200L);
        assertEquals(2, policy200Claims.size());

        List<Claim> policy201Claims = claimRepository.findByPolicyId(201L);
        assertEquals(1, policy201Claims.size());

        List<Claim> unknownPolicyClaims = claimRepository.findByPolicyId(99999L);
        assertTrue(unknownPolicyClaims.isEmpty());
    }

    @Test
    @DisplayName("Repository: findById returns empty optional for non-existing ID")
    void testFindById_NonExistent() {
        Optional<Claim> notFound = claimRepository.findById(999999L);
        assertFalse(notFound.isPresent());
    }
}
