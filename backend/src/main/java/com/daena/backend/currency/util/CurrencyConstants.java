package com.daena.backend.currency.util;

import java.util.Map;
import java.util.Set;

public class CurrencyConstants {
    
    public static final String BASE_CURRENCY = "NPR";
    
    // Stripe-supported currencies
    public static final Set<String> STRIPE_CURRENCY_WHITELIST = Set.of(
        "USD",  // US Dollar
        "EUR",  // Euro
        "GBP",  // British Pound
        "AUD",  // Australian Dollar
        "CAD",  // Canadian Dollar
        "SGD",  // Singapore Dollar
        "AED",  // UAE Dirham
        "CHF",  // Swiss Franc
        "JPY",  // Japanese Yen (zero-decimal)
        "HKD",  // Hong Kong Dollar
        "NZD",  // New Zealand Dollar
        "SEK",  // Swedish Krona
        "NOK",  // Norwegian Krone
        "DKK"   // Danish Krone
    );
    
    // Currencies that have no sub-units (no cents/paise)
    public static final Set<String> ZERO_DECIMAL_CURRENCIES = Set.of(
        "BIF", "CLP", "DJF", "GNF", "JPY", "KMF", "KRW", "MGA",
        "PYG", "RWF", "UGX", "VND", "VUV", "XAF", "XOF", "XPF"
    );
    
    // Currency symbols
    public static final Map<String, String> CURRENCY_SYMBOLS = Map.ofEntries(
        Map.entry("NPR", "Rs."),
        Map.entry("USD", "$"),
        Map.entry("EUR", "€"),
        Map.entry("GBP", "£"),
        Map.entry("INR", "₹"),
        Map.entry("AUD", "A$"),
        Map.entry("CAD", "C$"),
        Map.entry("JPY", "¥"),
        Map.entry("CNY", "¥"),
        Map.entry("SGD", "S$"),
        Map.entry("AED", "AED"),
        Map.entry("SAR", "SAR"),
        Map.entry("QAR", "QAR"),
        Map.entry("KWD", "KWD"),
        Map.entry("MYR", "RM"),
        Map.entry("THB", "฿"),
        Map.entry("KRW", "₩"),
        Map.entry("CHF", "CHF"),
        Map.entry("SEK", "kr"),
        Map.entry("NOK", "kr"),
        Map.entry("DKK", "kr"),
        Map.entry("NZD", "NZ$"),
        Map.entry("ZAR", "R"),
        Map.entry("BRL", "R$"),
        Map.entry("MXN", "MX$"),
        Map.entry("HKD", "HK$"),
        Map.entry("TWD", "NT$"),
        Map.entry("PKR", "₨"),
        Map.entry("BDT", "৳"),
        Map.entry("LKR", "Rs")
    );
    
    private CurrencyConstants() {
        // Utility class
    }
}
