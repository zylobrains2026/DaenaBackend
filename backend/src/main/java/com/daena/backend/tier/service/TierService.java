package com.daena.backend.tier.service;

import com.daena.backend.tier.dto.*;
import com.daena.backend.tier.model.CustomerProfile;
import com.daena.backend.tier.model.MembershipTier;

import java.util.List;
import java.util.UUID;

public interface TierService {
    
    /**
     * Get customer profile by user ID, create if doesn't exist
     */
    CustomerProfile getOrCreateProfile(UUID userId);
    
    /**
     * Update customer tier statistics after order completion
     */
    void updateTierStats(UUID userId);
    
    /**
     * Calculate and update user's tier based on current stats
     */
    MembershipTier recalculateTier(UUID userId);

    /**
     * Recalculate tier stats for ALL users (admin batch operation)
     */
    void recalculateAllTiers();
    
    /**
     * Get current tier stats for a user
     */
    TierStatsDTO getTierStats(UUID userId);
    
    /**
     * Get tier progress toward next tier
     */
    TierProgressDTO getTierProgress(UUID userId);
    
    /**
     * Get tier benefits for a user
     */
    TierBenefitsDTO getTierBenefits(UUID userId);
    
    /**
     * Get all tier benefits (public endpoint)
     */
    List<TierBenefitsDTO> getAllTierBenefits();
    
    /**
     * Check if user is eligible for VIP
     */
    VipEligibilityDTO checkVipEligibility(UUID userId);
    
    /**
     * Get list of VIP candidates (admin)
     */
    List<TierStatsDTO> getVipCandidates();
    
    /**
     * Promote user to VIP manually (admin)
     */
    void promoteToVip(UUID userId, UUID adminId, String notes);
    
    /**
     * Revoke VIP status (admin)
     */
    void revokeVip(UUID userId);
    
    /**
     * Check if user can access a product based on tier
     */
    boolean canAccessProduct(UUID userId, MembershipTier requiredTier);
    
    /**
     * Get discount percentage for user
     */
    int getDiscountPercentage(UUID userId);
}
