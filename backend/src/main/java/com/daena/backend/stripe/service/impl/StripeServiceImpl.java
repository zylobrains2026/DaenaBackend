package com.daena.backend.stripe.service.impl;

import com.daena.backend.currency.service.ExchangeRateService;
import com.daena.backend.currency.util.StripeMinorUnitsUtil;
import com.daena.backend.stripe.dto.CheckoutSessionRequest;
import com.daena.backend.stripe.dto.CheckoutSessionResponse;
import com.daena.backend.stripe.service.StripeService;
import com.daena.backend.order.service.OrderService;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StripeServiceImpl implements StripeService {

    private static final Logger log = LoggerFactory.getLogger(StripeServiceImpl.class);

    @Value("${stripe.webhook.secret}")
    private String webhookSecret;

    @Autowired
    private ExchangeRateService exchangeRateService;

    // Lazy to break circular dependency: StripeService ↔ OrderService
    @Autowired(required = false)
    @org.springframework.context.annotation.Lazy
    private OrderService orderService;

    @Override
    public CheckoutSessionResponse createCheckoutSession(CheckoutSessionRequest request) {
        try {
            String currency = request.getCurrency().toLowerCase();
            
            // Get current exchange rate
            BigDecimal fxRate = exchangeRateService.getRate(currency.toUpperCase());
            if (fxRate == null || fxRate.compareTo(BigDecimal.ZERO) == 0) {
                throw new RuntimeException("Unable to fetch exchange rate for " + currency);
            }

            log.info("Creating Stripe checkout session. Currency: {}, FX Rate: {}", currency, fxRate);

            // Calculate totals in NPR first
            BigDecimal subtotalNpr = BigDecimal.ZERO;
            for (CheckoutSessionRequest.OrderItem item : request.getItems()) {
                BigDecimal lineTotal = item.getUnitPriceNpr().multiply(BigDecimal.valueOf(item.getQuantity()));
                subtotalNpr = subtotalNpr.add(lineTotal);
            }

            // Calculate shipping in NPR (simplified - would normally use shipping calculator)
            BigDecimal shippingCostNpr = calculateShippingCost(request.getShipping());
            BigDecimal totalNpr = subtotalNpr.add(shippingCostNpr);

            // Convert to Stripe minor units
            long totalMinorUnits = StripeMinorUnitsUtil.toMinorUnits(totalNpr, fxRate, currency);

            log.info("Order total: {} NPR = {} {} (minor units)", 
                totalNpr, totalMinorUnits, currency.toUpperCase());

            // Build line items for Stripe
            List<SessionCreateParams.LineItem> lineItems = new ArrayList<>();
            
            for (CheckoutSessionRequest.OrderItem item : request.getItems()) {
                BigDecimal itemTotalNpr = item.getUnitPriceNpr().multiply(BigDecimal.valueOf(item.getQuantity()));
                long itemMinorUnits = StripeMinorUnitsUtil.toMinorUnits(itemTotalNpr, fxRate, currency);
                
                lineItems.add(
                    SessionCreateParams.LineItem.builder()
                        .setPriceData(
                            SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(currency)
                                .setUnitAmount(itemMinorUnits / item.getQuantity()) // Per unit price
                                .setProductData(
                                    SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName(item.getProductName())
                                        .setDescription(String.format("Size: %s, Color: %s", 
                                            item.getSize(), item.getColor()))
                                        .build()
                                )
                                .build()
                        )
                        .setQuantity(item.getQuantity().longValue())
                        .build()
                );
            }

            // Add shipping as a line item
            if (shippingCostNpr.compareTo(BigDecimal.ZERO) > 0) {
                long shippingMinorUnits = StripeMinorUnitsUtil.toMinorUnits(shippingCostNpr, fxRate, currency);
                lineItems.add(
                    SessionCreateParams.LineItem.builder()
                        .setPriceData(
                            SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency(currency)
                                .setUnitAmount(shippingMinorUnits)
                                .setProductData(
                                    SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName("Shipping")
                                        .setDescription(request.getShipping().getShippingSpeed() + " shipping")
                                        .build()
                                )
                                .build()
                        )
                        .setQuantity(1L)
                        .build()
                );
            }

            // Store metadata for webhook processing
            Map<String, String> metadata = new HashMap<>();
            metadata.put("user_id", request.getUserId());
            metadata.put("currency_npr", "NPR");
            metadata.put("total_npr", totalNpr.toString());
            metadata.put("fx_rate", fxRate.toString());
            metadata.put("fx_rate_at", LocalDateTime.now().toString());

            // Create Stripe session
            SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(request.getSuccessUrl())
                .setCancelUrl(request.getCancelUrl())
                .addAllLineItem(lineItems)
                .setCustomerEmail(request.getShipping().getEmail())
                .putAllMetadata(metadata)
                .setExpiresAt(System.currentTimeMillis() / 1000 + (31 * 60)) // 31 minutes
                .setShippingAddressCollection(
                    SessionCreateParams.ShippingAddressCollection.builder()
                        .addAllowedCountry(SessionCreateParams.ShippingAddressCollection.AllowedCountry.US)
                        .addAllowedCountry(SessionCreateParams.ShippingAddressCollection.AllowedCountry.GB)
                        .addAllowedCountry(SessionCreateParams.ShippingAddressCollection.AllowedCountry.CA)
                        .addAllowedCountry(SessionCreateParams.ShippingAddressCollection.AllowedCountry.AU)
                        .build()
                )
                .build();

            Session session = Session.create(params);

            log.info("Stripe session created: {}", session.getId());

            CheckoutSessionResponse response = new CheckoutSessionResponse();
            response.setSessionId(session.getId());
            response.setSessionUrl(session.getUrl());
            response.setOrderId(null); // Will be set after creating order in DB
            response.setPaymentIntentId(session.getPaymentIntent());
            response.setChargeAmount(totalMinorUnits);
            response.setChargeCurrency(currency.toUpperCase());
            response.setFxRate(fxRate);
            response.setFxRateAt(LocalDateTime.now().toString());
            response.setExpiresAt(session.getExpiresAt());
            response.setStatus(session.getStatus());
            
            return response;

        } catch (StripeException e) {
            log.error("Stripe API error: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to create Stripe checkout session: " + e.getMessage());
        }
    }

    @Override
    public void handleWebhookEvent(Event event) {
        log.info("Handling Stripe webhook event: {}", event.getType());

        switch (event.getType()) {
            case "checkout.session.completed" -> handleCheckoutSessionCompleted(event);
            case "checkout.session.expired"   -> handleCheckoutSessionExpired(event);
            case "payment_intent.succeeded"   -> handlePaymentIntentSucceeded(event);
            case "payment_intent.payment_failed" -> handlePaymentIntentFailed(event);
            case "charge.refunded"            -> handleChargeRefunded(event);
            default -> log.info("Unhandled Stripe event type: {}", event.getType());
        }
    }

    @Override
    public Session retrieveSession(String sessionId) {
        try {
            return Session.retrieve(sessionId);
        } catch (StripeException e) {
            log.error("Failed to retrieve Stripe session: {}", sessionId, e);
            throw new RuntimeException("Failed to retrieve session: " + e.getMessage());
        }
    }

    @Override
    public Event constructEvent(String payload, String sigHeader, String webhookSecret) {
        try {
            return Webhook.constructEvent(payload, sigHeader, webhookSecret);
        } catch (Exception e) {
            log.error("Webhook signature verification failed", e);
            throw new RuntimeException("Invalid webhook signature");
        }
    }

    // ── Private helper methods ────────────────────────────────────────────

    private void handleCheckoutSessionCompleted(Event event) {
        Session session = (Session) event.getDataObjectDeserializer()
            .getObject()
            .orElseThrow(() -> new RuntimeException("Failed to deserialize session"));

        log.info("Checkout session completed: {} | status: {} | amount: {} {}",
            session.getId(), session.getPaymentStatus(),
            session.getAmountTotal(), session.getCurrency());

        if (orderService != null) {
            orderService.handleStripeCheckoutCompleted(session.getId());
        }
    }

    private void handleCheckoutSessionExpired(Event event) {
        Session session = (Session) event.getDataObjectDeserializer()
            .getObject()
            .orElseThrow(() -> new RuntimeException("Failed to deserialize session"));
        log.info("Checkout session expired: {}", session.getId());
        if (orderService != null) {
            orderService.handleStripeCheckoutExpired(session.getId());
        }
    }

    private void handlePaymentIntentSucceeded(Event event) {
        log.info("Payment intent succeeded");
    }

    private void handlePaymentIntentFailed(Event event) {
        log.warn("Payment intent failed");
    }

    private void handleChargeRefunded(Event event) {
        log.info("Charge refunded");
        // Delegate to order service
    }

    private BigDecimal calculateShippingCost(CheckoutSessionRequest.ShippingDetails shipping) {
        // Simplified shipping calculation
        // In production, this would integrate with the full shipping calculator
        
        if ("express".equalsIgnoreCase(shipping.getShippingSpeed())) {
            return new BigDecimal("500"); // Express shipping: NPR 500
        } else {
            return new BigDecimal("200"); // Economy shipping: NPR 200
        }
    }
}
