package com.daena.backend.order.controller;

import com.daena.backend.order.model.Order;
import com.daena.backend.order.repository.OrderRepository;
import com.daena.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasRole('ADMIN')")
public class ReportsController {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * GET /api/admin/reports/summary?from=2026-01-01&to=2026-12-31
     *
     * Returns all KPIs + breakdowns needed for the reports page.
     */
    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getSummary(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        // Default: current month
        if (from == null) from = LocalDate.now().withDayOfMonth(1);
        if (to   == null) to   = LocalDate.now();

        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end   = to.plusDays(1).atStartOfDay(); // exclusive upper bound

        List<Order> orders = orderRepository.findAll().stream()
                .filter(o -> !o.getCreatedAt().isBefore(start) && o.getCreatedAt().isBefore(end))
                .collect(Collectors.toList());

        // ── KPIs ──────────────────────────────────────────────────────────
        long totalOrders = orders.size();

        BigDecimal totalRevenue = orders.stream()
                .filter(o -> o.getOrderStatus() != Order.OrderStatus.CANCELLED)
                .map(Order::getTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double avgOrderValue = totalOrders == 0 ? 0
                : totalRevenue.doubleValue() / totalOrders;

        long deliveredCount = orders.stream()
                .filter(o -> o.getOrderStatus() == Order.OrderStatus.DELIVERED).count();

        long cancelledCount = orders.stream()
                .filter(o -> o.getOrderStatus() == Order.OrderStatus.CANCELLED).count();

        // ── Revenue by day ────────────────────────────────────────────────
        Map<String, BigDecimal> revenueByDay = new LinkedHashMap<>();
        // Seed all days in range with 0
        LocalDate cursor = from;
        while (!cursor.isAfter(to)) {
            revenueByDay.put(cursor.toString(), BigDecimal.ZERO);
            cursor = cursor.plusDays(1);
        }
        orders.stream()
                .filter(o -> o.getOrderStatus() != Order.OrderStatus.CANCELLED && o.getTotal() != null)
                .forEach(o -> {
                    String day = o.getCreatedAt().toLocalDate().toString();
                    revenueByDay.merge(day, o.getTotal(), BigDecimal::add);
                });

        // Convert to list of {date, revenue}
        List<Map<String, Object>> dailyRevenue = revenueByDay.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("date", e.getKey());
                    m.put("revenue", e.getValue().doubleValue());
                    return m;
                })
                .collect(Collectors.toList());

        // ── Orders by status ──────────────────────────────────────────────
        Map<String, Long> byStatus = orders.stream()
                .collect(Collectors.groupingBy(
                        o -> o.getOrderStatus().name().toLowerCase(),
                        Collectors.counting()
                ));

        // ── Orders by payment provider ────────────────────────────────────
        Map<String, Long> byProvider = orders.stream()
                .filter(o -> o.getPaymentProvider() != null)
                .collect(Collectors.groupingBy(
                        o -> o.getPaymentProvider().name(),
                        Collectors.counting()
                ));

        // ── Orders by source (online vs in-store) ─────────────────────────
        Map<String, Long> bySource = orders.stream()
                .collect(Collectors.groupingBy(
                        o -> o.getOrderSource().name().toLowerCase().replace("_", "-"),
                        Collectors.counting()
                ));

        // ── Top customers by spend ────────────────────────────────────────
        Map<String, BigDecimal> spendByEmail = new HashMap<>();
        orders.stream()
                .filter(o -> o.getOrderStatus() != Order.OrderStatus.CANCELLED && o.getTotal() != null)
                .forEach(o -> spendByEmail.merge(o.getEmail(), o.getTotal(), BigDecimal::add));

        List<Map<String, Object>> topCustomers = spendByEmail.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(5)
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("email", e.getKey());
                    m.put("totalSpend", e.getValue().doubleValue());
                    // Count their orders
                    long cnt = orders.stream().filter(o -> o.getEmail().equals(e.getKey())).count();
                    m.put("orderCount", cnt);
                    return m;
                })
                .collect(Collectors.toList());

        // ── Compare with previous period ──────────────────────────────────
        long periodDays = ChronoUnit.DAYS.between(from, to) + 1;
        LocalDateTime prevStart = start.minusDays(periodDays);
        LocalDateTime prevEnd   = start;

        List<Order> prevOrders = orderRepository.findAll().stream()
                .filter(o -> !o.getCreatedAt().isBefore(prevStart) && o.getCreatedAt().isBefore(prevEnd))
                .collect(Collectors.toList());

        BigDecimal prevRevenue = prevOrders.stream()
                .filter(o -> o.getOrderStatus() != Order.OrderStatus.CANCELLED)
                .map(Order::getTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double revenueChange = prevRevenue.compareTo(BigDecimal.ZERO) == 0
                ? (totalRevenue.compareTo(BigDecimal.ZERO) > 0 ? 100.0 : 0.0)
                : ((totalRevenue.subtract(prevRevenue)).doubleValue() / prevRevenue.doubleValue()) * 100;

        double orderChange = prevOrders.isEmpty()
                ? (totalOrders > 0 ? 100.0 : 0.0)
                : ((double)(totalOrders - prevOrders.size()) / prevOrders.size()) * 100;

        // ── Total registered customers ─────────────────────────────────────
        long totalCustomers = userRepository.count();

        // ── Assemble response ─────────────────────────────────────────────
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("period",        Map.of("from", from.toString(), "to", to.toString()));
        resp.put("totalOrders",   totalOrders);
        resp.put("totalRevenue",  totalRevenue.doubleValue());
        resp.put("avgOrderValue", avgOrderValue);
        resp.put("deliveredCount", deliveredCount);
        resp.put("cancelledCount", cancelledCount);
        resp.put("totalCustomers", totalCustomers);
        resp.put("revenueChangePct", Math.round(revenueChange * 10.0) / 10.0);
        resp.put("orderChangePct",   Math.round(orderChange   * 10.0) / 10.0);
        resp.put("dailyRevenue",  dailyRevenue);
        resp.put("byStatus",      byStatus);
        resp.put("byProvider",    byProvider);
        resp.put("bySource",      bySource);
        resp.put("topCustomers",  topCustomers);

        return ResponseEntity.ok(resp);
    }
}
