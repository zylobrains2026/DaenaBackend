package com.daena.backend.tier.dto;

import java.math.BigDecimal;

public class VipEligibilityDTO {
    private Boolean eligible;
    private BigDecimal annualSpend;
    private Integer annualPurchases;
    private Boolean meetsSpendCriteria;
    private Boolean meetsPurchaseCriteria;
    private Boolean invitationSent;
    private String invitationId;
    private String invitationType;

    public VipEligibilityDTO() {
    }

    public VipEligibilityDTO(Boolean eligible, BigDecimal annualSpend, Integer annualPurchases, Boolean meetsSpendCriteria, Boolean meetsPurchaseCriteria, Boolean invitationSent, String invitationId, String invitationType) {
        this.eligible = eligible;
        this.annualSpend = annualSpend;
        this.annualPurchases = annualPurchases;
        this.meetsSpendCriteria = meetsSpendCriteria;
        this.meetsPurchaseCriteria = meetsPurchaseCriteria;
        this.invitationSent = invitationSent;
        this.invitationId = invitationId;
        this.invitationType = invitationType;
    }

    public Boolean getEligible() {
        return eligible;
    }

    public void setEligible(Boolean eligible) {
        this.eligible = eligible;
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

    public Boolean getInvitationSent() {
        return invitationSent;
    }

    public void setInvitationSent(Boolean invitationSent) {
        this.invitationSent = invitationSent;
    }

    public String getInvitationId() {
        return invitationId;
    }

    public void setInvitationId(String invitationId) {
        this.invitationId = invitationId;
    }

    public String getInvitationType() {
        return invitationType;
    }

    public void setInvitationType(String invitationType) {
        this.invitationType = invitationType;
    }
}
