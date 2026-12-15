package com.daena.backend.tier.model;

import com.daena.backend.entity.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "customer_profiles", indexes = {
    @Index(name = "idx_customer_profile_tier", columnList = "tier"),
    @Index(name = "idx_customer_profile_vip_invited", columnList = "is_vip_invited"),
    @Index(name = "idx_customer_profile_tier_anniversary", columnList = "tier_anniversary_date")
})
public class CustomerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    // ── Tier Identity ─────────────────────────────────────────────────────
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MembershipTier tier = MembershipTier.REGULAR;

    @Column(name = "tier_updated_at")
    private LocalDateTime tierUpdatedAt;

    @Column(name = "is_vip_invited", nullable = false)
    private Boolean isVipInvited = false;

    @Column(name = "vip_invite_type", length = 20)
    private String vipInviteType; // 'criteria' or 'manual'

    @Column(name = "is_vip_eligible", nullable = false)
    private Boolean isVipEligible = false;

    // ── Tier Statistics ───────────────────────────────────────────────────
    
    @Column(name = "lifetime_spend", precision = 10, scale = 2, nullable = false)
    private BigDecimal lifetimeSpend = BigDecimal.ZERO;

    @Column(name = "annual_spend", precision = 10, scale = 2, nullable = false)
    private BigDecimal annualSpend = BigDecimal.ZERO;

    @Column(name = "purchase_count", nullable = false)
    private Integer purchaseCount = 0;

    @Column(name = "annual_purchase_count", nullable = false)
    private Integer annualPurchaseCount = 0;

    @Column(name = "tier_anniversary_date")
    private LocalDate tierAnniversaryDate; // First order date (anchor for annual window)

    @Column(name = "last_tier_check")
    private LocalDate lastTierCheck;

    // ── Contact & Personal Info ───────────────────────────────────────────
    
    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "preferred_language", length = 10)
    private String preferredLanguage = "en";

    // ── Preferences ───────────────────────────────────────────────────────
    
    @Column(name = "email_notifications", nullable = false)
    private Boolean emailNotifications = true;

    @Column(name = "sms_notifications", nullable = false)
    private Boolean smsNotifications = false;

    @Column(name = "marketing_emails", nullable = false)
    private Boolean marketingEmails = true;

    // ── Timestamps ────────────────────────────────────────────────────────
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // ── Helper Methods ────────────────────────────────────────────────────
    
    public boolean hasPrivatePricing() {
        return tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP;
    }
    
    public boolean hasFreeTailoring() {
        return tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP;
    }
    
    public boolean hasVipAppointments() {
        return tier == MembershipTier.VIP;
    }
    
    public boolean canPurchaseOutOfStock() {
        return tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP;
    }
    
    public boolean canSeeVipExclusives() {
        return tier == MembershipTier.VIP;
    }
    
    public int getEarlyAccessHours() {
        switch (tier) {
            case VIP:
            case PREMIUM:
                return 48;
            case LOYAL:
                return 24;
            case REGULAR:
            default:
                return 0;
        }
    }
    
    public int getDiscountPercentage() {
        return (tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP) ? 10 : 0;
    }
}
