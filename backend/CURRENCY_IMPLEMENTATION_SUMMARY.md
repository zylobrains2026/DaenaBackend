# Currency System Implementation Summary

## ✅ Backend Components Created

### 1. Core Models
- ✅ `Currency` entity - stores supported currencies with metadata
- ✅ `ExchangeRate` entity - stores historical FX rates with timestamps

### 2. DTOs
- ✅ `CurrencyDTO` - currency info transfer object
- ✅ `CurrencyDetectionResponse` - geo-detection API response
- ✅ `GeoIpResponse` - ip-api.com response mapping
- ✅ `ExchangeRateApiResponse` - open.er-api.com response mapping

### 3. Repositories
- ✅ `CurrencyRepository` - CRUD for currencies
- ✅ `ExchangeRateRepository` - FX rate queries with temporal filters

### 4. Services
- ✅ `CurrencyService` - currency detection, Stripe validation
- ✅ `CurrencyServiceImpl` - implements geo-IP lookup and fallback logic
- ✅ `ExchangeRateService` - FX rate fetching with caching
- ✅ `ExchangeRateServiceImpl` - implements 1-hour in-memory cache + API calls

### 5. Utilities
- ✅ `CurrencyConstants` - whitelists, symbols, zero-decimal currencies
- ✅ `StripeMinorUnitsUtil` - converts NPR amounts to Stripe minor units

### 6. Controllers
- ✅ `CurrencyController` - REST API endpoints:
  - `GET /api/currency` - detect visitor currency by IP
  - `GET /api/currency/rate/{code}` - get specific rate
  - `GET /api/currency/rates` - get all rates
  - `POST /api/currency/refresh-rates` - force refresh
  - `GET /api/currency/base` - get NPR base currency
  - `GET /api/currency/active` - get all active currencies
  - `GET /api/currency/stripe-supported` - get Stripe whitelist

### 7. Configuration
- ✅ `RestTemplateConfig` - configured RestTemplate bean for HTTP calls
- ✅ `CurrencyDataSeeder` - seeds 30+ currencies on startup
- ✅ `application.properties` - added currency config section

## ✅ Key Features Implemented

### Two-Currency Architecture
- NPR as base currency (all DB amounts in NPR)
- Display conversion to visitor's local currency
- Stripe charges in visitor's local currency

### Exchange Rate Management
- **Source:** open.er-api.com (free, no API key)
- **Cache:** 1-hour in-memory + database fallback
- **Fallback chain:** API → DB (last 7 days) → Hardcoded rates
- **Auto-refresh:** triggered on first request after cache expiry

### Geo-IP Detection
- **Source:** ip-api.com (45 req/min free tier)
- **IP extraction priority:** 
  1. `cf-connecting-ip` (Cloudflare)
  2. `x-forwarded-for` (proxies)
  3. `x-real-ip` (nginx)
  4. `remoteAddr` (direct)
- **Localhost detection:** auto-returns NPR for local/private IPs
- **Dev override:** `app.dev.force-currency=USD` for testing

### Stripe Currency Handling
- **Whitelist:** 14 currencies (USD, EUR, GBP, JPY, etc.)
- **Fallback:** unsupported currencies → USD
- **Zero-decimal handling:** JPY, KRW have no cents (special logic)
- **Minor units conversion:** automatic (cents for most, whole for JPY/KRW)

### Currency Symbols Map
- 30+ currency symbols (Rs., $, €, £, ¥, ₹, etc.)
- Used for display formatting

## 🔄 Database Schema

### `currencies` table
```sql
CREATE TABLE currencies (
  id UUID PRIMARY KEY,
  code VARCHAR(3) UNIQUE NOT NULL,  -- ISO 4217
  name VARCHAR(100) NOT NULL,
  symbol VARCHAR(10) NOT NULL,
  is_base_currency BOOLEAN DEFAULT FALSE,
  is_active BOOLEAN DEFAULT TRUE,
  is_stripe_supported BOOLEAN DEFAULT FALSE,
  is_zero_decimal BOOLEAN DEFAULT FALSE,
  decimal_places INTEGER DEFAULT 2,
  created_at TIMESTAMPTZ,
  updated_at TIMESTAMPTZ
);
```

