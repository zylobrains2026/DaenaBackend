package com.daena.backend.order.controller;

import com.daena.backend.order.model.Order;
import com.daena.backend.order.repository.OrderItemRepository;
import com.daena.backend.order.repository.OrderRepository;
import com.daena.backend.productCategory.repository.CategoryRepository;
import com.daena.backend.productCategory.repository.ProductRepository;
import com.daena.backend.productCategory.repository.ProductVariantRepository;
import com.daena.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class AnalyticsController {

    @Autowired private OrderRepository       orderRepo;
    @Autowired private OrderItemRepository   orderItemRepo;
    @Autowired private ProductRepository     productRepo;
    @Autowired private ProductVariantRepository variantRepo;
    @Autowired private CategoryRepository    categoryRepo;
    @Autowired private UserRepository        userRepo;

    // ── Utility ────────────────────────────────────────────────────────────

    private LocalDate resolveFrom(LocalDate from) {
        return from != null ? from : LocalDate.now().withDayOfMonth(1);
    }
    private LocalDate resolveTo(LocalDate to) {
        return to != null ? to : LocalDate.now();
    }

    /** Orders that count as "revenue" — not cancelled, payment succeeded */
    private boolean isRevenue(Order o) {
        return o.getPaymentStatus() == Order.PaymentStatus.SUCCEEDED
            && o.getOrderStatus()   != Order.OrderStatus.CANCELLED;
    }

    private boolean inWindow(Order o, LocalDateTime start, LocalDateTime end) {
        return !o.getCreatedAt().isBefore(start) && o.getCreatedAt().isBefore(end);
    }

    private double changePct(double current, double previous) {
        if (previous == 0) return current > 0 ? 100.0 : 0.0;
        return Math.round(((current - previous) / previous) * 1000.0) / 10.0;
    }

    // ── 1. OVERVIEW ────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> overview(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        LocalDate df = resolveFrom(from), dt = resolveTo(to);
        LocalDateTime start = df.atStartOfDay();
        LocalDateTime end   = dt.plusDays(1).atStartOfDay();

        // Current window
        List<Order> cur = orderRepo.findAll().stream()
                .filter(o -> inWindow(o, start, end))
                .collect(Collectors.toList());

        // Previous window (same length)
        long days   = ChronoUnit.DAYS.between(df, dt) + 1;
        LocalDateTime pEnd   = start;
        LocalDateTime pStart = pEnd.minusDays(days);
        List<Order> prev = orderRepo.findAll().stream()
                .filter(o -> inWindow(o, pStart, pEnd))
                .collect(Collectors.toList());

        // Revenue (only SUCCEEDED + not CANCELLED)
        double revenue = cur.stream().filter(this::isRevenue)
                .mapToDouble(o -> o.getTotal() == null ? 0 : o.getTotal().doubleValue()).sum();
        double prevRevenue = prev.stream().filter(this::isRevenue)
                .mapToDouble(o -> o.getTotal() == null ? 0 : o.getTotal().doubleValue()).sum();

        // Shipping revenue
        double shippingRevenue = cur.stream().filter(this::isRevenue)
                .mapToDouble(o -> o.getShippingCost() == null ? 0 : o.getShippingCost().doubleValue()).sum();

        // Net revenue = gross - discounts
        double discounts = cur.stream().filter(this::isRevenue)
                .mapToDouble(o -> {
                    BigDecimal d = o.getAppliedTierDiscount();
                    return d == null ? 0 : d.doubleValue();
                }).sum();
        double netRevenue = revenue - discounts;

        // Orders
        long totalOrders = cur.size();
        long prevOrders  = prev.size();
        long pendingOrders     = cur.stream().filter(o -> o.getOrderStatus() == Order.OrderStatus.PENDING).count();
        long cancelledOrders   = cur.stream().filter(o -> o.getOrderStatus() == Order.OrderStatus.CANCELLED).count();
        long deliveredOrders   = cur.stream().filter(o -> o.getOrderStatus() == Order.OrderStatus.DELIVERED).count();

        // Items sold
        long itemsSold = cur.stream().filter(this::isRevenue)
                .flatMap(o -> o.getItems().stream())
                .mapToLong(i -> i.getQuantity()).sum();

        // AOV from succeeded orders
        long paidOrders = cur.stream().filter(this::isRevenue).count();
        double aov = paidOrders == 0 ? 0 : revenue / paidOrders;
        double prevPaid = prev.stream().filter(this::isRevenue).count();
        double prevAov  = prevPaid == 0 ? 0 :
                prev.stream().filter(this::isRevenue)
                        .mapToDouble(o -> o.getTotal() == null ? 0 : o.getTotal().doubleValue())
                        .sum() / prevPaid;

        // Customers
        long totalCustomers = userRepo.count();
        // New customers in window (registered)
        long newCustomers = userRepo.findAll().stream()
                .filter(u -> u.getCreatedAt() != null && !u.getCreatedAt().isBefore(start) && u.getCreatedAt().isBefore(end))
                .count();

        // Revenue by day (seeded)
        Map<String, Double> dailyMap = new LinkedHashMap<>();
        for (LocalDate d = df; !d.isAfter(dt); d = d.plusDays(1)) dailyMap.put(d.toString(), 0.0);
        cur.stream().filter(this::isRevenue).forEach(o -> {
            String key = o.getCreatedAt().toLocalDate().toString();
            dailyMap.merge(key, o.getTotal() == null ? 0 : o.getTotal().doubleValue(), Double::sum);
        });
        List<Map<String, Object>> dailyRevenue = dailyMap.entrySet().stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", e.getKey());
            m.put("revenue", Math.round(e.getValue() * 100) / 100.0);
            return m;
        }).collect(Collectors.toList());

        // Orders by day
        Map<String, Long> ordersPerDay = new LinkedHashMap<>();
        for (LocalDate d = df; !d.isAfter(dt); d = d.plusDays(1)) ordersPerDay.put(d.toString(), 0L);
        cur.forEach(o -> {
            String key = o.getCreatedAt().toLocalDate().toString();
            ordersPerDay.merge(key, 1L, Long::sum);
        });
        List<Map<String, Object>> dailyOrders = ordersPerDay.entrySet().stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", e.getKey());
            m.put("orders", e.getValue());
            return m;
        }).collect(Collectors.toList());

        // Status distribution
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (Order.OrderStatus s : Order.OrderStatus.values()) byStatus.put(s.name().toLowerCase(), 0L);
        cur.forEach(o -> byStatus.merge(o.getOrderStatus().name().toLowerCase(), 1L, Long::sum));

        // Payment provider
        Map<String, Double> byProvider = new LinkedHashMap<>();
        cur.stream().filter(this::isRevenue).filter(o -> o.getPaymentProvider() != null).forEach(o -> {
            String key = o.getPaymentProvider().name();
            byProvider.merge(key, o.getTotal() == null ? 0 : o.getTotal().doubleValue(), Double::sum);
        });

        // Source
        Map<String, Long> bySource = new LinkedHashMap<>();
        cur.forEach(o -> bySource.merge(
            o.getOrderSource() != null ? o.getOrderSource().name().toLowerCase() : "online",
            1L, Long::sum));

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("period",          Map.of("from", df.toString(), "to", dt.toString()));
        resp.put("totalRevenue",    Math.round(revenue      * 100) / 100.0);
        resp.put("netRevenue",      Math.round(netRevenue   * 100) / 100.0);
        resp.put("shippingRevenue", Math.round(shippingRevenue * 100) / 100.0);
        resp.put("totalDiscounts",  Math.round(discounts    * 100) / 100.0);
        resp.put("totalOrders",     totalOrders);
        resp.put("pendingOrders",   pendingOrders);
        resp.put("cancelledOrders", cancelledOrders);
        resp.put("deliveredOrders", deliveredOrders);
        resp.put("itemsSold",       itemsSold);
        resp.put("aov",             Math.round(aov  * 100) / 100.0);
        resp.put("totalCustomers",  totalCustomers);
        resp.put("newCustomers",    newCustomers);
        // change %
        resp.put("revenueChangePct", changePct(revenue,    prevRevenue));
        resp.put("ordersChangePct",  changePct(totalOrders, prevOrders));
        resp.put("aovChangePct",     changePct(aov, prevAov));
        // charts
        resp.put("dailyRevenue",  dailyRevenue);
        resp.put("dailyOrders",   dailyOrders);
        resp.put("byStatus",      byStatus);
        resp.put("byProvider",    byProvider);
        resp.put("bySource",      bySource);
        return ResponseEntity.ok(resp);
    }

    // ── 2. PRODUCTS ────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    @GetMapping("/products")
    public ResponseEntity<Map<String, Object>> products(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        LocalDate df = resolveFrom(from), dt = resolveTo(to);
        LocalDateTime start = df.atStartOfDay();
        LocalDateTime end   = dt.plusDays(1).atStartOfDay();

        // Revenue + units per product name (using snapshot)
        Map<String, double[]> productStats = new LinkedHashMap<>(); // [revenue, units]
        orderRepo.findAll().stream()
                .filter(o -> inWindow(o, start, end) && isRevenue(o))
                .flatMap(o -> o.getItems().stream())
                .forEach(item -> {
                    String name = item.getProductName();
                    productStats.computeIfAbsent(name, k -> new double[]{0, 0});
                    productStats.get(name)[0] += item.getSubtotal() == null ? 0 : item.getSubtotal().doubleValue();
                    productStats.get(name)[1] += item.getQuantity();
                });

        // Top 10 by revenue
        List<Map<String, Object>> topByRevenue = productStats.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue()[0], a.getValue()[0]))
                .limit(10)
                .map(e -> mapOf("name", e.getKey(),
                                "revenue", Math.round(e.getValue()[0] * 100) / 100.0,
                                "units",   (long) e.getValue()[1]))
                .collect(Collectors.toList());

        // Top 10 by units
        List<Map<String, Object>> topByUnits = productStats.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue()[1], a.getValue()[1]))
                .limit(10)
                .map(e -> mapOf("name", e.getKey(),
                                "revenue", Math.round(e.getValue()[0] * 100) / 100.0,
                                "units",   (long) e.getValue()[1]))
                .collect(Collectors.toList());

        // Category revenue breakdown (via subcategory → product)
        Map<String, double[]> catStats = new LinkedHashMap<>();
        orderRepo.findAll().stream()
                .filter(o -> inWindow(o, start, end) && isRevenue(o))
                .flatMap(o -> o.getItems().stream())
                .forEach(item -> {
                    if (item.getProduct() != null
                            && item.getProduct().getSubcategory() != null
                            && item.getProduct().getSubcategory().getCategory() != null) {
                        String cat = item.getProduct().getSubcategory().getCategory().getName();
                        catStats.computeIfAbsent(cat, k -> new double[]{0, 0});
                        catStats.get(cat)[0] += item.getSubtotal() == null ? 0 : item.getSubtotal().doubleValue();
                        catStats.get(cat)[1] += item.getQuantity();
                    }
                });

        List<Map<String, Object>> categoryBreakdown = catStats.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue()[0], a.getValue()[0]))
                .map(e -> mapOf("name", e.getKey(),
                                "revenue", Math.round(e.getValue()[0] * 100) / 100.0,
                                "units",   (long) e.getValue()[1]))
                .collect(Collectors.toList());

        // Total product catalog stats
        long totalProducts  = productRepo.count();
        long activeProducts = productRepo.findAll().stream().filter(p -> Boolean.TRUE.equals(p.getIsActive())).count();
        long noSales = productRepo.findAll().stream()
                .filter(p -> Boolean.TRUE.equals(p.getIsActive())
                        && !productStats.containsKey(p.getName()))
                .count();

        // Inventory: low stock variants (<=5)
        long lowStockVariants  = variantRepo.findAll().stream()
                .filter(v -> v.getStockQuantity() != null && v.getStockQuantity() <= 5 && v.getStockQuantity() > 0).count();
        long outOfStockVariants = variantRepo.findAll().stream()
                .filter(v -> v.getStockQuantity() != null && v.getStockQuantity() == 0).count();
        long totalStockUnits = variantRepo.findAll().stream()
                .mapToLong(v -> v.getStockQuantity() == null ? 0 : v.getStockQuantity()).sum();

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("period",           Map.of("from", df.toString(), "to", dt.toString()));
        resp.put("totalProducts",    totalProducts);
        resp.put("activeProducts",   activeProducts);
        resp.put("productsNoSales",  noSales);
        resp.put("totalStockUnits",  totalStockUnits);
        resp.put("lowStockVariants", lowStockVariants);
        resp.put("outOfStockVariants", outOfStockVariants);
        resp.put("topByRevenue",     topByRevenue);
        resp.put("topByUnits",       topByUnits);
        resp.put("categoryBreakdown", categoryBreakdown);
        return ResponseEntity.ok(resp);
    }

    // ── 3. CUSTOMERS ───────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    @GetMapping("/customers")
    public ResponseEntity<Map<String, Object>> customers(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        LocalDate df = resolveFrom(from), dt = resolveTo(to);
        LocalDateTime start = df.atStartOfDay();
        LocalDateTime end   = dt.plusDays(1).atStartOfDay();

        // All paid orders in window
        List<Order> paid = orderRepo.findAll().stream()
                .filter(o -> inWindow(o, start, end) && isRevenue(o))
                .collect(Collectors.toList());

        // Spend per email
        Map<String, Double>  spendMap  = new HashMap<>();
        Map<String, Integer> countMap  = new HashMap<>();
        paid.forEach(o -> {
            String email = o.getEmail();
            spendMap.merge(email, o.getTotal() == null ? 0 : o.getTotal().doubleValue(), Double::sum);
            countMap.merge(email, 1, Integer::sum);
        });

        // Top 10 spenders
        List<Map<String, Object>> topSpenders = spendMap.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(10)
                .map(e -> mapOf(
                        "email",      e.getKey(),
                        "totalSpend", Math.round(e.getValue() * 100) / 100.0,
                        "orders",     countMap.getOrDefault(e.getKey(), 0)))
                .collect(Collectors.toList());

        // New vs returning in window (returning = more than 1 order across ALL time)
        Map<String, Long> lifetimeCounts = new HashMap<>();
        orderRepo.findAll().stream().filter(this::isRevenue)
                .forEach(o -> lifetimeCounts.merge(o.getEmail(), 1L, Long::sum));

        Set<String> windowEmails = paid.stream().map(Order::getEmail).collect(Collectors.toSet());
        long returning = windowEmails.stream().filter(e -> lifetimeCounts.getOrDefault(e, 0L) > 1).count();
        long newBuyers = windowEmails.size() - returning;

        // New registrations per day
        Map<String, Long> regByDay = new LinkedHashMap<>();
        for (LocalDate d = df; !d.isAfter(dt); d = d.plusDays(1)) regByDay.put(d.toString(), 0L);
        userRepo.findAll().stream()
                .filter(u -> u.getCreatedAt() != null && !u.getCreatedAt().isBefore(start) && u.getCreatedAt().isBefore(end))
                .forEach(u -> regByDay.merge(u.getCreatedAt().toLocalDate().toString(), 1L, Long::sum));

        List<Map<String, Object>> registrationTrend = regByDay.entrySet().stream()
                .map(e -> mapOf("date", e.getKey(), "registrations", e.getValue()))
                .collect(Collectors.toList());

        // CLV: avg lifetime spend among customers who have ordered
        double avgClv = spendMap.isEmpty() ? 0 :
                spendMap.values().stream().mapToDouble(d -> d).average().orElse(0);
        double avgOrdersPerCustomer = countMap.isEmpty() ? 0 :
                countMap.values().stream().mapToDouble(d -> d).average().orElse(0);

        // Customers with no purchases
        long totalCustomers   = userRepo.count();
        long newCustomersReg  = userRepo.findAll().stream()
                .filter(u -> u.getCreatedAt() != null && !u.getCreatedAt().isBefore(start) && u.getCreatedAt().isBefore(end))
                .count();

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("period",                  Map.of("from", df.toString(), "to", dt.toString()));
        resp.put("totalCustomers",          totalCustomers);
        resp.put("newRegistrations",        newCustomersReg);
        resp.put("uniqueBuyers",            windowEmails.size());
        resp.put("returningBuyers",         returning);
        resp.put("newBuyers",               newBuyers);
        resp.put("avgClv",                  Math.round(avgClv * 100) / 100.0);
        resp.put("avgOrdersPerCustomer",    Math.round(avgOrdersPerCustomer * 10) / 10.0);
        resp.put("topSpenders",             topSpenders);
        resp.put("registrationTrend",       registrationTrend);
        return ResponseEntity.ok(resp);
    }

    // ── 4. INVENTORY ───────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    @GetMapping("/inventory")
    public ResponseEntity<Map<String, Object>> inventory() {

        List<com.daena.backend.productCategory.model.ProductVariant> allVariants = variantRepo.findAll();

        long totalVariants    = allVariants.size();
        long inStockVariants  = allVariants.stream().filter(v -> v.getStockQuantity() != null && v.getStockQuantity() > 5).count();
        long lowStockVariants = allVariants.stream().filter(v -> v.getStockQuantity() != null && v.getStockQuantity() > 0 && v.getStockQuantity() <= 5).count();
        long outOfStock       = allVariants.stream().filter(v -> v.getStockQuantity() != null && v.getStockQuantity() == 0).count();
        long totalUnits       = allVariants.stream().mapToLong(v -> v.getStockQuantity() == null ? 0 : v.getStockQuantity()).sum();

        // Stock distribution by size
        Map<String, Long> bySize = new LinkedHashMap<>();
        allVariants.forEach(v -> bySize.merge(v.getSize(), (long)(v.getStockQuantity() == null ? 0 : v.getStockQuantity()), Long::sum));

        // Low stock items list (top 20)
        List<Map<String, Object>> lowStockList = allVariants.stream()
                .filter(v -> v.getStockQuantity() != null && v.getStockQuantity() <= 10)
                .sorted(Comparator.comparingInt(v -> (v.getStockQuantity() == null ? 0 : v.getStockQuantity())))
                .limit(20)
                .map(v -> {
                    String productName = v.getProduct() != null ? v.getProduct().getName() : "Unknown";
                    return mapOf(
                        "product",  productName,
                        "size",     v.getSize(),
                        "color",    v.getColor(),
                        "sku",      v.getSku(),
                        "stock",    v.getStockQuantity()
                    );
                })
                .collect(Collectors.toList());

        // Status pie
        List<Map<String, Object>> stockStatus = List.of(
            mapOf("name", "In Stock",   "value", inStockVariants),
            mapOf("name", "Low Stock",  "value", lowStockVariants),
            mapOf("name", "Out of Stock","value", outOfStock)
        );

        // Size distribution bar
        List<Map<String, Object>> sizeDistribution = bySize.entrySet().stream()
                .map(e -> mapOf("size", e.getKey(), "units", e.getValue()))
                .collect(Collectors.toList());

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("totalVariants",    totalVariants);
        resp.put("inStockVariants",  inStockVariants);
        resp.put("lowStockVariants", lowStockVariants);
        resp.put("outOfStockVariants", outOfStock);
        resp.put("totalUnits",       totalUnits);
        resp.put("stockStatus",      stockStatus);
        resp.put("sizeDistribution", sizeDistribution);
        resp.put("lowStockList",     lowStockList);
        return ResponseEntity.ok(resp);
    }

    // ── Helper ─────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private Map<String, Object> mapOf(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length - 1; i += 2) m.put(kv[i].toString(), kv[i + 1]);
        return m;
    }
}
