package com.daena.backend.tier.dto;

public class TierBenefitsDTO {
    private String tier;
    private String displayName;
    private BenefitDetails benefits;
    private String description;

    public TierBenefitsDTO() {
    }

    public TierBenefitsDTO(String tier, String displayName, BenefitDetails benefits, String description) {
        this.tier = tier;
        this.displayName = displayName;
        this.benefits = benefits;
        this.description = description;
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

    public BenefitDetails getBenefits() {
        return benefits;
    }

    public void setBenefits(BenefitDetails benefits) {
        this.benefits = benefits;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
    
    public static class BenefitDetails {
        private Integer earlyAccessHours;
        private Integer discountPercentage;
        private Boolean hasFreeTailoring;
        private Boolean hasVipAppointments;
        private Boolean hasPrivatePricing;
        private Boolean canPurchaseOutOfStock;
        private Boolean canSeeVipExclusives;
        private Boolean hasFreeShippingDomestic;
        private Boolean hasFreeShippingInternational;

        public BenefitDetails() {
        }

        public BenefitDetails(Integer earlyAccessHours, Integer discountPercentage, Boolean hasFreeTailoring, Boolean hasVipAppointments, Boolean hasPrivatePricing, Boolean canPurchaseOutOfStock, Boolean canSeeVipExclusives, Boolean hasFreeShippingDomestic, Boolean hasFreeShippingInternational) {
            this.earlyAccessHours = earlyAccessHours;
            this.discountPercentage = discountPercentage;
            this.hasFreeTailoring = hasFreeTailoring;
            this.hasVipAppointments = hasVipAppointments;
            this.hasPrivatePricing = hasPrivatePricing;
            this.canPurchaseOutOfStock = canPurchaseOutOfStock;
            this.canSeeVipExclusives = canSeeVipExclusives;
            this.hasFreeShippingDomestic = hasFreeShippingDomestic;
            this.hasFreeShippingInternational = hasFreeShippingInternational;
        }

        public Integer getEarlyAccessHours() {
            return earlyAccessHours;
        }

        public void setEarlyAccessHours(Integer earlyAccessHours) {
            this.earlyAccessHours = earlyAccessHours;
        }

        public Integer getDiscountPercentage() {
            return discountPercentage;
        }

        public void setDiscountPercentage(Integer discountPercentage) {
            this.discountPercentage = discountPercentage;
        }

        public Boolean getHasFreeTailoring() {
            return hasFreeTailoring;
        }

        public void setHasFreeTailoring(Boolean hasFreeTailoring) {
            this.hasFreeTailoring = hasFreeTailoring;
        }

        public Boolean getHasVipAppointments() {
            return hasVipAppointments;
        }

        public void setHasVipAppointments(Boolean hasVipAppointments) {
            this.hasVipAppointments = hasVipAppointments;
        }

        public Boolean getHasPrivatePricing() {
            return hasPrivatePricing;
        }

        public void setHasPrivatePricing(Boolean hasPrivatePricing) {
            this.hasPrivatePricing = hasPrivatePricing;
        }

        public Boolean getCanPurchaseOutOfStock() {
            return canPurchaseOutOfStock;
        }

        public void setCanPurchaseOutOfStock(Boolean canPurchaseOutOfStock) {
            this.canPurchaseOutOfStock = canPurchaseOutOfStock;
        }

        public Boolean getCanSeeVipExclusives() {
            return canSeeVipExclusives;
        }

        public void setCanSeeVipExclusives(Boolean canSeeVipExclusives) {
            this.canSeeVipExclusives = canSeeVipExclusives;
        }

        public Boolean getHasFreeShippingDomestic() {
            return hasFreeShippingDomestic;
        }

        public void setHasFreeShippingDomestic(Boolean hasFreeShippingDomestic) {
            this.hasFreeShippingDomestic = hasFreeShippingDomestic;
        }

        public Boolean getHasFreeShippingInternational() {
            return hasFreeShippingInternational;
        }

        public void setHasFreeShippingInternational(Boolean hasFreeShippingInternational) {
            this.hasFreeShippingInternational = hasFreeShippingInternational;
        }
    }
}
