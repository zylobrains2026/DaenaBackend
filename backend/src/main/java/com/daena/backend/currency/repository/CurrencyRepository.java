package com.daena.backend.currency.repository;

import com.daena.backend.currency.model.Currency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CurrencyRepository extends JpaRepository<Currency, UUID> {
    
    Optional<Currency> findByCode(String code);
    
    Optional<Currency> findByCodeAndIsActiveTrue(String code);
    
    Optional<Currency> findByIsBaseCurrencyTrue();
    
    List<Currency> findByIsActiveTrue();
    
    List<Currency> findByIsStripeSupportedTrue();
    
    boolean existsByCode(String code);
}
