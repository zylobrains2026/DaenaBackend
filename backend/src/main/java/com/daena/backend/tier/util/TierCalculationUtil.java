package com.daena.backend.tier.util;

import com.daena.backend.tier.model.CustomerProfile;
import com.daena.backend.tier.model.MembershipTier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;

public class TierCalculationUtil {

    private static final Logger log = LoggerFactory.getLogger(TierCalculationUtil.class);
    
    // Tier thresholds
    private static final BigDecimal LOYAL_MIN_SPEND = new BigDecimal("10000");
    private static final int LOYAL_MIN_PURCHASES = 2;
    
    private static final BigDecimal PREMIUM_MIN_SPEND = new BigDecimal("70000");
    private static final int PREMIUM_MIN_PURCHASES = 6;
    
    private static final BigDecimal VIP_MIN_SPEND = new BigDecimal("300000");
    private static final int VIP_MIN_PURCHASES = 20;
    
    /**
     * Calculate the appropriate tier based on purchase history
     * Algorithm (checks from highest to lowest):
     * 1. VIP invited manually? → VIP
     * 2. Annual: ≥20 purchases OR ≥300k spend? → VIP
     * 3. Annual: ≥6 purchases AND ≥70k spend? → PREMIUM
     * 4. Lifetime: ≥2 purchases AND ≥10k spend? → LOYAL
     * 5. Otherwise → REGULAR
     */
    public static MembershipTier calculateTier(CustomerProfile profile) {
        // 1. Manual VIP invitation is permanent
        if (Boolean.TRUE.equals(profile.getIsVipInvited())) {
            log.debug("User {} is VIP (manual invitation)", profile.getUser().getId());
            return MembershipTier.VIP;
        }
        
        // 2. VIP criteria (OR logic: either spend OR purchases)
        boolean meetsVipSpend = profile.getAnnualSpend().compareTo(VIP_MIN_SPEND) >= 0;
        boolean meetsVipPurchases = profile.getAnnualPurchaseCount() >= VIP_MIN_PURCHASES;
        
        if (meetsVipSpend || meetsVipPurchases) {
            log.debug("User {} qualifies for VIP (annual spend: {}, purchases: {})", 
                profile.getUser().getId(), profile.getAnnualSpend(), profile.getAnnualPurchaseCount());
            return MembershipTier.VIP;
        }
        
        // 3. PREMIUM criteria (AND logic: both spend AND purchases)
        boolean meetsPremiumSpend = profile.getAnnualSpend().compareTo(PREMIUM_MIN_SPEND) >= 0;
        boolean meetsPremiumPurchases = profile.getAnnualPurchaseCount() >= PREMIUM_MIN_PURCHASES;
        
        if (meetsPremiumSpend && meetsPremiumPurchases) {
            log.debug("User {} qualifies for PREMIUM (annual spend: {}, purchases: {})", 
                profile.getUser().getId(), profile.getAnnualSpend(), profile.getAnnualPurchaseCount());
            return MembershipTier.PREMIUM;
        }
        
        // 4. LOYAL criteria (AND logic: both spend AND purchases)
        boolean meetsLoyalSpend = profile.getLifetimeSpend().compareTo(LOYAL_MIN_SPEND) >= 0;
        boolean meetsLoyalPurchases = profile.getPurchaseCount() >= LOYAL_MIN_PURCHASES;
        
        if (meetsLoyalSpend && meetsLoyalPurchases) {
            log.debug("User {} qualifies for LOYAL (lifetime spend: {}, purchases: {})", 
                profile.getUser().getId(), profile.getLifetimeSpend(), profile.getPurchaseCount());
            return MembershipTier.LOYAL;
        }
        
        // 5. Default to REGULAR
        log.debug("User {} remains REGULAR", profile.getUser().getId());
        return MembershipTier.REGULAR;
    }
    
    /**
     * Calculate VIP eligibility (OR logic)
     */
    public static boolean isVipEligible(CustomerProfile profile) {
        boolean meetsSpend = profile.getAnnualSpend().compareTo(VIP_MIN_SPEND) >= 0;
        boolean meetsPurchases = profile.getAnnualPurchaseCount() >= VIP_MIN_PURCHASES;
        return meetsSpend || meetsPurchases;
    }
    
