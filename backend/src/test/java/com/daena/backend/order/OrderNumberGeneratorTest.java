package com.daena.backend.order;

import com.daena.backend.order.repository.OrderRepository;
import com.daena.backend.order.util.OrderNumberGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Year;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderNumberGenerator — Unit Tests")
class OrderNumberGeneratorTest {

    @Mock
    OrderRepository orderRepository;

    OrderNumberGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new OrderNumberGenerator();
        ReflectionTestUtils.setField(generator, "orderRepository", orderRepository);
        // Return empty list so counter initialises at 0
        when(orderRepository.findAll()).thenReturn(List.of());
    }

    @Test
    @DisplayName("Generated order number matches DH-YYYY-NNNN format")
    void generate_matchesExpectedFormat() {
        String number = generator.generate();
        assertThat(number).matches("DH-\\d{4}-\\d{4}");
    }

    @Test
    @DisplayName("Order number starts with DH- prefix")
    void generate_startsWithDH() {
        assertThat(generator.generate()).startsWith("DH-");
    }

    @Test
    @DisplayName("Order number contains the current year")
    void generate_containsCurrentYear() {
        String year = String.valueOf(Year.now().getValue());
        assertThat(generator.generate()).contains(year);
    }

    @Test
    @DisplayName("Consecutive calls produce unique order numbers")
    void generate_producesUniqueNumbers() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            seen.add(generator.generate());
        }
        assertThat(seen).hasSize(50);
    }

    @Test
    @DisplayName("Order number is never blank")
    void generate_neverBlank() {
        for (int i = 0; i < 10; i++) {
            assertThat(generator.generate()).isNotBlank();
        }
    }
}
