package com.daena.backend.currency.repository;

import com.daena.backend.currency.model.ExchangeRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, UUID> {
    
    @Query("SELECT e FROM ExchangeRate e WHERE e.fromCurrency = :from AND e.toCurrency = :to " +
           "AND e.isActive = true ORDER BY e.rateDate DESC LIMIT 1")
    Optional<ExchangeRate> findLatestRate(@Param("from") String from, @Param("to") String to);
    
    @Query("SELECT e FROM ExchangeRate e WHERE e.fromCurrency = :from AND e.isActive = true " +
           "AND e.rateDate >= :since ORDER BY e.rateDate DESC")
    List<ExchangeRate> findRecentRatesFrom(@Param("from") String from, @Param("since") LocalDateTime since);
    
    @Query("SELECT e FROM ExchangeRate e WHERE e.fromCurrency = :from AND e.toCurrency = :to " +
           "AND e.rateDate >= :since AND e.isActive = true ORDER BY e.rateDate DESC")
    List<ExchangeRate> findRatesBetweenCurrencies(
        @Param("from") String from, 
        @Param("to") String to, 
        @Param("since") LocalDateTime since
    );
}
