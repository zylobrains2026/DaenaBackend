package com.daena.backend.stripe.service;

import com.daena.backend.stripe.dto.CheckoutSessionRequest;
import com.daena.backend.stripe.dto.CheckoutSessionResponse;
import com.stripe.model.Event;

public interface StripeService {
    
    /**
     * Create a Stripe Checkout Session for international orders
     */
    CheckoutSessionResponse createCheckoutSession(CheckoutSessionRequest request);
    
    /**
     * Handle Stripe webhook events
     */
    void handleWebhookEvent(Event event);
    
    /**
     * Retrieve a checkout session by ID
     */
    com.stripe.model.checkout.Session retrieveSession(String sessionId);
    
    /**
     * Verify webhook signature
     */
    Event constructEvent(String payload, String sigHeader, String webhookSecret);
}
