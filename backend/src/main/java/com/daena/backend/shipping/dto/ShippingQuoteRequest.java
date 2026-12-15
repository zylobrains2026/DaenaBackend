package com.daena.backend.shipping.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

public class ShippingQuoteRequest {
    private List<QuoteItem> items;
    private String country;
    private String city;

    @JsonProperty("is_bespoke")
    private Boolean isBespoke;

    public static class QuoteItem {
        @JsonProperty("variant_id")
        private UUID variantId;
        private Integer quantity;

        public UUID getVariantId() {
            return variantId;
        }

        public void setVariantId(UUID variantId) {
            this.variantId = variantId;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
    }

    public List<QuoteItem> getItems() {
        return items;
    }

    public void setItems(List<QuoteItem> items) {
        this.items = items;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public Boolean getIsBespoke() {
        return isBespoke;
    }

    public void setIsBespoke(Boolean isBespoke) {
        this.isBespoke = isBespoke;
    }
}
