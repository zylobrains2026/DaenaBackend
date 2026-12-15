package com.daena.backend.tier.service.impl;

import com.daena.backend.entity.User;
import com.daena.backend.order.repository.OrderRepository;
import com.daena.backend.repository.UserRepository;
import com.daena.backend.tier.dto.*;
import com.daena.backend.tier.model.CustomerProfile;
import com.daena.backend.tier.model.MembershipTier;
import com.daena.backend.tier.model.VipInvitation;
import com.daena.backend.tier.repository.CustomerProfileRepository;
import com.daena.backend.tier.repository.VipInvitationRepository;
import com.daena.backend.tier.service.TierService;
import com.daena.backend.tier.util.TierCalculationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class TierServiceImpl implements TierService {

    private static final Logger log = LoggerFactory.getLogger(TierServiceImpl.class);

    @Autowired
    private CustomerProfileRepository profileRepository;

    @Autowired
    private VipInvitationRepository invitationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Override
    public CustomerProfile getOrCreateProfile(UUID userId) {
        return profileRepository.findByUserId(userId)
            .orElseGet(() -> createNewProfile(userId));
    }

    @Override
    public void updateTierStats(UUID userId) {
        CustomerProfile profile = getOrCreateProfile(userId);

        java.time.LocalDateTime oneYearAgo = java.time.LocalDateTime.now().minusYears(1);

        // Calculate real stats from orders table
        int lifetimePurchases   = orderRepository.countSucceededByUserId(userId);
        BigDecimal lifetimeSpend = orderRepository.sumSucceededTotalByUserId(userId);
        int annualPurchases     = orderRepository.countSucceededByUserIdSince(userId, oneYearAgo);
        BigDecimal annualSpend  = orderRepository.sumSucceededTotalByUserIdSince(userId, oneYearAgo);

        profile.setPurchaseCount(lifetimePurchases);
        profile.setLifetimeSpend(lifetimeSpend);
        profile.setAnnualPurchaseCount(annualPurchases);
        profile.setAnnualSpend(annualSpend);

        // Set tier anniversary on first order
        if (profile.getTierAnniversaryDate() == null && lifetimePurchases > 0) {
            profile.setTierAnniversaryDate(java.time.LocalDate.now());
        }
        profile.setLastTierCheck(java.time.LocalDate.now());

        // Recalculate tier
        MembershipTier newTier = TierCalculationUtil.calculateTier(profile);
        if (newTier != profile.getTier()) {
            log.info("Tier changed for user {}: {} -> {}", userId, profile.getTier(), newTier);
            profile.setTier(newTier);
            profile.setTierUpdatedAt(java.time.LocalDateTime.now());
        }

        // Check VIP eligibility
        boolean wasEligible = profile.getIsVipEligible();
        boolean isEligible  = TierCalculationUtil.isVipEligible(profile);
        profile.setIsVipEligible(isEligible);

        // Create VIP invitation if newly eligible
        if (isEligible && !wasEligible && !profile.getIsVipInvited()) {
            createVipInvitation(profile, "criteria");
        }

        profileRepository.save(profile);
        log.info("Tier stats updated for user {}: tier={} lifetimeSpend={} lifetimePurchases={} annualSpend={} annualPurchases={}",
            userId, profile.getTier(), lifetimeSpend, lifetimePurchases, annualSpend, annualPurchases);
    }

    @Override
    public MembershipTier recalculateTier(UUID userId) {
        CustomerProfile profile = getOrCreateProfile(userId);
        MembershipTier newTier = TierCalculationUtil.calculateTier(profile);
        
        if (newTier != profile.getTier()) {
            profile.setTier(newTier);
            profile.setTierUpdatedAt(LocalDateTime.now());
            profileRepository.save(profile);
        }
        
        return newTier;
    }

    @Override
    public void recalculateAllTiers() {
        List<CustomerProfile> allProfiles = profileRepository.findAll();
        log.info("Recalculating tier stats for {} users", allProfiles.size());
        int updated = 0;
        for (CustomerProfile profile : allProfiles) {
            try {
                updateTierStats(profile.getUser().getId());
                updated++;
            } catch (Exception e) {
                log.error("Failed to recalculate tier for user {}: {}", profile.getUser().getId(), e.getMessage());
            }
        }
        log.info("Tier recalculation complete: {}/{} users updated", updated, allProfiles.size());
    }

    @Override
    @Transactional(readOnly = true)
    public TierStatsDTO getTierStats(UUID userId) {
        CustomerProfile profile = getOrCreateProfile(userId);
        MembershipTier nextTier = TierCalculationUtil.getNextTier(profile.getTier());
        
        TierStatsDTO stats = new TierStatsDTO();
        stats.setTier(profile.getTier().name().toLowerCase());
        stats.setDisplayName(profile.getTier().getDisplayName());
        stats.setAnnualSpend(profile.getAnnualSpend());
        stats.setLifetimeSpend(profile.getLifetimeSpend());
        stats.setPurchaseCount(profile.getPurchaseCount());
        stats.setAnnualPurchaseCount(profile.getAnnualPurchaseCount());
        stats.setNextTier(nextTier != null ? nextTier.name().toLowerCase() : null);
        stats.setAmountNeeded(nextTier != null ? TierCalculationUtil.calculateAmountNeeded(profile, nextTier) : BigDecimal.ZERO);
        stats.setPurchasesNeeded(nextTier != null ? TierCalculationUtil.calculatePurchasesNeeded(profile, nextTier) : 0);
        stats.setTierAnniversaryDate(profile.getTierAnniversaryDate());
        stats.setIsVipInvited(profile.getIsVipInvited());
        stats.setIsVipEligible(profile.getIsVipEligible());
        return stats;
    }

    @Override
    @Transactional(readOnly = true)
    public TierProgressDTO getTierProgress(UUID userId) {
        CustomerProfile profile = getOrCreateProfile(userId);
        MembershipTier currentTier = profile.getTier();
        MembershipTier nextTier = TierCalculationUtil.getNextTier(currentTier);
        
        if (nextTier == null) {
            // Already at max tier
            TierProgressDTO progress = new TierProgressDTO();
            progress.setCurrentTier(currentTier.name().toLowerCase());
            progress.setCurrentTierDisplay(currentTier.getDisplayName());
            progress.setNextTier(null);
            progress.setNextTierDisplay(null);
            progress.setProgressPercentage(100);
            progress.setAmountNeeded(BigDecimal.ZERO);
            progress.setPurchasesNeeded(0);
            progress.setCurrentSpend(profile.getAnnualSpend());
            progress.setCurrentPurchases(profile.getAnnualPurchaseCount());
            return progress;
        }
        
        int progressPercentage = TierCalculationUtil.calculateProgressPercentage(profile, nextTier);
        BigDecimal amountNeeded = TierCalculationUtil.calculateAmountNeeded(profile, nextTier);
        int purchasesNeeded = TierCalculationUtil.calculatePurchasesNeeded(profile, nextTier);
        
        TierProgressDTO progress = new TierProgressDTO();
        progress.setCurrentTier(currentTier.name().toLowerCase());
        progress.setCurrentTierDisplay(currentTier.getDisplayName());
        progress.setNextTier(nextTier.name().toLowerCase());
        progress.setNextTierDisplay(nextTier.getDisplayName());
        progress.setProgressPercentage(progressPercentage);
        progress.setAmountNeeded(amountNeeded);
        progress.setPurchasesNeeded(purchasesNeeded);
        progress.setCurrentSpend(profile.getAnnualSpend());
        progress.setCurrentPurchases(profile.getAnnualPurchaseCount());
        return progress;
    }

    @Override
    @Transactional(readOnly = true)
    public TierBenefitsDTO getTierBenefits(UUID userId) {
        CustomerProfile profile = getOrCreateProfile(userId);
        return buildTierBenefits(profile.getTier());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TierBenefitsDTO> getAllTierBenefits() {
        List<TierBenefitsDTO> benefits = new ArrayList<>();
        for (MembershipTier tier : MembershipTier.values()) {
            benefits.add(buildTierBenefits(tier));
        }
        return benefits;
    }

    @Override
    @Transactional(readOnly = true)
    public VipEligibilityDTO checkVipEligibility(UUID userId) {
        CustomerProfile profile = getOrCreateProfile(userId);
        
        boolean meetsSpend = profile.getAnnualSpend().compareTo(new BigDecimal("300000")) >= 0;
        boolean meetsPurchases = profile.getAnnualPurchaseCount() >= 20;
        boolean eligible = meetsSpend || meetsPurchases;
        
        VipInvitation invitation = invitationRepository.findPendingInvitationByUserId(userId).orElse(null);
        
        VipEligibilityDTO eligibility = new VipEligibilityDTO();
        eligibility.setEligible(eligible);
        eligibility.setAnnualSpend(profile.getAnnualSpend());
        eligibility.setAnnualPurchases(profile.getAnnualPurchaseCount());
        eligibility.setMeetsSpendCriteria(meetsSpend);
        eligibility.setMeetsPurchaseCriteria(meetsPurchases);
        eligibility.setInvitationSent(invitation != null);
        eligibility.setInvitationId(invitation != null ? invitation.getId().toString() : null);
        eligibility.setInvitationType(invitation != null ? invitation.getInvitationType() : null);
        return eligibility;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TierStatsDTO> getVipCandidates() {
        List<CustomerProfile> candidates = profileRepository.findVipCandidates(20, new BigDecimal("300000"));
        
        List<TierStatsDTO> result = new ArrayList<>();
        for (CustomerProfile profile : candidates) {
            TierStatsDTO stats = new TierStatsDTO();
            stats.setTier(profile.getTier().name().toLowerCase());
            stats.setDisplayName(profile.getTier().getDisplayName());
            stats.setAnnualSpend(profile.getAnnualSpend());
            stats.setLifetimeSpend(profile.getLifetimeSpend());
            stats.setPurchaseCount(profile.getPurchaseCount());
            stats.setAnnualPurchaseCount(profile.getAnnualPurchaseCount());
            stats.setIsVipInvited(profile.getIsVipInvited());
            stats.setIsVipEligible(profile.getIsVipEligible());
            result.add(stats);
        }
        
        return result;
    }

    @Override
    public void promoteToVip(UUID userId, UUID adminId, String notes) {
        CustomerProfile profile = getOrCreateProfile(userId);
        User admin = userRepository.findById(adminId)
            .orElseThrow(() -> new RuntimeException("Admin not found"));
        
        // Set VIP status
        profile.setTier(MembershipTier.VIP);
        profile.setIsVipInvited(true);
        profile.setVipInviteType("manual");
        profile.setTierUpdatedAt(LocalDateTime.now());
        profileRepository.save(profile);
        
        // Create invitation record
        createManualVipInvitation(profile, admin, notes);
        
        log.info("User {} promoted to VIP by admin {}", userId, adminId);
    }

    @Override
    public void revokeVip(UUID userId) {
        CustomerProfile profile = getOrCreateProfile(userId);
        
        profile.setIsVipInvited(false);
        profile.setVipInviteType(null);
        
        // Recalculate tier based on purchase history
        MembershipTier newTier = TierCalculationUtil.calculateTier(profile);
        profile.setTier(newTier);
        profile.setTierUpdatedAt(LocalDateTime.now());
        
        profileRepository.save(profile);
        
        log.info("VIP status revoked for user {}. New tier: {}", userId, newTier);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canAccessProduct(UUID userId, MembershipTier requiredTier) {
        CustomerProfile profile = getOrCreateProfile(userId);
        return profile.getTier().isHigherOrEqualTo(requiredTier);
    }

    @Override
    @Transactional(readOnly = true)
    public int getDiscountPercentage(UUID userId) {
        CustomerProfile profile = getOrCreateProfile(userId);
        return profile.getDiscountPercentage();
    }

    // ── Private helper methods ────────────────────────────────────────────

    private CustomerProfile createNewProfile(UUID userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found: " + userId));
        
        CustomerProfile profile = CustomerProfile.builder()
            .user(user)
            .tier(MembershipTier.REGULAR)
            .lifetimeSpend(BigDecimal.ZERO)
            .annualSpend(BigDecimal.ZERO)
            .purchaseCount(0)
            .annualPurchaseCount(0)
            .isVipInvited(false)
            .isVipEligible(false)
            .emailNotifications(true)
            .smsNotifications(false)
            .marketingEmails(false)
            .preferredLanguage("en")
            .build();
        
        return profileRepository.save(profile);
    }

    private void createVipInvitation(CustomerProfile profile, String type) {
        // Check if invitation already exists
        boolean exists = invitationRepository.existsByUserIdAndStatus(
            profile.getUser().getId(), 
            VipInvitation.InvitationStatus.PENDING
        );
        
        if (exists) {
            log.debug("VIP invitation already exists for user {}", profile.getUser().getId());
            return;
        }
        
        VipInvitation invitation = VipInvitation.builder()
            .user(profile.getUser())
            .invitationType(type)
            .status(VipInvitation.InvitationStatus.PENDING)
            .build();
        
        invitationRepository.save(invitation);
        log.info("Created {} VIP invitation for user {}", type, profile.getUser().getId());
    }

    private void createManualVipInvitation(CustomerProfile profile, User admin, String notes) {
        VipInvitation invitation = VipInvitation.builder()
            .user(profile.getUser())
            .invitationType("manual")
            .invitedBy(admin)
            .notes(notes)
            .status(VipInvitation.InvitationStatus.ACCEPTED)
            .acceptedAt(LocalDateTime.now())
            .build();
        
        invitationRepository.save(invitation);
    }

    private TierBenefitsDTO buildTierBenefits(MembershipTier tier) {
        TierBenefitsDTO.BenefitDetails details = new TierBenefitsDTO.BenefitDetails();
        details.setEarlyAccessHours(getEarlyAccessHours(tier));
        details.setDiscountPercentage(getDiscountPercentage(tier));
        details.setHasFreeTailoring(tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP);
        details.setHasVipAppointments(tier == MembershipTier.VIP);
        details.setHasPrivatePricing(tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP);
        details.setCanPurchaseOutOfStock(tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP);
        details.setCanSeeVipExclusives(tier == MembershipTier.VIP);
        details.setHasFreeShippingDomestic(tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP);
        details.setHasFreeShippingInternational(tier == MembershipTier.VIP);
        
        TierBenefitsDTO benefits = new TierBenefitsDTO();
        benefits.setTier(tier.name().toLowerCase());
        benefits.setDisplayName(tier.getDisplayName());
        benefits.setBenefits(details);
        benefits.setDescription(getTierDescription(tier));
        return benefits;
    }

    private int getEarlyAccessHours(MembershipTier tier) {
        switch (tier) {
            case VIP:
            case PREMIUM:
                return 48;
            case LOYAL:
                return 24;
            default:
                return 0;
        }
    }

    private int getDiscountPercentage(MembershipTier tier) {
        return (tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP) ? 10 : 0;
    }

    private String getTierDescription(MembershipTier tier) {
        switch (tier) {
            case REGULAR:
                return "Standard access to all public collections";
            case LOYAL:
                return "24-hour early access to new arrivals and restocks";
            case PREMIUM:
                return "48-hour early access, 10% member pricing, and free tailoring";
            case VIP:
                return "First access to exclusives, private appointments, and all Elite benefits";
            default:
                return "";
        }
    }
}
