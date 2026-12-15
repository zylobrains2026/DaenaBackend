package com.daena.backend.tier.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class TierStatsDTO {
    private String tier;
    private String displayName;
    private BigDecimal annualSpend;
    private BigDecimal lifetimeSpend;
    private Integer purchaseCount;
    private Integer annualPurchaseCount;
    private String nextTier;
    private BigDecimal amountNeeded;
    private Integer purchasesNeeded;
    private LocalDate tierAnniversaryDate;
    private Boolean isVipInvited;
    private Boolean isVipEligible;

    public TierStatsDTO() {
    }

    public TierStatsDTO(String tier, String displayName, BigDecimal annualSpend, BigDecimal lifetimeSpend, Integer purchaseCount, Integer annualPurchaseCount, String nextTier, BigDecimal amountNeeded, Integer purchasesNeeded, LocalDate tierAnniversaryDate, Boolean isVipInvited, Boolean isVipEligible) {
        this.tier = tier;
        this.displayName = displayName;
        this.annualSpend = annualSpend;
        this.lifetimeSpend = lifetimeSpend;
        this.purchaseCount = purchaseCount;
        this.annualPurchaseCount = annualPurchaseCount;
        this.nextTier = nextTier;
        this.amountNeeded = amountNeeded;
        this.purchasesNeeded = purchasesNeeded;
        this.tierAnniversaryDate = tierAnniversaryDate;
        this.isVipInvited = isVipInvited;
        this.isVipEligible = isVipEligible;
    }

    public String getTier() {
        return tier;
    }

    public void setTier(String tier) {
        this.tier = tier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public BigDecimal getAnnualSpend() {
        return annualSpend;
    }

    public void setAnnualSpend(BigDecimal annualSpend) {
        this.annualSpend = annualSpend;
    }

    public BigDecimal getLifetimeSpend() {
        return lifetimeSpend;
    }

    public void setLifetimeSpend(BigDecimal lifetimeSpend) {
        this.lifetimeSpend = lifetimeSpend;
    }

    public Integer getPurchaseCount() {
        return purchaseCount;
    }

    public void setPurchaseCount(Integer purchaseCount) {
        this.purchaseCount = purchaseCount;
    }

    public Integer getAnnualPurchaseCount() {
        return annualPurchaseCount;
    }

    public void setAnnualPurchaseCount(Integer annualPurchaseCount) {
        this.annualPurchaseCount = annualPurchaseCount;
    }

    public String getNextTier() {
        return nextTier;
    }

    public void setNextTier(String nextTier) {
        this.nextTier = nextTier;
    }

    public BigDecimal getAmountNeeded() {
        return amountNeeded;
    }

    public void setAmountNeeded(BigDecimal amountNeeded) {
        this.amountNeeded = amountNeeded;
    }

    public Integer getPurchasesNeeded() {
        return purchasesNeeded;
    }

    public void setPurchasesNeeded(Integer purchasesNeeded) {
        this.purchasesNeeded = purchasesNeeded;
    }

    public LocalDate getTierAnniversaryDate() {
        return tierAnniversaryDate;
    }

    public void setTierAnniversaryDate(LocalDate tierAnniversaryDate) {
        this.tierAnniversaryDate = tierAnniversaryDate;
    }

    public Boolean getIsVipInvited() {
        return isVipInvited;
    }

    public void setIsVipInvited(Boolean isVipInvited) {
        this.isVipInvited = isVipInvited;
    }

    public Boolean getIsVipEligible() {
        return isVipEligible;
    }

    public void setIsVipEligible(Boolean isVipEligible) {
        this.isVipEligible = isVipEligible;
    }
}
