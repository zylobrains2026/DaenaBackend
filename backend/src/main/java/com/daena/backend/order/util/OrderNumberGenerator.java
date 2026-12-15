package com.daena.backend.order.util;

import com.daena.backend.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Year;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class OrderNumberGenerator {

    private static final Logger log = LoggerFactory.getLogger(OrderNumberGenerator.class);
    private static final String PREFIX = "DH";
    private final AtomicInteger counter = new AtomicInteger(0);
    private int lastInitializedYear = 0;

    @Autowired
    private OrderRepository orderRepository;

    /**
     * Generate unique order number in format: DH-YYYY-NNNN
     * Example: DH-2026-0042
     *
     * The atomic counter guarantees uniqueness within a single JVM session.
     * The UNIQUE constraint on orders.order_number is the final safety net.
     * We deliberately avoid a DB round-trip here because this runs inside
     * the createOrder @Transactional method — a failed DB call in a sibling
     * query would poison the outer transaction.
     */
    public synchronized String generate() {
        int currentYear = Year.now().getValue();

        if (lastInitializedYear != currentYear) {
            initializeCounterForYear(currentYear);
        }

        int sequence = counter.incrementAndGet();
        String orderNumber = String.format("%s-%d-%04d", PREFIX, currentYear, sequence);
        log.debug("Generated order number: {}", orderNumber);
        return orderNumber;
    }

    /**
     * Seed counter from the highest existing order number for this year,
     * so we never start from 0 and collide with existing orders.
     */
    private void initializeCounterForYear(int year) {
        try {
            String yearPrefix = String.format("%s-%d-", PREFIX, year);
            // Find all orders for this year and extract the highest sequence number
            int maxSeq = orderRepository.findAll().stream()
                .map(o -> o.getOrderNumber())
                .filter(n -> n != null && n.startsWith(yearPrefix))
                .mapToInt(n -> {
                    try {
                        return Integer.parseInt(n.substring(yearPrefix.length()));
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);

            counter.set(maxSeq);
            lastInitializedYear = year;
            log.info("Order number counter initialised for {} at sequence {}", year, maxSeq);
        } catch (Exception e) {
            log.warn("Could not initialise counter from DB, starting at 0: {}", e.getMessage());
            counter.set(0);
            lastInitializedYear = year;
        }
    }
}
