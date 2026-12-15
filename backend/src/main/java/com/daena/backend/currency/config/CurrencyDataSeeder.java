package com.daena.backend.currency.config;

import com.daena.backend.currency.model.Currency;
import com.daena.backend.currency.repository.CurrencyRepository;
import com.daena.backend.currency.util.CurrencyConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@Order(1) // Run before other seeders
public class CurrencyDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CurrencyDataSeeder.class);

    @Autowired
    private CurrencyRepository currencyRepository;

    @Override
    public void run(String... args) {
        if (currencyRepository.count() > 0) {
            log.info("Currencies already seeded. Skipping currency seeding.");
            return;
        }

        log.info("Seeding currencies...");
        
        List<Currency> currencies = new ArrayList<>();
        
        // NPR - Base currency
        currencies.add(createCurrency("NPR", "Nepalese Rupee", "Rs.", true, true, false, false, 2));
        
        // Stripe-supported currencies
        currencies.add(createCurrency("USD", "US Dollar", "$", false, true, true, false, 2));
        currencies.add(createCurrency("EUR", "Euro", "€", false, true, true, false, 2));
        currencies.add(createCurrency("GBP", "British Pound", "£", false, true, true, false, 2));
        currencies.add(createCurrency("AUD", "Australian Dollar", "A$", false, true, true, false, 2));
        currencies.add(createCurrency("CAD", "Canadian Dollar", "C$", false, true, true, false, 2));
        currencies.add(createCurrency("SGD", "Singapore Dollar", "S$", false, true, true, false, 2));
        currencies.add(createCurrency("AED", "UAE Dirham", "AED", false, true, true, false, 2));
        currencies.add(createCurrency("CHF", "Swiss Franc", "CHF", false, true, true, false, 2));
        currencies.add(createCurrency("JPY", "Japanese Yen", "¥", false, true, true, true, 0));
        currencies.add(createCurrency("HKD", "Hong Kong Dollar", "HK$", false, true, true, false, 2));
        currencies.add(createCurrency("NZD", "New Zealand Dollar", "NZ$", false, true, true, false, 2));
        currencies.add(createCurrency("SEK", "Swedish Krona", "kr", false, true, true, false, 2));
        currencies.add(createCurrency("NOK", "Norwegian Krone", "kr", false, true, true, false, 2));
        currencies.add(createCurrency("DKK", "Danish Krone", "kr", false, true, true, false, 2));
        
        // Other major currencies (not Stripe-supported, display only)
        currencies.add(createCurrency("INR", "Indian Rupee", "₹", false, true, false, false, 2));
        currencies.add(createCurrency("CNY", "Chinese Yuan", "¥", false, true, false, false, 2));
        currencies.add(createCurrency("KRW", "South Korean Won", "₩", false, true, false, true, 0));
        currencies.add(createCurrency("MYR", "Malaysian Ringgit", "RM", false, true, false, false, 2));
        currencies.add(createCurrency("THB", "Thai Baht", "฿", false, true, false, false, 2));
        currencies.add(createCurrency("PKR", "Pakistani Rupee", "₨", false, true, false, false, 2));
        currencies.add(createCurrency("BDT", "Bangladeshi Taka", "৳", false, true, false, false, 2));
        currencies.add(createCurrency("LKR", "Sri Lankan Rupee", "Rs", false, true, false, false, 2));
        currencies.add(createCurrency("SAR", "Saudi Riyal", "SAR", false, true, false, false, 2));
        currencies.add(createCurrency("QAR", "Qatari Riyal", "QAR", false, true, false, false, 2));
        currencies.add(createCurrency("KWD", "Kuwaiti Dinar", "KWD", false, true, false, false, 3));
        currencies.add(createCurrency("ZAR", "South African Rand", "R", false, true, false, false, 2));
        currencies.add(createCurrency("BRL", "Brazilian Real", "R$", false, true, false, false, 2));
        currencies.add(createCurrency("MXN", "Mexican Peso", "MX$", false, true, false, false, 2));
        currencies.add(createCurrency("TWD", "New Taiwan Dollar", "NT$", false, true, false, false, 2));
        
        currencyRepository.saveAll(currencies);
        
        log.info("Seeded {} currencies", currencies.size());
    }

    private Currency createCurrency(String code, String name, String symbol, 
                                   boolean isBase, boolean isActive, 
                                   boolean isStripeSupported, boolean isZeroDecimal, 
                                   int decimalPlaces) {
        Currency currency = new Currency();
        currency.setCode(code);
        currency.setName(name);
        currency.setSymbol(symbol);
        currency.setIsBaseCurrency(isBase);
        currency.setIsActive(isActive);
        currency.setIsStripeSupported(isStripeSupported);
        currency.setIsZeroDecimal(isZeroDecimal);
        currency.setDecimalPlaces(decimalPlaces);
        return currency;
    }
}
