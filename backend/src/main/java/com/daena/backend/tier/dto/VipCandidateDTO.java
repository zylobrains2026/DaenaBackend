package com.daena.backend.tier.dto;

import java.math.BigDecimal;
import java.util.UUID;

public class VipCandidateDTO {
    private UUID userId;
    private String email;
    private String fullName;
    private BigDecimal annualSpend;
    private Integer annualPurchases;
    private String currentTier;
    private Boolean meetsSpendCriteria;
    private Boolean meetsPurchaseCriteria;

    public VipCandidateDTO() {
    }

    public VipCandidateDTO(UUID userId, String email, String fullName, BigDecimal annualSpend, Integer annualPurchases, String currentTier, Boolean meetsSpendCriteria, Boolean meetsPurchaseCriteria) {
        this.userId = userId;
        this.email = email;
        this.fullName = fullName;
        this.annualSpend = annualSpend;
        this.annualPurchases = annualPurchases;
        this.currentTier = currentTier;
        this.meetsSpendCriteria = meetsSpendCriteria;
        this.meetsPurchaseCriteria = meetsPurchaseCriteria;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public BigDecimal getAnnualSpend() {
        return annualSpend;
    }

    public void setAnnualSpend(BigDecimal annualSpend) {
        this.annualSpend = annualSpend;
    }

    public Integer getAnnualPurchases() {
        return annualPurchases;
    }

    public void setAnnualPurchases(Integer annualPurchases) {
        this.annualPurchases = annualPurchases;
    }

    public String getCurrentTier() {
        return currentTier;
    }

    public void setCurrentTier(String currentTier) {
        this.currentTier = currentTier;
    }

    public Boolean getMeetsSpendCriteria() {
        return meetsSpendCriteria;
    }

    public void setMeetsSpendCriteria(Boolean meetsSpendCriteria) {
        this.meetsSpendCriteria = meetsSpendCriteria;
    }

    public Boolean getMeetsPurchaseCriteria() {
        return meetsPurchaseCriteria;
    }

    public void setMeetsPurchaseCriteria(Boolean meetsPurchaseCriteria) {
        this.meetsPurchaseCriteria = meetsPurchaseCriteria;
    }
}