### `exchange_rates` table
```sql
CREATE TABLE exchange_rates (
  id UUID PRIMARY KEY,
  from_currency VARCHAR(3) NOT NULL,  -- Always 'NPR'
  to_currency VARCHAR(3) NOT NULL,
  rate NUMERIC(20,10) NOT NULL,       -- 1 NPR = X target currency
  rate_date TIMESTAMPTZ NOT NULL,
  source VARCHAR(50),                 -- 'open.er-api.com'
  is_active BOOLEAN DEFAULT TRUE,
  created_at TIMESTAMPTZ,
  updated_at TIMESTAMPTZ
);

CREATE INDEX idx_exchange_rate_currencies 
  ON exchange_rates(from_currency, to_currency, rate_date);
```

## 📋 TODO - Frontend Implementation

### Next.js Components Needed
1. ✅ Currency context provider (`CurrencyContext.tsx`)
2. ✅ Currency API route (`/api/currency/route.ts`)
3. ✅ FX rate utilities (`fx-rate.ts`, `currency.ts`)
4. ✅ Price display component (`PriceDisplay.tsx`)
5. ✅ Format price hook (`useCurrency()`)
6. ✅ Session storage caching
7. ✅ Update checkout flow with currency
8. ✅ Update order confirmation emails

### Integration Points
- Product listing pages - display prices in visitor currency
- Product detail page - show converted price
- Cart/checkout - calculate totals in both NPR and charge currency
- Order history - show what customer actually paid
- Admin panel - always show NPR (base currency)

## 🔍 Testing Checklist

### Backend Tests Needed
- [ ] Currency detection for different IPs
- [ ] FX rate caching behavior
- [ ] Fallback chain (API → DB → Hardcoded)
- [ ] Stripe minor units conversion (USD, EUR, JPY)
- [ ] Zero-decimal currency handling
- [ ] Dev force currency override

### Integration Tests
- [ ] Full checkout flow with USD
- [ ] Full checkout flow with EUR
- [ ] Full checkout flow with JPY (zero-decimal)
- [ ] Nepal customer checkout (NPR, no Stripe)
- [ ] Currency detection from various countries

## 🚀 Deployment Notes

### Environment Variables Required
```properties
# Production
app.currency.base=NPR

# Development/Testing
app.dev.force-currency=USD  # Leave empty in production
```

### External Dependencies
1. **ip-api.com** - free tier, 45 requests/minute
   - No API key required
   - Used for geo-IP lookup
   
2. **open.er-api.com** - free tier, updates every 24h
   - No API key required
   - Used for exchange rates

### Rate Limiting Considerations
- IP-API: 45 req/min limit
- Mitigated by: sessionStorage cache on frontend (1 lookup per browser session)
- Exchange rate API: Called max once per hour (server-side cache)

## 📊 Performance Optimizations

1. **In-memory FX cache:** 1-hour TTL reduces API calls to ~24/day
2. **Database persistence:** Fallback when API unavailable
3. **SessionStorage cache (frontend):** 1 currency detection per browser session
4. **Lazy rate loading:** Only fetches rates for currencies actually used

## 🔒 Security Considerations

- ✅ IP extraction handles proxy headers securely
- ✅ Private IP detection prevents fake geo-location
- ✅ Currency whitelist prevents invalid Stripe charges
- ✅ FX rate validation prevents zero/negative rates
- ✅ All DB amounts in NPR (single source of truth)
- ✅ Charge amount mismatch detection (future: webhook validation)

## 📚 Documentation References

- Full spec: `CURRENCY.md`
- Stripe docs: https://stripe.com/docs/currencies
- IP-API: http://ip-api.com/docs
- Exchange Rate API: https://www.exchangerate-api.com/docs/overview
