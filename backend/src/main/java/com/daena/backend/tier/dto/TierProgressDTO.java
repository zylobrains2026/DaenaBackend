package com.daena.backend.tier.dto;

import java.math.BigDecimal;

public class TierProgressDTO {
    private String currentTier;
    private String currentTierDisplay;
    private String nextTier;
    private String nextTierDisplay;
    private Integer progressPercentage;
    private BigDecimal amountNeeded;
    private Integer purchasesNeeded;
    private BigDecimal currentSpend;
    private Integer currentPurchases;

    public TierProgressDTO() {
    }

    public TierProgressDTO(String currentTier, String currentTierDisplay, String nextTier, String nextTierDisplay, Integer progressPercentage, BigDecimal amountNeeded, Integer purchasesNeeded, BigDecimal currentSpend, Integer currentPurchases) {
        this.currentTier = currentTier;
        this.currentTierDisplay = currentTierDisplay;
        this.nextTier = nextTier;
        this.nextTierDisplay = nextTierDisplay;
        this.progressPercentage = progressPercentage;
        this.amountNeeded = amountNeeded;
        this.purchasesNeeded = purchasesNeeded;
        this.currentSpend = currentSpend;
        this.currentPurchases = currentPurchases;
    }

    public String getCurrentTier() {
        return currentTier;
    }

    public void setCurrentTier(String currentTier) {
        this.currentTier = currentTier;
    }

    public String getCurrentTierDisplay() {
        return currentTierDisplay;
    }

    public void setCurrentTierDisplay(String currentTierDisplay) {
        this.currentTierDisplay = currentTierDisplay;
    }

    public String getNextTier() {
        return nextTier;
    }

    public void setNextTier(String nextTier) {
        this.nextTier = nextTier;
    }

    public String getNextTierDisplay() {
        return nextTierDisplay;
    }

    public void setNextTierDisplay(String nextTierDisplay) {
        this.nextTierDisplay = nextTierDisplay;
    }

    public Integer getProgressPercentage() {
        return progressPercentage;
    }

    public void setProgressPercentage(Integer progressPercentage) {
        this.progressPercentage = progressPercentage;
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

    public BigDecimal getCurrentSpend() {
        return currentSpend;
    }

    public void setCurrentSpend(BigDecimal currentSpend) {
        this.currentSpend = currentSpend;
    }

    public Integer getCurrentPurchases() {
        return currentPurchases;
    }

    public void setCurrentPurchases(Integer currentPurchases) {
        this.currentPurchases = currentPurchases;
    }
}