    /**
     * Calculate progress percentage toward next tier
     */
    public static int calculateProgressPercentage(CustomerProfile profile, MembershipTier nextTier) {
        MembershipTier currentTier = profile.getTier();
        
        if (currentTier == MembershipTier.VIP) {
            return 100; // Already at highest tier
        }
        
        switch (nextTier) {
            case LOYAL:
                // AND logic: use minimum of both progress
                int spendProgress = calculatePercentage(profile.getLifetimeSpend(), LOYAL_MIN_SPEND);
                int purchaseProgress = (profile.getPurchaseCount() * 100) / LOYAL_MIN_PURCHASES;
                return Math.min(spendProgress, purchaseProgress);
                
            case PREMIUM:
                // AND logic: use minimum of both progress
                spendProgress = calculatePercentage(profile.getAnnualSpend(), PREMIUM_MIN_SPEND);
                purchaseProgress = (profile.getAnnualPurchaseCount() * 100) / PREMIUM_MIN_PURCHASES;
                return Math.min(spendProgress, purchaseProgress);
                
            case VIP:
                // OR logic: use maximum of both progress
                spendProgress = calculatePercentage(profile.getAnnualSpend(), VIP_MIN_SPEND);
                purchaseProgress = (profile.getAnnualPurchaseCount() * 100) / VIP_MIN_PURCHASES;
                return Math.max(spendProgress, purchaseProgress);
                
            default:
                return 0;
        }
    }
    
    /**
     * Calculate NPR amount needed to reach next tier
     */
    public static BigDecimal calculateAmountNeeded(CustomerProfile profile, MembershipTier nextTier) {
        switch (nextTier) {
            case LOYAL:
                BigDecimal loyalNeeded = LOYAL_MIN_SPEND.subtract(profile.getLifetimeSpend());
                return loyalNeeded.max(BigDecimal.ZERO);
                
            case PREMIUM:
                BigDecimal premiumNeeded = PREMIUM_MIN_SPEND.subtract(profile.getAnnualSpend());
                return premiumNeeded.max(BigDecimal.ZERO);
                
            case VIP:
                BigDecimal vipNeeded = VIP_MIN_SPEND.subtract(profile.getAnnualSpend());
                return vipNeeded.max(BigDecimal.ZERO);
                
            default:
                return BigDecimal.ZERO;
        }
    }
    
    /**
     * Calculate purchases needed to reach next tier
     */
    public static int calculatePurchasesNeeded(CustomerProfile profile, MembershipTier nextTier) {
        switch (nextTier) {
            case LOYAL:
                return Math.max(0, LOYAL_MIN_PURCHASES - profile.getPurchaseCount());
                
            case PREMIUM:
                return Math.max(0, PREMIUM_MIN_PURCHASES - profile.getAnnualPurchaseCount());
                
            case VIP:
                return Math.max(0, VIP_MIN_PURCHASES - profile.getAnnualPurchaseCount());
                
            default:
                return 0;
        }
    }
    
    /**
     * Get the next tier for a customer
     */
    public static MembershipTier getNextTier(MembershipTier currentTier) {
        switch (currentTier) {
            case REGULAR:
                return MembershipTier.LOYAL;
            case LOYAL:
                return MembershipTier.PREMIUM;
            case PREMIUM:
                return MembershipTier.VIP;
            case VIP:
                return null; // Already at highest tier
            default:
                return MembershipTier.LOYAL;
        }
    }
    
    // ── Helper methods ────────────────────────────────────────────────────
    
    private static int calculatePercentage(BigDecimal current, BigDecimal target) {
        if (target.compareTo(BigDecimal.ZERO) == 0) {
            return 100;
        }
        BigDecimal percentage = current.multiply(BigDecimal.valueOf(100)).divide(target, 0, java.math.RoundingMode.HALF_UP);
        return Math.min(100, percentage.intValue());
    }
    
    private TierCalculationUtil() {
        // Utility class
    }
}
