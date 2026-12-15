package com.daena.backend.order.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class CreateOrderRequest {
    @JsonProperty("shipping_address")
    private ShippingAddress shippingAddress;

    @JsonProperty("shipping_speed")
    private String shippingSpeed;      // "standard", "economy", "express"

    private List<OrderItemRequest> items; // For guest orders only

    @JsonProperty("customer_notes")
    private String customerNotes;

    private String currency;           // Default: "NPR"

    @JsonProperty("payment_method")
    private String paymentMethod;      // "card", "qr", "cash"

    public CreateOrderRequest() {
    }

    public CreateOrderRequest(ShippingAddress shippingAddress, String shippingSpeed,
                             List<OrderItemRequest> items, String customerNotes,
                             String currency, String paymentMethod) {
        this.shippingAddress = shippingAddress;
        this.shippingSpeed = shippingSpeed;
        this.items = items;
        this.customerNotes = customerNotes;
        this.currency = currency;
        this.paymentMethod = paymentMethod;
    }

    public ShippingAddress getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(ShippingAddress shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public String getShippingSpeed() {
        return shippingSpeed;
    }

    public void setShippingSpeed(String shippingSpeed) {
        this.shippingSpeed = shippingSpeed;
    }

    public List<OrderItemRequest> getItems() {
        return items;
    }

    public void setItems(List<OrderItemRequest> items) {
        this.items = items;
    }

    public String getCustomerNotes() {
        return customerNotes;
    }

    public void setCustomerNotes(String customerNotes) {
        this.customerNotes = customerNotes;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public static class ShippingAddress {
        private String email;
        private String fullName;
        private String phone;
        private String address1;
        private String address2;
        private String city;
        private String state;
        private String postalCode;
        private String country;

        public ShippingAddress() {
        }

        public ShippingAddress(String email, String fullName, String phone, String address1,
                              String address2, String city, String state, String postalCode,
                              String country) {
            this.email = email;
            this.fullName = fullName;
            this.phone = phone;
            this.address1 = address1;
            this.address2 = address2;
            this.city = city;
            this.state = state;
            this.postalCode = postalCode;
            this.country = country;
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

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getAddress1() {
            return address1;
        }

        public void setAddress1(String address1) {
            this.address1 = address1;
        }

        public String getAddress2() {
            return address2;
        }

        public void setAddress2(String address2) {
            this.address2 = address2;
        }

        public String getCity() {
            return city;
        }

        public void setCity(String city) {
            this.city = city;
        }

        public String getState() {
            return state;
        }

        public void setState(String state) {
            this.state = state;
        }

        public String getPostalCode() {
            return postalCode;
        }

        public void setPostalCode(String postalCode) {
            this.postalCode = postalCode;
        }

        public String getCountry() {
            return country;
        }

        public void setCountry(String country) {
            this.country = country;
        }
    }
    
    public static class OrderItemRequest {
        @JsonProperty("variant_id")
        private String variantId;      // UUID as string

        @JsonProperty("product_id")
        private String productId;      // optional, used as reference

        private Integer quantity;

        public OrderItemRequest() {
        }

        public OrderItemRequest(String variantId, Integer quantity) {
            this.variantId = variantId;
            this.quantity = quantity;
        }

        public String getVariantId() {
            return variantId;
        }

        public void setVariantId(String variantId) {
            this.variantId = variantId;
        }

        public String getProductId() {
            return productId;
        }

        public void setProductId(String productId) {
            this.productId = productId;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
    }
}
