package com.daena.backend.shipping.service;

import com.daena.backend.shipping.dto.ShippingQuoteRequest;
import com.daena.backend.shipping.dto.ShippingQuoteResponse;
import com.daena.backend.tier.model.CustomerProfile;
import com.daena.backend.tier.model.MembershipTier;
import com.daena.backend.tier.repository.CustomerProfileRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class ShippingService {

    private final CustomerProfileRepository profileRepository;

    // Shipping costs in NPR — matches OrderServiceImpl constants
    private static final BigDecimal STANDARD_SHIPPING_NEPAL = new BigDecimal("200");
    private static final BigDecimal ECONOMY_SHIPPING_INTL   = new BigDecimal("2000");
    private static final BigDecimal EXPRESS_SHIPPING_INTL   = new BigDecimal("4000");

    public ShippingService(CustomerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    public ShippingQuoteResponse calculateQuote(ShippingQuoteRequest request, UUID userId) {
        // Resolve user tier — REGULAR for guests / unauthenticated users
        MembershipTier tier = MembershipTier.REGULAR;
        if (userId != null) {
            CustomerProfile profile = profileRepository.findByUserId(userId).orElse(null);
            if (profile != null && profile.getTier() != null) {
                tier = profile.getTier();
            }
        }

        boolean isNepal      = isNepalOrder(request.getCountry());
        // PREMIUM = "Elite" display, VIP = "Gold" display
        boolean isPremiumPlus = tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP;
        boolean isVip         = tier == MembershipTier.VIP;   // Gold tier — free international economy

        ShippingQuoteResponse response = new ShippingQuoteResponse();

        if (isNepal) {
            BigDecimal cost  = isPremiumPlus ? BigDecimal.ZERO : STANDARD_SHIPPING_NEPAL;
            boolean   isFree = isPremiumPlus;
            response.setEconomy(new ShippingQuoteResponse.SpeedOption(cost, isFree));
            response.setDapNoticeRequired(false);
        } else {
            // ── Economy ──────────────────────────────────────────────────────
            BigDecimal economyCost;
            boolean    economyFree;
            if (isVip) {
                economyCost = BigDecimal.ZERO;
                economyFree = true;
            } else if (isPremiumPlus) {
                economyCost = ECONOMY_SHIPPING_INTL.multiply(new BigDecimal("0.5"));
                economyFree = false;
            } else {
                economyCost = ECONOMY_SHIPPING_INTL;
                economyFree = false;
            }
            response.setEconomy(new ShippingQuoteResponse.SpeedOption(economyCost, economyFree));

            // ── Express ──────────────────────────────────────────────────────
            BigDecimal expressCost = isPremiumPlus
                ? EXPRESS_SHIPPING_INTL.multiply(new BigDecimal("0.5"))
                : EXPRESS_SHIPPING_INTL;
            response.setExpress(new ShippingQuoteResponse.SpeedOption(expressCost, false));

            response.setDapNoticeRequired(true);
        }

        return response;
    }

    private boolean isNepalOrder(String country) {
        if (country == null) return true;
        String c = country.trim();
        return c.equalsIgnoreCase("Nepal") || c.equalsIgnoreCase("NP");
    }
}
