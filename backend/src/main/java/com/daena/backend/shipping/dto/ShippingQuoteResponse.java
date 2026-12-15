package com.daena.backend.shipping.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public class ShippingQuoteResponse {
    private SpeedOption economy;
    private SpeedOption express;

    @JsonProperty("dap_notice_required")
    private Boolean dapNoticeRequired;

    public static class SpeedOption {
        @JsonProperty("shipping_cost_npr")
        private BigDecimal shippingCostNpr;

        @JsonProperty("is_free")
        private Boolean isFree;

        public SpeedOption() {}

        public SpeedOption(BigDecimal shippingCostNpr, Boolean isFree) {
            this.shippingCostNpr = shippingCostNpr;
            this.isFree = isFree;
        }

        public BigDecimal getShippingCostNpr() {
            return shippingCostNpr;
        }

        public void setShippingCostNpr(BigDecimal shippingCostNpr) {
            this.shippingCostNpr = shippingCostNpr;
        }

        public Boolean getIsFree() {
            return isFree;
        }

        public void setIsFree(Boolean isFree) {
            this.isFree = isFree;
        }
    }

    public SpeedOption getEconomy() {
        return economy;
    }

    public void setEconomy(SpeedOption economy) {
        this.economy = economy;
    }

    public SpeedOption getExpress() {
        return express;
    }

    public void setExpress(SpeedOption express) {
        this.express = express;
    }

    public Boolean getDapNoticeRequired() {
        return dapNoticeRequired;
    }

    public void setDapNoticeRequired(Boolean dapNoticeRequired) {
        this.dapNoticeRequired = dapNoticeRequired;
    }
}
