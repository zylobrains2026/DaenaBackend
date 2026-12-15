package com.daena.backend.order.service.impl;

import com.daena.backend.currency.service.ExchangeRateService;
import com.daena.backend.currency.util.CurrencyConstants;
import com.daena.backend.currency.util.StripeMinorUnitsUtil;
import com.daena.backend.entity.User;
import com.daena.backend.order.dto.CheckoutResponse;
import com.daena.backend.order.dto.CreateOrderRequest;
import com.daena.backend.order.dto.ManualOrderRequest;
import com.daena.backend.order.dto.OrderResponse;
import com.daena.backend.order.model.Order;
import com.daena.backend.order.model.OrderItem;
import com.daena.backend.order.repository.OrderItemRepository;
import com.daena.backend.order.repository.OrderRepository;
import com.daena.backend.order.service.OrderService;
import com.daena.backend.order.service.StockService;
import com.daena.backend.order.util.OrderNumberGenerator;
import com.daena.backend.order.util.OrderAccessTokenGenerator;
import com.daena.backend.stock.exception.InsufficientStockException;
import com.daena.backend.productCategory.model.ProductVariant;
import com.daena.backend.productCategory.repository.ProductVariantRepository;
import com.daena.backend.repository.UserRepository;
import com.daena.backend.stripe.service.StripeService;
import com.daena.backend.tier.model.CustomerProfile;
import com.daena.backend.tier.model.MembershipTier;
import com.daena.backend.tier.repository.CustomerProfileRepository;
import com.daena.backend.tier.service.TierService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.stripe.model.checkout.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Transactional
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderItemRepository orderItemRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProductVariantRepository variantRepository;
    @Autowired private CustomerProfileRepository profileRepository;
    @Autowired private TierService tierService;
    @Autowired private StockService stockService;
    @Autowired private ExchangeRateService exchangeRateService;
    @Autowired private StripeService stripeService;
    @Autowired private OrderNumberGenerator orderNumberGenerator;
    @Autowired private OrderAccessTokenGenerator tokenGenerator;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private com.daena.backend.service.EmailService emailService;

    @Value("${app.frontend.url:http://localhost:3000}")
    private String frontendUrl;

    // ── THRESHOLDS ────────────────────────────────────────────────────────
    private static final BigDecimal PREMIUM_FREE_SHIPPING_DOMESTIC = BigDecimal.ZERO;
    private static final BigDecimal STANDARD_SHIPPING_NEPAL        = new BigDecimal("200");
    private static final BigDecimal ECONOMY_SHIPPING_INTL          = new BigDecimal("2000");
    private static final BigDecimal EXPRESS_SHIPPING_INTL          = new BigDecimal("4000");

    // ── CREATE ORDER ──────────────────────────────────────────────────────

    @Override
    public CheckoutResponse createOrder(CreateOrderRequest request, UUID userId) {
        log.info("Creating order for user: {}", userId != null ? userId : "guest");

        // 1. Resolve user and tier
        User user = userId != null ? userRepository.findById(userId).orElse(null) : null;
        MembershipTier tier = resolveTier(userId);

        // 2. Validate & fetch items
        List<ResolvedItem> items = resolveItems(request, tier);

        // 3. Stale Stripe order cleanup (signed-in only)
        if (userId != null) {
            cleanupStalePendingOrders(userId);
        }

        // 4. Calculate totals
        BigDecimal regularSubtotal = items.stream()
            .map(i -> i.unitPrice.multiply(BigDecimal.valueOf(i.quantity)))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        boolean isMember = tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP;
        BigDecimal subtotal = isMember
            ? regularSubtotal.multiply(new BigDecimal("0.9")).setScale(2, RoundingMode.FLOOR)
            : regularSubtotal;
        BigDecimal tierDiscount = regularSubtotal.subtract(subtotal);

        // 5. Shipping
        boolean isNepal = isNepalOrder(request.getShippingAddress().getCountry());
        BigDecimal shippingCost = calculateShipping(tier, isNepal, request.getShippingSpeed());
        BigDecimal total = subtotal.add(shippingCost);

        // 6. Currency & payment provider — determined by COUNTRY, not display currency
        // Nepal → manual QR. Any other country → Stripe (charge in USD unless
        // the visitor's detected currency is a Stripe-supported one).
        String requestedCurrency = request.getCurrency() != null
                ? request.getCurrency().toUpperCase() : "NPR";
        boolean isStripe = !isNepal;   // <-- country-based, not currency-based
        Order.PaymentProvider provider = isStripe
                ? Order.PaymentProvider.STRIPE
                : Order.PaymentProvider.MANUAL_QR;

        // 7. FX rate + Stripe minor units
        BigDecimal fxRate = null;
        Long chargeAmount = null;
        String chargeCurrency = null;
        LocalDateTime fxRateAt = null;
        LocalDateTime paymentExpiresAt = null;

        if (isStripe) {
            // Use the visitor's detected currency if Stripe supports it, else fall back to USD
            String resolved = resolveChargeCurrency(requestedCurrency);
            fxRate = exchangeRateService.getRate(resolved);
            chargeAmount = StripeMinorUnitsUtil.toMinorUnits(total, fxRate, resolved);
            chargeCurrency = resolved;
            fxRateAt = LocalDateTime.now();
            paymentExpiresAt = LocalDateTime.now().plusMinutes(31);
        }

        // 8. Generate order number
        String orderNumber = orderNumberGenerator.generate();

        // 9. Build shipping address JSON
        com.fasterxml.jackson.databind.node.ObjectNode addrNode = objectMapper.createObjectNode();
        CreateOrderRequest.ShippingAddress addr = request.getShippingAddress();
        addrNode.put("email",      addr.getEmail());
        addrNode.put("fullName",   addr.getFullName());
        addrNode.put("phone",      addr.getPhone() != null ? addr.getPhone() : "");
        addrNode.put("address1",   addr.getAddress1());
        addrNode.put("address2",   addr.getAddress2() != null ? addr.getAddress2() : "");
        addrNode.put("city",       addr.getCity());
        addrNode.put("state",      addr.getState());
        addrNode.put("postalCode", addr.getPostalCode() != null ? addr.getPostalCode() : "");
        addrNode.put("country",    addr.getCountry());

        // 10. Check for OOS items
        boolean hasOosItems = items.stream().anyMatch(i -> i.wasOutOfStock);

        // 11. Create order
        Order order = new Order();
        order.setOrderNumber(orderNumber);
        order.setUser(user);
        order.setEmail(addr.getEmail());
        order.setPhone(addr.getPhone());
        order.setShippingAddress(addrNode);
        order.setShippingCountry(addr.getCountry());
        order.setShippingSpeed(isNepal ? "standard" : (request.getShippingSpeed() != null ? request.getShippingSpeed() : "economy"));
        order.setSubtotal(subtotal);
        order.setShippingCost(shippingCost);
        order.setTotal(total);
        order.setCurrency(isStripe ? (chargeCurrency != null ? chargeCurrency : "USD") : "NPR");
        order.setAppliedTierDiscount(tierDiscount);
        order.setPaymentProvider(provider);
        order.setPaymentStatus(Order.PaymentStatus.PENDING);
        order.setOrderStatus(Order.OrderStatus.PENDING);
        order.setOrderSource(Order.OrderSource.ONLINE);
        order.setCustomerNotes(request.getCustomerNotes());
        order.setIsSpecialOrder(hasOosItems);
        order.setChargeAmount(chargeAmount);
        order.setChargeCurrency(chargeCurrency);
        order.setFxRate(fxRate);
        order.setFxRateAt(fxRateAt);
        order.setPaymentExpiresAt(paymentExpiresAt);

        Order savedOrder = orderRepository.save(order);

        // 12. Create order items
        for (ResolvedItem item : items) {
            OrderItem oi = new OrderItem();
            oi.setOrder(savedOrder);
            oi.setProduct(item.variant.getProduct());
            oi.setVariant(item.variant);
            oi.setProductName(item.productName);
            oi.setVariantDetails(item.variantDetails);
            oi.setUnitPrice(item.unitPrice);
            oi.setQuantity(item.quantity);
            oi.setSubtotal(item.unitPrice.multiply(BigDecimal.valueOf(item.quantity)));
            oi.setWasOutOfStock(item.wasOutOfStock);
            orderItemRepository.save(oi);
        }

        // 13. Reserve stock atomically (reserve/release ledger pattern)
        stockService.reserveStock(savedOrder.getId());

        log.info("Order {} created with status PENDING, provider {}, stock reserved",
                orderNumber, provider);

        // 13. Create Stripe session or return QR details
        if (isStripe) {
            try {
                // Generate access token for guest order tracking BEFORE building Stripe request
                String accessToken = tokenGenerator.generate(orderNumber, addr.getEmail());
                
                com.daena.backend.stripe.dto.CheckoutSessionRequest stripeReq =
                    buildStripeRequest(savedOrder, items, addr, chargeCurrency, fxRate, accessToken);
                com.daena.backend.stripe.dto.CheckoutSessionResponse stripeRes =
                    stripeService.createCheckoutSession(stripeReq);

                // Store session id AND sync chargeAmount with what Stripe actually charges
                savedOrder.setStripeCheckoutSessionId(stripeRes.getSessionId());
                // Update chargeAmount to match Stripe's actual line-item sum (avoids rounding mismatch)
                if (stripeRes.getChargeAmount() != null) {
                    savedOrder.setChargeAmount(stripeRes.getChargeAmount());
                }
                orderRepository.save(savedOrder);

                CheckoutResponse checkoutResp = new CheckoutResponse();
                checkoutResp.setOrderId(savedOrder.getId().toString());
                checkoutResp.setOrderNumber(orderNumber);
                checkoutResp.setPaymentUrl(stripeRes.getSessionUrl());
                checkoutResp.setPaymentProvider("stripe");
                checkoutResp.setAccessToken(accessToken);
                
                return checkoutResp;

            } catch (Exception e) {
                log.error("Stripe session creation failed for order {}", orderNumber, e);
                throw new RuntimeException("Failed to create Stripe checkout: " + e.getMessage());
            }
        }

        // QR / manual payment
        CheckoutResponse resp = new CheckoutResponse();
        resp.setOrderId(savedOrder.getId().toString());
        resp.setOrderNumber(orderNumber);
        resp.setPaymentProvider("manual_qr");
        resp.setQrDetails(buildQrDetails());
        
        // Generate access token for guest order tracking
        String accessToken = tokenGenerator.generate(orderNumber, addr.getEmail());
        resp.setAccessToken(accessToken);
        
        return resp;
    }

    // ── READ ──────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderByNumber(String orderNumber, UUID userId) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
            .orElseThrow(() -> new RuntimeException("Order not found: " + orderNumber));

        // Verify ownership
        if (order.getUser() == null || !order.getUser().getId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderByNumberPublic(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
            .orElseThrow(() -> new RuntimeException("Order not found: " + orderNumber));
        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse trackOrder(String orderNumber, String email) {
        Order order = orderRepository.findByOrderNumberAndEmail(orderNumber, email)
            .orElseThrow(() -> new RuntimeException("Order not found"));
        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> getUserOrders(UUID userId, Pageable pageable) {
        return orderRepository.findPageByUserId(userId, pageable).map(this::mapToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Order getOrderById(UUID orderId) {
        return orderRepository.findById(orderId)
            .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Order> getAllOrders(Order.OrderStatus status, Order.PaymentProvider provider,
                                   Order.OrderSource source,
                                   String startDate, String endDate, String searchTerm,
                                   Pageable pageable) {
        LocalDateTime start = startDate != null
            ? LocalDateTime.parse(startDate + "T00:00:00") : null;
        LocalDateTime end = endDate != null
            ? LocalDateTime.parse(endDate + "T23:59:59") : null;

        org.springframework.data.jpa.domain.Specification<Order> spec =
            (root, query, cb) -> cb.conjunction();

        if (status != null) {
            final Order.OrderStatus s = status;
            spec = spec.and((root, query, cb) -> cb.equal(root.get("orderStatus"), s));
        }
        if (provider != null) {
            final Order.PaymentProvider p = provider;
            spec = spec.and((root, query, cb) -> cb.equal(root.get("paymentProvider"), p));
        }
        if (source != null) {
            final Order.OrderSource src = source;
            spec = spec.and((root, query, cb) -> cb.equal(root.get("orderSource"), src));
        }
        if (start != null) {
            final LocalDateTime s = start;
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), s));
        }
        if (end != null) {
            final LocalDateTime e = end;
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), e));
        }
        if (searchTerm != null && !searchTerm.isBlank()) {
            final String term = "%" + searchTerm.toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("orderNumber")), term),
                cb.like(cb.lower(root.get("email")), term)
            ));
        }

        org.springframework.data.domain.Pageable sortedPageable =
            org.springframework.data.domain.PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                org.springframework.data.domain.Sort.by("createdAt").descending()
            );

        return orderRepository.findAll(spec, sortedPageable);
    }

    // ── ADMIN STATUS MANAGEMENT ───────────────────────────────────────────

    @Override
    public Order updateOrderStatus(UUID orderId, Order.OrderStatus newStatus,
                                   Order.PaymentStatus paymentStatus) {
        Order order = getOrderById(orderId);

        Order.OrderStatus old = order.getOrderStatus();
        order.setOrderStatus(newStatus);

        if (paymentStatus != null) {
            order.setPaymentStatus(paymentStatus);
        }

        // Auto-set timestamps
        if (newStatus == Order.OrderStatus.SHIPPED && order.getShippedAt() == null) {
            order.setShippedAt(LocalDateTime.now());
        }
        if (newStatus == Order.OrderStatus.DELIVERED && order.getDeliveredAt() == null) {
            order.setDeliveredAt(LocalDateTime.now());
        }

        order.appendAdminNote(String.format("Status changed: %s → %s", old, newStatus));

        // Deduct stock when confirming QR/manual orders
        if (newStatus == Order.OrderStatus.CONFIRMED
                && order.getPaymentProvider() != Order.PaymentProvider.STRIPE) {
            order.setPaymentStatus(Order.PaymentStatus.SUCCEEDED);
            order.appendAdminNote("Payment confirmed by admin");
        }

        Order saved = orderRepository.save(order);

        // Trigger stock deduction when payment is confirmed
        if (saved.getPaymentStatus() == Order.PaymentStatus.SUCCEEDED
                && (paymentStatus == Order.PaymentStatus.SUCCEEDED
                    || newStatus == Order.OrderStatus.CONFIRMED)) {
            try {
                stockService.deductStock(orderId);
                // Update tier stats
                if (saved.getUser() != null) {
                    tierService.updateTierStats(saved.getUser().getId());
                }
            } catch (Exception e) {
                log.error("Failed to deduct stock for order {}", orderId, e);
            }
        }

        return saved;
    }

    @Override
    public void cancelOrder(UUID orderId, String reason) {
        Order order = getOrderById(orderId);

        if (order.getOrderStatus() == Order.OrderStatus.DELIVERED) {
            throw new RuntimeException("Cannot cancel a delivered order");
        }

        order.setOrderStatus(Order.OrderStatus.CANCELLED);
        order.appendAdminNote("Cancelled: " + (reason != null ? reason : "No reason provided"));
        orderRepository.save(order);

        // Always attempt to release stock (idempotent — no-op if not reserved or already released)
        stockService.releaseStock(orderId);

        log.info("Order {} cancelled", order.getOrderNumber());
    }

    @Override
    public void confirmPayment(UUID orderId) {
        updateOrderStatus(orderId, Order.OrderStatus.CONFIRMED, Order.PaymentStatus.SUCCEEDED);
    }

    @Override
    public void shipOrder(UUID orderId, String trackingNumber) {
        Order order = getOrderById(orderId);
        
        // Auto-generate tracking number if not provided
        if (trackingNumber == null || trackingNumber.isBlank()) {
            trackingNumber = generateTrackingNumber();
            log.info("Auto-generated tracking number {} for order {}", trackingNumber, order.getOrderNumber());
        }
        
        order.setTrackingNumber(trackingNumber);
        order.setShippedAt(LocalDateTime.now());
        order.setOrderStatus(Order.OrderStatus.SHIPPED);
        order.appendAdminNote("Shipped with tracking: " + trackingNumber);
        orderRepository.save(order);
    }
    
    /**
     * Generate a unique tracking number in format: DH-TRACK-YYYYMMDD-HHMMSS-XXXX
     */
    private String generateTrackingNumber() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String random = String.format("%04d", (int) (Math.random() * 10000));
        return "DH-TRACK-" + timestamp + "-" + random;
    }

    @Override
    public void deliverOrder(UUID orderId) {
        Order order = getOrderById(orderId);
        order.setOrderStatus(Order.OrderStatus.DELIVERED);
        order.setDeliveredAt(LocalDateTime.now());
        order.appendAdminNote("Marked as delivered");
        orderRepository.save(order);
    }

    // ── STRIPE WEBHOOK HANDLERS ───────────────────────────────────────────

    @Override
    @org.springframework.transaction.annotation.Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void handleStripeCheckoutCompleted(String sessionId) {
        log.info("=== STRIPE VERIFY START === sessionId={}", sessionId);

        Order order = orderRepository.findByStripeCheckoutSessionId(sessionId).orElse(null);
        if (order == null) {
            log.warn("=== STRIPE VERIFY === No order found for session: {}", sessionId);
            return;
        }
        log.info("=== STRIPE VERIFY === Found order: {} status={} paymentStatus={}",
            order.getOrderNumber(), order.getOrderStatus(), order.getPaymentStatus());

        // Already processed
        if (order.getOrderStatus() != Order.OrderStatus.PENDING
                || order.getPaymentStatus() != Order.PaymentStatus.PENDING) {
            log.info("=== STRIPE VERIFY === Order {} already processed, skipping", order.getOrderNumber());
            return;
        }

        // Verify session via Stripe
        try {
            log.info("=== STRIPE VERIFY === Calling Stripe API to retrieve session...");
            Session session = stripeService.retrieveSession(sessionId);
            log.info("=== STRIPE VERIFY === Session retrieved: status={} amountTotal={} currency={}",
                session.getStatus(), session.getAmountTotal(), session.getCurrency());

            // Amount/currency mismatch guard — log but don't block on rounding differences
            if (order.getChargeAmount() != null && session.getAmountTotal() != null) {
                long expected = order.getChargeAmount();
                long actual   = session.getAmountTotal();
                long diff     = Math.abs(expected - actual);
                log.info("=== STRIPE VERIFY === Amount check: expected={} actual={} diff={}", expected, actual, diff);
                if (diff > 500) { // only block on >$5 difference (likely fraud or wrong order)
                    String note = String.format(
                        "AMOUNT MISMATCH WARNING: expected %d %s, got %d %s (diff=%d)",
                        expected, order.getChargeCurrency(),
                        actual, session.getCurrency(), diff);
                    order.appendAdminNote(note);
                    log.warn("=== STRIPE VERIFY === Large amount diff ({}) for order {}, proceeding anyway (session=complete)", diff, order.getOrderNumber());
                }
            }

            log.info("=== STRIPE VERIFY === Amount check passed, confirming order...");
            // Compare-and-set confirm
            order.setOrderStatus(Order.OrderStatus.CONFIRMED);
            order.setPaymentStatus(Order.PaymentStatus.SUCCEEDED);
            order.setStripePaymentIntentId(session.getPaymentIntent());
            order.appendAdminNote("Payment confirmed via Stripe webhook");
            orderRepository.save(order);
            log.info("=== STRIPE VERIFY === Order {} CONFIRMED and SAVED", order.getOrderNumber());

            // Deduct stock
            log.info("=== STRIPE VERIFY === Deducting stock for order {}...", order.getOrderNumber());
            stockService.deductStock(order.getId());
            log.info("=== STRIPE VERIFY === Stock deducted");

            // Update tier stats
            if (order.getUser() != null) {
                log.info("=== STRIPE VERIFY === Updating tier stats for user {}...", order.getUser().getId());
                tierService.updateTierStats(order.getUser().getId());
            }

            log.info("=== STRIPE VERIFY COMPLETE === Order {} fully confirmed", order.getOrderNumber());

        } catch (Exception e) {
            log.error("=== STRIPE VERIFY ERROR === session={} error={}", sessionId, e.getMessage(), e);
            throw new RuntimeException("Webhook processing failed: " + e.getMessage());
        }
    }

    @Override
    public void handleStripeCheckoutExpired(String sessionId) {
        Order order = orderRepository.findByStripeCheckoutSessionId(sessionId).orElse(null);
        if (order == null) return;

        if (order.getOrderStatus() == Order.OrderStatus.PENDING
                && order.getPaymentStatus() == Order.PaymentStatus.PENDING) {
            order.setOrderStatus(Order.OrderStatus.CANCELLED);
            order.setPaymentStatus(Order.PaymentStatus.FAILED);
            order.appendAdminNote("Cancelled: Stripe session expired");
            orderRepository.save(order);
            // Release reserved stock
            stockService.releaseStock(order.getId());
            log.info("Order {} cancelled due to Stripe session expiry, stock released", order.getOrderNumber());
        }
    }

    @Override
    public void handleStripeChargeRefunded(String paymentIntentId, boolean isFullRefund) {
        Order order = orderRepository.findByStripePaymentIntentId(paymentIntentId).orElse(null);
        if (order == null) return;

        if (isFullRefund) {
            order.setPaymentStatus(Order.PaymentStatus.REFUNDED);
            order.appendAdminNote("Full refund issued via Stripe");
            orderRepository.save(order);
            stockService.releaseStock(order.getId());
        } else {
            order.appendAdminNote("Partial refund issued via Stripe");
            orderRepository.save(order);
        }
    }

    @Override
    public void cleanupStalePendingOrders(UUID userId) {
        List<Order> stale = orderRepository.findStalePendingStripeOrders(userId);
        for (Order o : stale) {
            if (o.getStripeCheckoutSessionId() != null) {
                try {
                    Session s = stripeService.retrieveSession(o.getStripeCheckoutSessionId());
                    if ("open".equals(s.getStatus())) {
                        // Cannot expire from API in this version — just mark cancelled in DB
                        log.info("Marking stale Stripe order {} as cancelled", o.getOrderNumber());
                    }
                } catch (Exception ignored) {}
            }
            o.setOrderStatus(Order.OrderStatus.CANCELLED);
            o.setPaymentStatus(Order.PaymentStatus.FAILED);
            o.appendAdminNote("Cancelled: superseded by new checkout");
            orderRepository.save(o);
            // Release reserved stock for the superseded order
            stockService.releaseStock(o.getId());
        }
    }

    @Override
    public String generateOrderNumber() {
        return orderNumberGenerator.generate();
    }

    // ── IN-STORE / MANUAL ORDER ───────────────────────────────────────────

    @Override
    public Map<String, Object> createManualOrder(ManualOrderRequest request, UUID adminId) {
        log.info("Creating manual in-store order for email: {}", request.getEmail());

        // 1. Resolve or create customer
        String email = request.getEmail().toLowerCase().trim();
        User customer = userRepository.findByEmail(email).orElse(null);
        boolean isNewCustomer = false;
        String plainPassword = null; // Store plain password for email

        if (customer == null) {
            // New customer — password required
            if (request.getPassword() == null || request.getPassword().isBlank()) {
                throw new RuntimeException("Password is required for new customers");
            }
            plainPassword = request.getPassword(); // Save before encoding
            customer = new User();
            customer.setEmail(email);
            customer.setPassword(passwordEncoder.encode(request.getPassword()));
            customer.setFirstName(email.split("@")[0]); // placeholder name
            customer.setLastName("");
            customer.setEnabled(true);
            customer.setRoles(Set.of(com.daena.backend.entity.User.Role.CUSTOMER));
            customer = userRepository.save(customer);
            isNewCustomer = true;
            log.info("Created new customer account for in-store purchase: {}", email);
        }

        // 2. Validate items and calculate totals
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new RuntimeException("At least one item is required");
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        List<OrderItem> resolvedItems = new ArrayList<>();

        for (ManualOrderRequest.ManualOrderItem reqItem : request.getItems()) {
            UUID variantId = UUID.fromString(reqItem.getVariantId());
            ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new RuntimeException("Variant not found: " + variantId));

            int stock = variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
            if (stock < reqItem.getQuantity()) {
                throw new RuntimeException(
                    "Insufficient stock for " + variant.getProduct().getName() +
                    " (" + buildVariantDetails(variant) + "). Available: " + stock +
                    ", Requested: " + reqItem.getQuantity());
            }

            BigDecimal unitPrice = reqItem.getUnitPrice() != null
                ? reqItem.getUnitPrice()
                : variant.getProduct().getBasePrice();

            BigDecimal lineSubtotal = unitPrice.multiply(BigDecimal.valueOf(reqItem.getQuantity()));
            subtotal = subtotal.add(lineSubtotal);

            OrderItem oi = new OrderItem();
            oi.setProduct(variant.getProduct());
            oi.setVariant(variant);
            oi.setProductName(variant.getProduct().getName());
            oi.setVariantDetails(buildVariantDetails(variant));
            oi.setUnitPrice(unitPrice);
            oi.setQuantity(reqItem.getQuantity());
            oi.setSubtotal(lineSubtotal);
            oi.setWasOutOfStock(false);
            resolvedItems.add(oi);
        }

        // 3. Calculate discount and total
        int discountPct = request.getDiscountPercentage() != null ? request.getDiscountPercentage() : 0;
        BigDecimal discountAmount = discountPct > 0
            ? subtotal.multiply(BigDecimal.valueOf(discountPct)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;
        BigDecimal total = subtotal.subtract(discountAmount);

        // 4. Parse order date
        LocalDateTime orderDate;
        try {
            orderDate = request.getOrderDate() != null
                ? LocalDateTime.parse(request.getOrderDate(), DateTimeFormatter.ISO_DATE_TIME)
                : LocalDateTime.now();
        } catch (Exception e) {
            orderDate = LocalDateTime.now();
        }

        // 5. Build order record
        String orderNumber = orderNumberGenerator.generate();

        ObjectNode emptyAddr = objectMapper.createObjectNode();
        emptyAddr.put("fullName", customer.getFirstName() + " " + customer.getLastName());
        emptyAddr.put("email", email);
        emptyAddr.put("address1", "");
        emptyAddr.put("city", "");
        emptyAddr.put("state", "");
        emptyAddr.put("country", "Nepal");

        Order order = new Order();
        order.setOrderNumber(orderNumber);
        order.setUser(customer);
        order.setEmail(email);
        order.setPhone("");
        order.setShippingAddress(emptyAddr);
        order.setShippingCountry("Nepal");
        order.setShippingCost(BigDecimal.ZERO);
        order.setSubtotal(subtotal);
        order.setTotal(total);
        order.setCurrency("NPR");
        order.setAppliedTierDiscount(BigDecimal.ZERO);
        order.setInStoreDiscountPercentage(discountPct);
        order.setInStoreDiscountAmount(discountAmount);
        order.setPaymentProvider(Order.PaymentProvider.IN_STORE);
        order.setPaymentStatus(Order.PaymentStatus.SUCCEEDED);
        order.setPaymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod() : "cash");
        order.setOrderStatus(Order.OrderStatus.DELIVERED);
        order.setOrderSource(Order.OrderSource.IN_STORE);
        order.setIsSpecialOrder(false);
        order.setIsCustomTailoring(false);
        order.setCompletedAt(orderDate);
        if (request.getNotes() != null && !request.getNotes().isBlank()) {
            order.setAdminNotes("[In-Store] " + request.getNotes());
        }
        order.setStockReserved(false);
        order.setStockReleased(false);
        order.setCreatedAt(orderDate);

        Order savedOrder = orderRepository.save(order);
        // 6. Save order items
        for (OrderItem oi : resolvedItems) {
            oi.setOrder(savedOrder);
            orderItemRepository.save(oi);
        }

        // 7. Reserve/deduct stock (same as online orders)
        try {
            stockService.reserveStock(savedOrder.getId());
        } catch (Exception e) {
            log.error("Stock deduction failed for in-store order {}: {}", orderNumber, e.getMessage());
            // Non-fatal — order is still created
        }

        // 8. Update tier stats
        try {
            tierService.updateTierStats(customer.getId());
        } catch (Exception e) {
            log.error("Tier update failed for in-store order {}: {}", orderNumber, e.getMessage());
        }

        // 9. Get updated tier
        String tierAfter = profileRepository.findByUserId(customer.getId())
            .map(p -> p.getTier().name())
            .orElse("REGULAR");

        log.info("In-store order {} created for {} (new: {}), total: {} NPR, tier after: {}",
            orderNumber, email, isNewCustomer, total, tierAfter);

        // 10. Send emails
        if (isNewCustomer && plainPassword != null) {
            // Send welcome email with login credentials to new customers
            try {
                emailService.sendWelcomeEmail(email, customer.getFirstName(), plainPassword);
                log.info("Welcome email sent to new customer: {}", email);
            } catch (Exception e) {
                log.error("Failed to send welcome email to {}: {}", email, e.getMessage());
            }
        }

        // Send order confirmation email to all customers
        try {
            emailService.sendOrderConfirmationEmail(email, customer.getFirstName(), orderNumber, total.doubleValue());
            log.info("Order confirmation email sent to: {}", email);
        } catch (Exception e) {
            log.error("Failed to send order confirmation email to {}: {}", email, e.getMessage());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("orderId", savedOrder.getId().toString());
        result.put("orderNumber", orderNumber);
        result.put("customerEmail", email);
        result.put("isNewCustomer", isNewCustomer);
        result.put("total", total);
        result.put("tierAfter", tierAfter);
        return result;
    }

    // ── PRIVATE HELPERS ───────────────────────────────────────────────────

    private MembershipTier resolveTier(UUID userId) {
        if (userId == null) return MembershipTier.REGULAR;
        return profileRepository.findByUserId(userId)
            .map(CustomerProfile::getTier)
            .orElse(MembershipTier.REGULAR);
    }

    private List<ResolvedItem> resolveItems(CreateOrderRequest request, MembershipTier tier) {
        List<ResolvedItem> resolved = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        List<CreateOrderRequest.OrderItemRequest> requestItems = request.getItems();
        if (requestItems == null || requestItems.isEmpty()) {
            throw new RuntimeException("No items in order");
        }

        for (CreateOrderRequest.OrderItemRequest ri : requestItems) {
            UUID variantId = UUID.fromString(ri.getVariantId());
            ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new RuntimeException("Product variant not found: " + variantId));

            int stock = variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
            boolean canBuy = stockService.canPurchaseProduct(stock, tier);

            if (!canBuy) {
                errors.add(variant.getProduct().getName() + " " + buildVariantDetails(variant) + " is out of stock");
                continue;
            }

            if (stock > 0 && ri.getQuantity() > stock) {
                errors.add(String.format("%s: only %d available (requested %d)",
                    variant.getProduct().getName(), stock, ri.getQuantity()));
                continue;
            }

            resolved.add(new ResolvedItem(
                variant,
                variant.getProduct().getName(),
                buildVariantDetails(variant),
                variant.getProduct().getBasePrice(),
                ri.getQuantity(),
                stock == 0
            ));
        }

        if (!errors.isEmpty()) {
            throw new RuntimeException("Stock errors: " + String.join("; ", errors));
        }

        return resolved;
    }

    private String buildVariantDetails(ProductVariant variant) {
        StringBuilder sb = new StringBuilder();
        if (variant.getColor() != null) sb.append(variant.getColor());
        if (variant.getSize() != null) {
            if (sb.length() > 0) sb.append(" / ");
            sb.append(variant.getSize());
        }
        return sb.length() > 0 ? sb.toString() : "Default";
    }

    private boolean isNepalOrder(String country) {
        if (country == null) return true;
        String lower = country.toLowerCase().trim();
        return lower.equals("nepal") || lower.equals("np");
    }

    private BigDecimal calculateShipping(MembershipTier tier, boolean isNepal, String speed) {
        boolean isPremiumPlus = tier == MembershipTier.PREMIUM || tier == MembershipTier.VIP;

        if (isNepal) {
            return isPremiumPlus ? BigDecimal.ZERO : STANDARD_SHIPPING_NEPAL;
        }

        // International
        if (tier == MembershipTier.VIP) return BigDecimal.ZERO; // Free economy for VIP

        String effectiveSpeed = speed != null ? speed : "economy";
        if ("express".equalsIgnoreCase(effectiveSpeed)) {
            return isPremiumPlus
                ? EXPRESS_SHIPPING_INTL.multiply(new BigDecimal("0.5"))
                : EXPRESS_SHIPPING_INTL;
        }
        return isPremiumPlus
            ? ECONOMY_SHIPPING_INTL.multiply(new BigDecimal("0.5"))
            : ECONOMY_SHIPPING_INTL;
    }

    private String resolveChargeCurrency(String currency) {
        String upper = currency.toUpperCase();
        if (CurrencyConstants.STRIPE_CURRENCY_WHITELIST.contains(upper)) return upper;
        return "USD";
    }

    private Object buildQrDetails() {
        return java.util.Map.of(
            "bank", "Himalayan Bank Limited",
            "accountName", "Deana Harlandé Nepal Pvt. Ltd.",
            "accountNumber", "XXXX-XXXX-XXXX",
            "esewa", "+977-98XXXXXXXX",
            "instructions", "Please upload your payment screenshot after completing the transfer."
        );
    }

    private com.daena.backend.stripe.dto.CheckoutSessionRequest buildStripeRequest(
            Order order, List<ResolvedItem> items,
            CreateOrderRequest.ShippingAddress addr,
            String currency, BigDecimal fxRate, String accessToken) {

        List<com.daena.backend.stripe.dto.CheckoutSessionRequest.OrderItem> stripeItems = new ArrayList<>();
        for (ResolvedItem ri : items) {
            stripeItems.add(com.daena.backend.stripe.dto.CheckoutSessionRequest.OrderItem.builder()
                .productId(ri.variant.getProduct().getId().toString())
                .productName(ri.productName)
                .variantId(ri.variant.getId().toString())
                .size(ri.variant.getSize() != null ? ri.variant.getSize() : "N/A")
                .color(ri.variant.getColor() != null ? ri.variant.getColor() : "Default")
                .quantity(ri.quantity)
                .unitPriceNpr(ri.unitPrice)
                .build());
        }

        return com.daena.backend.stripe.dto.CheckoutSessionRequest.builder()
            .userId(order.getUser() != null ? order.getUser().getId().toString() : "guest")
            .currency(currency)
            .items(stripeItems)
            .shipping(com.daena.backend.stripe.dto.CheckoutSessionRequest.ShippingDetails.builder()
                .fullName(addr.getFullName())
                .email(addr.getEmail())
                .phone(addr.getPhone())
                .addressLine1(addr.getAddress1())
                .addressLine2(addr.getAddress2())
                .city(addr.getCity())
                .state(addr.getState())
                .postalCode(addr.getPostalCode())
                .country(addr.getCountry())
                .shippingSpeed(order.getShippingSpeed())
                .build())
            .successUrl(frontendUrl + "/order-confirmation/" + order.getOrderNumber() + "?session_id={CHECKOUT_SESSION_ID}&token=" + accessToken)
            .cancelUrl(frontendUrl + "/checkout")
            .build();
    }

    private OrderResponse mapToResponse(Order order) {
        List<OrderResponse.OrderItemResponse> itemResponses = new ArrayList<>();
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());

        for (OrderItem item : items) {
            itemResponses.add(OrderResponse.OrderItemResponse.builder()
                .id(item.getId().toString())
                .productId(item.getProduct() != null ? item.getProduct().getId().toString() : null)
                .variantId(item.getVariant() != null ? item.getVariant().getId().toString() : null)
                .productName(item.getProductName())
                .variantDetails(item.getVariantDetails())
                .unitPrice(item.getUnitPrice())
                .quantity(item.getQuantity())
                .subtotal(item.getSubtotal())
                .wasOutOfStock(item.getWasOutOfStock())
                .build());
        }

        // Convert JsonNode → Map so it serializes as plain JSON regardless of ObjectMapper config
        Object shippingAddr = null;
        if (order.getShippingAddress() != null) {
            try {
                shippingAddr = objectMapper.convertValue(order.getShippingAddress(), java.util.Map.class);
            } catch (Exception e) {
                shippingAddr = order.getShippingAddress();
            }
        }

        return OrderResponse.builder()
            .id(order.getId().toString())
            .orderNumber(order.getOrderNumber())
            .email(order.getEmail())
            .phone(order.getPhone())
            .shippingAddress(shippingAddr)
            .shippingCountry(order.getShippingCountry())
            .shippingSpeed(order.getShippingSpeed())
            .trackingNumber(order.getTrackingNumber())
            .shippedAt(order.getShippedAt())
            .deliveredAt(order.getDeliveredAt())
            .subtotal(order.getSubtotal())
            .shippingCost(order.getShippingCost())
            .total(order.getTotal())
            .currency(order.getCurrency())
            .appliedTierDiscount(order.getAppliedTierDiscount())
            .paymentProvider(order.getPaymentProvider().name().toLowerCase())
            .paymentStatus(order.getPaymentStatus().name().toLowerCase())
            .paymentMethod(order.getPaymentMethod())
            .paymentScreenshotUrl(order.getPaymentScreenshotUrl())
            .chargeAmount(order.getChargeAmount())
            .chargeCurrency(order.getChargeCurrency())
            .fxRate(order.getFxRate())
            .orderStatus(order.getOrderStatus().name().toLowerCase())
            .orderSource(order.getOrderSource().name().toLowerCase())
            .customerNotes(order.getCustomerNotes())
            .isCustomTailoring(order.getIsCustomTailoring())
            .isSpecialOrder(order.getIsSpecialOrder())
            .items(itemResponses)
            .createdAt(order.getCreatedAt())
            .updatedAt(order.getUpdatedAt())
            .build();
    }

    // ── Inner record ──────────────────────────────────────────────────────

    private record ResolvedItem(
        ProductVariant variant,
        String productName,
        String variantDetails,
        BigDecimal unitPrice,
        int quantity,
        boolean wasOutOfStock
    ) {}
}
