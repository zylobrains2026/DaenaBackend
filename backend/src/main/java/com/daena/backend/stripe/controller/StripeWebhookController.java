package com.daena.backend.stripe.controller;

import com.daena.backend.stripe.service.StripeService;
import com.stripe.model.Event;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stripe")
public class StripeWebhookController {

    private static final Logger log = LoggerFactory.getLogger(StripeWebhookController.class);

    @Autowired
    private StripeService stripeService;

    @Value("${stripe.webhook.secret}")
    private String webhookSecret;

    /**
     * Stripe webhook endpoint
     * This endpoint receives events from Stripe (payment confirmations, refunds, etc.)
     */
    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String sigHeader) {
        
        log.info("Received Stripe webhook");

        try {
            // Verify webhook signature
            Event event = stripeService.constructEvent(payload, sigHeader, webhookSecret);
            
            // Process the event
            stripeService.handleWebhookEvent(event);
            
            return ResponseEntity.ok("Webhook processed successfully");
            
        } catch (Exception e) {
            log.error("Webhook processing failed", e);
            // Return 400 to tell Stripe the webhook failed
            // Stripe will retry the webhook
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body("Webhook processing failed: " + e.getMessage());
        }
    }

    /**
     * Health check endpoint for Stripe webhook
     */
    @GetMapping("/webhook/health")
    public ResponseEntity<String> webhookHealth() {
        return ResponseEntity.ok("Stripe webhook endpoint is healthy");
    }
}
