package com.daena.backend.tier.repository;

import com.daena.backend.tier.model.CustomerProfile;
import com.daena.backend.tier.model.MembershipTier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, UUID> {
    
    Optional<CustomerProfile> findByUserId(UUID userId);
    
    boolean existsByUserId(UUID userId);
    
    List<CustomerProfile> findByTier(MembershipTier tier);
    
    List<CustomerProfile> findByIsVipInvitedTrue();
    
    List<CustomerProfile> findByIsVipEligibleTrueAndIsVipInvitedFalse();
    
    // Find VIP candidates (meet criteria but not yet invited)
    @Query("SELECT cp FROM CustomerProfile cp WHERE " +
           "(cp.annualPurchaseCount >= :minPurchases OR cp.annualSpend >= :minSpend) " +
           "AND cp.isVipInvited = false " +
           "AND cp.tier <> com.daena.backend.tier.model.MembershipTier.VIP " +
           "ORDER BY cp.annualSpend DESC")
    List<CustomerProfile> findVipCandidates(
        @Param("minPurchases") Integer minPurchases,
        @Param("minSpend") BigDecimal minSpend
    );
    
    // Count by tier
    @Query("SELECT cp.tier, COUNT(cp) FROM CustomerProfile cp GROUP BY cp.tier")
    List<Object[]> countByTier();
    
    // Find profiles that need tier recalculation
    @Query("SELECT cp FROM CustomerProfile cp WHERE cp.lastTierCheck < :cutoffDate OR cp.lastTierCheck IS NULL")
    List<CustomerProfile> findProfilesNeedingTierCheck(@Param("cutoffDate") java.time.LocalDate cutoffDate);
    
    // Count customers by specific tier
    long countByTier(MembershipTier tier);
}
