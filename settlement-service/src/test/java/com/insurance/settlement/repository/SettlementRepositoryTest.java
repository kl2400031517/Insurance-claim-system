package com.insurance.settlement.repository;

import com.insurance.settlement.entity.Settlement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class SettlementRepositoryTest {

    @Autowired
    private SettlementRepository settlementRepository;

    @Test
    @DisplayName("Repository: Save and findById persists and retrieves settlement correctly")
    void testSaveAndFindById() {
        Settlement settlement = new Settlement(50L, 10L, new BigDecimal("35000.00"), "SUCCESS");
        Settlement saved = settlementRepository.save(settlement);

        assertNotNull(saved.getSettlementId());
        Optional<Settlement> found = settlementRepository.findById(saved.getSettlementId());

        assertTrue(found.isPresent());
        assertEquals(50L, found.get().getClaimId());
        assertEquals(10L, found.get().getPolicyId());
        assertEquals(new BigDecimal("35000.00"), found.get().getApprovedAmount());
        assertEquals("SUCCESS", found.get().getPaymentStatus());
        assertNotNull(found.get().getProcessedAt());
    }

    @Test
    @DisplayName("Repository: findByClaimId retrieves settlement by unique claim ID")
    void testFindByClaimId() {
        Settlement settlement = new Settlement(51L, 11L, new BigDecimal("40000.00"), "FAILED");
        settlementRepository.save(settlement);

        Optional<Settlement> found = settlementRepository.findByClaimId(51L);

        assertTrue(found.isPresent());
        assertEquals(51L, found.get().getClaimId());
        assertEquals("FAILED", found.get().getPaymentStatus());
    }

    @Test
    @DisplayName("Repository: findById returns empty optional for non-existing ID")
    void testFindById_NonExistent() {
        Optional<Settlement> notFound = settlementRepository.findById(999999L);
        assertFalse(notFound.isPresent());
    }

    @Test
    @DisplayName("Repository: Unique constraint on claimId prevents duplicate settlement records")
    void testUniqueClaimIdConstraint() {
        Settlement s1 = new Settlement(60L, 12L, new BigDecimal("10000.00"), "SUCCESS");
        settlementRepository.saveAndFlush(s1);

        Settlement s2 = new Settlement(60L, 12L, new BigDecimal("10000.00"), "SUCCESS");
        assertThrows(DataIntegrityViolationException.class, () -> {
            settlementRepository.saveAndFlush(s2);
        });
    }
}
