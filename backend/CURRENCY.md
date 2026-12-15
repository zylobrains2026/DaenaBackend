# Currency System — Complete Documentation

How currency detection, conversion, display, payment, FX rate freezing, and Stripe minor-unit handling all work across the entire stack.

---

## Table of Contents

1. [System Overview](#1-system-overview)
2. [Base Currency — NPR](#2-base-currency--npr)
3. [Currency Detection Flow](#3-currency-detection-flow)
4. [Exchange Rate Fetching & Caching](#4-exchange-rate-fetching--caching)
5. [CurrencyContext — Frontend State](#5-currencycontext--frontend-state)
6. [formatPrice — The Display Function](#6-formatprice--the-display-function)
7. [Stripe Currency Handling](#7-stripe-currency-handling)
8. [FX Rate Freezing at Checkout](#8-fx-rate-freezing-at-checkout)
9. [Stripe Minor Units Conversion](#9-stripe-minor-units-conversion)
10. [Currency Whitelist](#10-currency-whitelist)
11. [Amount/Currency Mismatch Guard](#11-amountcurrency-mismatch-guard)
12. [Currency in Emails](#12-currency-in-emails)
13. [Admin Panel Currency Display](#13-admin-panel-currency-display)
14. [Database Currency Fields](#14-database-currency-fields)
15. [Dev/Test Override](#15-devtest-override)
16. [All Currency Files Reference](#16-all-currency-files-reference)
17. [Full Flow Diagram](#17-full-flow-diagram)

---

## 1. System Overview

```
Two-currency architecture:

  NPR (Nepalese Rupee)
  ├── All prices stored in DB in NPR
  ├── All server-side calculations in NPR
  ├── Nepal customers pay in NPR (QR/manual)
  └── Shipping costs always in NPR

  Local Currency (visitor's detected currency)
  ├── Display only — prices shown in visitor's currency
  ├── International customers pay via Stripe in their local currency
  ├── FX rate frozen at order creation time
  └── charge_amount stored in Stripe minor units
```

**Key rule:** NPR is the **single source of truth** for all order financials. Local currencies are display conversions only — except for Stripe payments, where the actual charge currency differs from NPR.

---

## 2. Base Currency — NPR

All monetary values in the database are stored in **NPR (Nepalese Rupee)**.

```
SHIPPING_CONSTANTS.CURRENCY = 'NPR'
BASE_CURRENCY = 'NPR'
```

This applies to:
- `products.base_price` — in NPR
- `orders.subtotal` — in NPR
- `orders.shipping_cost` — in NPR
- `orders.total` — in NPR
- `orders.applied_tier_discount` — in NPR
- All shipping rate tables — in NPR per kg

**NPR display format:**
```
Rs. 12,000
```

---

## 3. Currency Detection Flow

**Endpoint:** `GET /api/currency`

When a visitor first loads the site, the frontend fetches their local currency. The server:

```
1. Extract real IP from request headers
   Priority: cf-connecting-ip → x-forwarded-for → x-real-ip

2. If localhost / private IP (127.0.0.1, 192.168.*, 10.*)
   → Return NPR fallback immediately

3. Geo lookup via ip-api.com (free, no key, 45 req/min):
   GET http://ip-api.com/json/{ip}?fields=status,countryCode,currency

4. If geo fails or returns no currency → Return NPR fallback

5. If visitor is from Nepal (currency = 'NPR') → Return NPR

6. resolveChargeCurrency(detected_currency)
   → If in Stripe whitelist: use that currency
   → Otherwise: fall back to USD

7. getLiveRates() → fetch NPR → {currency} rate
   (from open.er-api.com, cached 1 hour in memory)

8. Return { currency, rate, symbol, country, updatedAt }
```

### Response Format

```json
{
  "currency": "USD",
  "rate": 0.00752,
  "symbol": "$",
  "country": "US",
  "updatedAt": "2026-11-27T08:30:00.000Z"
}
```

### Fallback (NPR) Response

```json
{
  "currency": "NPR",
  "rate": 1,
  "symbol": "Rs.",
  "country": "NP",
  "updatedAt": "2026-11-27T08:30:00.000Z"
}
```

### Currency Symbol Map

```ts
NPR → 'Rs.'    USD → '$'     EUR → '€'     GBP → '£'
INR → '₹'     AUD → 'A$'    CAD → 'C$'    JPY → '¥'
CNY → '¥'     SGD → 'S$'    AED → 'AED'   SAR → 'SAR'
QAR → 'QAR'   KWD → 'KWD'   MYR → 'RM'    THB → '฿'
KRW → '₩'     CHF → 'CHF'   SEK → 'kr'    NOK → 'kr'
DKK → 'kr'    NZD → 'NZ$'   ZAR → 'R'     BRL → 'R$'
MXN → 'MX$'   HKD → 'HK$'   TWD → 'NT$'   PKR → '₨'
BDT → '৳'     LKR → 'Rs'
```

---

## 4. Exchange Rate Fetching & Caching

**File:** `src/lib/stripe/fx-rate.ts`

### Rate Source

**API:** `https://open.er-api.com/v6/latest/NPR`
- Free tier, no API key required
- Updates every ~24 hours
- Returns rates relative to NPR (1 NPR = X of target currency)

### Two-Layer Cache

**Layer 1: In-memory module-level cache**
```ts
let ratesCache: { data: Record<string, number>; fetchedAt: number } | null = null;
const CACHE_TTL_MS = 60 * 60 * 1000; // 1 hour
```

**Layer 2: Next.js fetch cache**
```ts
fetch('https://open.er-api.com/...', { next: { revalidate: 3600 } })
```

The in-memory cache is shared between:
- `/api/currency` (geo detection)
- `/api/checkout/create-order` (Stripe session creation)

This means if a user loads the site (populating the cache via `/api/currency`) and then checks out within the hour, the checkout route uses the **same cached rates** — no extra network request.

### Functions

```ts
// Returns full rate map { USD: 0.00752, EUR: 0.00691, ... }
getLiveRates(): Promise<Record<string, number>>

// Returns NPR → targetCurrency rate, or null if unavailable
getRate(targetCurrency: string): Promise<number | null>
```

---

## 5. CurrencyContext — Frontend State

**File:** `src/context/CurrencyContext.tsx`

### What It Does

1. Fetches `/api/currency` once per browser session
2. Caches result in `sessionStorage` (key: `dh_currency_info`)
3. Provides `formatPrice(nprAmount)` to all client components
4. Falls back to NPR if the API call fails or times out (5 second timeout)

### Session Caching

```ts
const SESSION_KEY = 'dh_currency_info';

// On load: check sessionStorage first
const cached = sessionStorage.getItem(SESSION_KEY);
if (cached) {
  setCurrencyInfo(JSON.parse(cached));
  return; // skip API call
}

// After fetch: save to sessionStorage
sessionStorage.setItem(SESSION_KEY, JSON.stringify(data));
```

The cache is per browser tab session. Refreshing the page reuses the cached rate. Opening a new tab fetches fresh.

### Context Shape

```ts
interface CurrencyContextValue {
  currencyInfo: {
    currency: string;   // "USD"
    rate: number;       // 0.00752 (1 NPR = 0.00752 USD)
    symbol: string;     // "$"
    country: string;    // "US"
    updatedAt: string;  // ISO timestamp
  };
  loading: boolean;
  formatPrice: (nprAmount: number) => string;
}
```

### Default State

While loading (or on error), the context defaults to NPR:
```ts
const NPR_DEFAULT = { currency: 'NPR', rate: 1, symbol: 'Rs.', country: 'NP' };
```

### Wrapping the App

Defined in `src/app/layout.tsx` — wraps the entire app:
```tsx
<CurrencyProvider>
  {children}
</CurrencyProvider>
```

---

## 6. `formatPrice` — The Display Function

The main function used in every price-displaying component.

```ts
formatPrice(nprAmount: number): string
```

### Logic

```ts
const converted = nprAmount * currencyInfo.rate;

if (currencyInfo.currency === 'NPR') {
  return `Rs. ${Math.round(converted).toLocaleString()}`;
  // e.g. "Rs. 12,000"
}

return new Intl.NumberFormat('en-US', {
  style: 'currency',
  currency: currencyInfo.currency,
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
}).format(converted);
// e.g. "$90.24" for USD
// e.g. "€83.12" for EUR
```

### Examples

```
NPR amount: 12,000

Visitor from Nepal:   "Rs. 12,000"
Visitor from USA:     "$90.24"   (rate: 0.00752)
Visitor from EU:      "€83.12"   (rate: 0.006926)
Visitor from UK:      "£71.52"   (rate: 0.00596)
Visitor from India:   "₹1,002.00" (rate: 0.0835)
Visitor from Japan:   "¥1,420"    (rate: 0.1183)
```

### Where `formatPrice` Is Used

| Component | Context |
|---|---|
| `PriceDisplay` | Product prices on PDP |
| `CategoryPageClient` | Product card prices on listing pages |
| `WishlistItem` | Wishlist drawer item price |
| `WishlistPageItem` | Wishlist page item price |
| `WishlistPageContent` | Wishlist subtotal |
| `CheckoutForm` | Shipping speed options (economy/express) |
| `OrderSummary` | Checkout order summary sidebar |
| `ProfileOrders` | Past order totals |
| `TailoringDrawer` | Product price in tailoring flow |

### `PriceDisplay` Component

**File:** `src/components/products/PriceDisplay.tsx`

```tsx
export function PriceDisplay({ amount, className = "" }: PriceDisplayProps) {
  const { formatPrice } = useCurrency();
  return <span className={className}>{formatPrice(amount)}</span>;
}
```

Usage:
```tsx
<PriceDisplay amount={product.base_price} className="text-sm font-light" />
```

---

## 7. Stripe Currency Handling

### Which Customers Use Stripe

Stripe is used **only for international customers** (non-Nepal). The payment provider is selected automatically:

```ts
const isStripe = currency !== 'NPR';
const paymentProvider = isStripe ? 'stripe' : 'manual_qr';
```

### Currency Sent to Checkout

The `currency` field in the checkout request is populated from `CurrencyContext`:

```
Nepal visitor    → currency = 'NPR' → QR payment flow
Intl visitor     → currency = 'USD' (or EUR, GBP, etc.) → Stripe
```

### `resolveChargeCurrency`

**File:** `src/lib/stripe/currency.ts`

If the visitor's detected currency is not in the Stripe whitelist, it falls back to USD:

```ts
export function resolveChargeCurrency(visitorCurrency: string): string {
  const upper = visitorCurrency.toUpperCase();
  return STRIPE_CURRENCY_WHITELIST.has(upper) ? upper : 'USD';
}
```

**Examples:**
```
USD → USD   EUR → EUR   GBP → GBP
AED → AED   INR → USD (not in whitelist, fallback)
PKR → USD (not in whitelist, fallback)
```

---

## 8. FX Rate Freezing at Checkout

When a Stripe checkout session is created, the FX rate is **frozen at that moment** and stored on the order. This prevents the customer from paying a different amount if rates move between browsing and checkout.

### Why Freeze?

If the NPR total is `12,000` and the USD rate is `0.00752`:
```
charge_amount = 12000 × 0.00752 × 100 = 90.24 USD → 9024 cents
```

If the rate changes to `0.00760` by the time Stripe fires the webhook:
- Customer still owes `9024 cents` (what Stripe charged)
- We store `9024` as `charge_amount` and `0.00752` as `fx_rate`
- Webhook verifies: `session.amount_total === order.charge_amount`

### Fields Stored

| Field | Type | Example | Description |
|---|---|---|---|
| `charge_amount` | `INTEGER` | `9024` | Stripe minor units (cents for USD) |
| `charge_currency` | `TEXT` | `'USD'` | ISO 4217 charge currency |
| `fx_rate` | `NUMERIC` | `0.00752` | Rate at order creation (1 NPR = X currency) |
| `fx_rate_at` | `TIMESTAMPTZ` | `2026-11-27T08:30:00Z` | When rate was fetched |
| `payment_expires_at` | `TIMESTAMPTZ` | `2026-11-27T09:01:00Z` | Stripe session expiry (+31 min) |

### Code

```ts
// In POST /api/checkout/create-order
const rate = await getRate(chargeCurrency);
fxRate = rate;
fxRateAt = new Date().toISOString();
chargeAmount = toMinorUnits(total, rate, chargeCurrency);
expiresAtUnix = Math.floor(Date.now() / 1000) + (31 * 60);
paymentExpiresAt = new Date(expiresAtUnix * 1000).toISOString();
```

---

## 9. Stripe Minor Units Conversion

**File:** `src/lib/stripe/currency.ts` → `toMinorUnits()`

Stripe requires amounts in the **smallest currency unit**:
- USD/EUR/GBP → cents (1 USD = 100 cents)
- JPY/KRW → whole units (JPY has no sub-unit)

### `toMinorUnits()`

```ts
toMinorUnits(nprTotal: number, rate: number, currency: string): number

// Most currencies (USD, EUR, GBP, AUD, etc.)
converted = nprTotal × rate        // e.g. 12000 × 0.00752 = 90.24
minorUnits = Math.round(90.24 × 100) = 9024  cents

// Zero-decimal currencies (JPY, KRW, etc.)
converted = nprTotal × rate        // e.g. 12000 × 0.1183 = 1419.6
minorUnits = Math.round(1419.6) = 1420  yen
```

### Zero-Decimal Currencies

```ts
export const ZERO_DECIMAL_CURRENCIES = new Set([
  'BIF', 'CLP', 'DJF', 'GNF', 'JPY', 'KMF', 'KRW', 'MGA',
  'PYG', 'RWF', 'UGX', 'UZS', 'VND', 'XAF', 'XOF', 'XPF',
]);
```

### `formatChargeAmount()` — Display Minor Units

Reverses the conversion for display in UI and emails:

```ts
formatChargeAmount(minorUnits: number, currency: string): string

formatChargeAmount(9024, 'USD')  → "$90.24"
formatChargeAmount(1420, 'JPY')  → "¥1,420"
formatChargeAmount(8375, 'EUR')  → "€83.75"
```

**Used in:**
- Admin order detail view — "Charged: $90.24"
- Order confirmation email — Stripe payment line
- Admin order notification email

---

## 10. Currency Whitelist

**File:** `src/lib/stripe/currency.ts` → `STRIPE_CURRENCY_WHITELIST`

Only these currencies can be charged via Stripe Checkout. Any other detected currency falls back to USD.

```ts
export const STRIPE_CURRENCY_WHITELIST = new Set([
  'USD',  // US Dollar
  'EUR',  // Euro
  'GBP',  // British Pound
  'AUD',  // Australian Dollar
  'CAD',  // Canadian Dollar
  'SGD',  // Singapore Dollar
  'AED',  // UAE Dirham
  'CHF',  // Swiss Franc
  'JPY',  // Japanese Yen (zero-decimal)
  'HKD',  // Hong Kong Dollar
  'NZD',  // New Zealand Dollar
  'SEK',  // Swedish Krona
  'NOK',  // Norwegian Krone
  'DKK',  // Danish Krone
]);
```

**NPR is excluded** — Nepal customers always use the QR/manual flow.

---

## 11. Amount/Currency Mismatch Guard

The Stripe webhook verifies that the amount Stripe actually charged matches what the order was created with.

```ts
// In checkout.session.completed handler
const expectedAmount = order.charge_amount;      // e.g. 9024
const expectedCurrency = order.charge_currency;  // e.g. 'usd'
const actualAmount = session.amount_total;        // from Stripe
const actualCurrency = session.currency;          // from Stripe

if (actualAmount !== expectedAmount || actualCurrency !== expectedCurrency) {
  // 1. Append MISMATCH note to admin_notes
  // 2. Alert admin via email
  // 3. Do NOT confirm the order
  // 4. Return 200 (do not cause Stripe to retry)
}
```

**What happens after mismatch:**
- Order stays in `payment_status: 'pending'`
- Admin manually refunds via Stripe dashboard
- When `charge.refunded` fires → order cancelled + stock released

This prevents confirming an order if the exchange rate drifted between order creation and payment completion.

---

## 12. Currency in Emails

**File:** `src/lib/email/templates/order-confirmation.ts`

Order confirmation emails show prices in **the currency the customer was actually charged** — not NPR for Stripe orders.

### Two Rendering Modes

```ts
const isStripe = order.payment_provider === 'stripe'
  && Boolean(order.charge_currency)
  && typeof order.fx_rate === 'number'
  && order.fx_rate > 0;
```

| Field | NPR (QR) orders | Stripe orders |
|---|---|---|
| Line items | `formatPrice(subtotal, 'NPR')` → "Rs. 8,000" | `formatChargeAmount(lineMinor, chargeCurrency)` → "$60.16" |
| Discount | `formatPrice(discount, 'NPR')` | `formatChargeAmount(discountMinor, currency)` |
| Shipping | `"NPR 0"` / `"NPR 200"` | `formatChargeAmount(shippingMinor, currency)` |
| Total | `formatPrice(total, 'NPR')` → "Rs. 12,000" | `formatChargeAmount(charge_amount, currency)` → "$90.24" |

### Minor Unit Calculation in Emails

For Stripe orders, each line item is independently converted:

```ts
lineItemMinors = items.map(item =>
  toMinorUnits(item.subtotal, fx_rate, charge_currency)
);
subtotalMinor = lineItemMinors.reduce((a, b) => a + b, 0);
discountMinor = toMinorUnits(tier_discount, fx_rate, currency);

// Shipping is balancing figure:
// shippingMinor = charge_amount - (subtotalMinor - discountMinor)
// This ensures subtotal - discount + shipping === charge_amount exactly
```

### Admin Order Notification Email

Shows both NPR total and charge amount:
```
Total: Rs. 12,000
Charged: $90.24 (via Stripe)
```

---

## 13. Admin Panel Currency Display

The admin panel uses a separate `formatCurrency` function from `src/lib/utils/currency.ts` which always shows **NPR** (the base currency).

```ts
// Admin always sees NPR — the actual financial values
formatCurrency(Number(order.total))
// → "NPR 12,000.00"
```

Additionally, the admin order detail view shows the **Stripe charge amount** separately:

```tsx
// In OrderDetailView.tsx
{isStripe && order.charge_amount && order.charge_currency && (
  <span>Charged: {formatChargeAmount(order.charge_amount, order.charge_currency)}</span>
  // → "Charged: $90.24"
)}
```

### Financial Breakdown in Admin

```
Subtotal (NPR):         Rs. 12,000  ← base currency
Tier Discount (NPR):   -Rs. 1,200  ← 10% if Premium/VIP
Shipping (NPR):         Rs. 100
Total (NPR):            Rs. 10,900

[Stripe section]
Charged:               $81.97 USD  ← frozen at order creation
FX Rate:               1 NPR = 0.00752 USD
FX Rate At:            2026-11-27 08:30 UTC
```

---

## 14. Database Currency Fields

### On `orders` table

| Column | Type | Description |
|---|---|---|
| `currency` | `TEXT` | Always `'NPR'` — base currency |
| `subtotal` | `DECIMAL(10,2)` | In NPR |
| `shipping_cost` | `DECIMAL(10,2)` | In NPR |
| `total` | `DECIMAL(10,2)` | In NPR |
| `applied_tier_discount` | `DECIMAL(10,2)` | In NPR |
| `charge_amount` | `INTEGER` | Stripe minor units (null for QR orders) |
| `charge_currency` | `TEXT` | ISO 4217, e.g. `'USD'` (null for QR orders) |
| `fx_rate` | `NUMERIC` | 1 NPR = X charge_currency (null for QR) |
| `fx_rate_at` | `TIMESTAMPTZ` | When rate was fetched (null for QR) |

### On `products` table

| Column | Type | Description |
|---|---|---|
| `base_price` | `DECIMAL(10,2)` | In NPR |

### No Currency Stored on Products

Prices are stored only in NPR. All other currencies are computed on-the-fly at display time using the live FX rate from `CurrencyContext`.

---

## 15. Dev/Test Override

For local development, you can force a specific currency without needing a real IP from another country.

### Environment Variable

```bash
# .env.development.local
DEV_FORCE_CURRENCY=USD
```

### How It Works

```ts
// In /api/currency route
if (process.env.NODE_ENV !== 'production' && process.env.DEV_FORCE_CURRENCY) {
  const forced = process.env.DEV_FORCE_CURRENCY.trim().toUpperCase();

  if (forced === 'NPR') {
    return NextResponse.json(FALLBACK); // Returns NPR default
  }

  const effectiveCurrency = resolveChargeCurrency(forced);
  const rates = await getLiveRates();
  const rate = rates[effectiveCurrency];

  return NextResponse.json({
    currency: effectiveCurrency,
    rate,
    symbol: CURRENCY_SYMBOLS[effectiveCurrency],
    country: 'US',
    updatedAt: new Date().toISOString(),
  });
}
```

**This override is completely inert in production** — it only runs when `NODE_ENV !== 'production'`.

**Example values:**
```
DEV_FORCE_CURRENCY=USD   → Simulate US visitor (Stripe checkout)
DEV_FORCE_CURRENCY=EUR   → Simulate EU visitor
DEV_FORCE_CURRENCY=GBP   → Simulate UK visitor
DEV_FORCE_CURRENCY=NPR   → Force Nepal/NPR (default behavior)
```

---

## 16. All Currency Files Reference

| File | Purpose |
|---|---|
| `src/context/CurrencyContext.tsx` | Global frontend state, `formatPrice()`, sessionStorage cache |
| `src/app/api/currency/route.ts` | IP geo detection, rate lookup, response |
| `src/lib/stripe/fx-rate.ts` | Exchange rate fetch + 1-hour in-memory cache |
| `src/lib/stripe/currency.ts` | Whitelist, `resolveChargeCurrency()`, `toMinorUnits()`, `formatChargeAmount()` |
| `src/lib/utils/currency.ts` | Admin-side `formatCurrency()` (always NPR), legacy utilities |
| `src/components/products/PriceDisplay.tsx` | Thin wrapper around `formatPrice()` |
| `src/lib/email/templates/order-confirmation.ts` | Dual-mode email (NPR vs Stripe charge currency) |
| `src/lib/constants/shipping.ts` | `SHIPPING_CONSTANTS.CURRENCY = 'NPR'` |

---

## 17. Full Flow Diagram

```
VISITOR LOADS PAGE
      │
      ▼
CurrencyContext.tsx (client)
  Check sessionStorage['dh_currency_info']
  ├── Cache hit → use cached { currency, rate, symbol }
  └── Cache miss → GET /api/currency

      │
      ▼
/api/currency (server)
  1. Extract real IP (Cloudflare → x-forwarded-for → x-real-ip)
  2. Localhost/private IP → return NPR default
  3. ip-api.com geo lookup → { countryCode, currency }
  4. If NPR → return NPR default
  5. resolveChargeCurrency(detected) → whitelisted currency or USD
  6. getLiveRates() → open.er-api.com (1h cache)
  7. Return { currency: 'USD', rate: 0.00752, symbol: '$', ... }

      │
      ▼
CurrencyContext stores { currency: 'USD', rate: 0.00752 }
sessionStorage.setItem('dh_currency_info', ...)

      │
      ▼
PRODUCTS DISPLAYED
  formatPrice(12000)
  → 12000 × 0.00752 = 90.24
  → Intl.NumberFormat → "$90.24"

      │
      ▼
CUSTOMER PROCEEDS TO CHECKOUT
  CheckoutForm: country = "United States"
  Shipping options displayed in formatPrice() (USD)

      │
      ▼
POST /api/checkout/create-order
  currency = 'USD' (from request, set by CurrencyContext)
  isStripe = true (USD ≠ NPR)

  1. Calculate NPR totals (subtotal, shipping, total)
  2. getRate('USD') → 0.00752
  3. chargeAmount = toMinorUnits(10900, 0.00752, 'USD')
     = Math.round(10900 × 0.00752 × 100)
     = 8198 cents
  4. Freeze: fx_rate=0.00752, fx_rate_at=NOW(), payment_expires_at=NOW()+31min

  Order created:
    total: 10900 (NPR)
    charge_amount: 8198 (USD cents)
    charge_currency: 'USD'
    fx_rate: 0.00752

      │
      ▼
STRIPE CHECKOUT SESSION
  amount: 8198
  currency: 'usd'
  Customer sees: $81.98

      │
      ▼
STRIPE WEBHOOK: checkout.session.completed
  session.amount_total = 8198
  session.currency = 'usd'

  Verify: 8198 === order.charge_amount ✅
           'usd' === order.charge_currency ✅

  Order confirmed: payment_status = 'succeeded'

      │
      ▼
ORDER CONFIRMATION EMAIL
  isStripe = true
  → Show all amounts in USD using formatChargeAmount()
  → "Total: $81.98"
  → "Charged to your card: $81.98 USD"

      │
      ▼
ADMIN PANEL
  Always shows NPR (base currency)
  → "Total: Rs. 10,900"
  → "Charged: $81.98 USD" (secondary display)
```

---

## Quick Reference

### Key Rules

1. **All DB amounts are in NPR** — no exceptions
2. **Display conversion is client-side only** — `formatPrice()` multiplies NPR × rate
3. **FX rate is frozen at order creation** — prevents drift during Stripe checkout (31-min window)
4. **Stripe charge = minor units** — cents for USD, whole units for JPY
5. **Webhook verifies amount + currency** — mismatch → admin alert, no confirmation
6. **NPR customers never touch Stripe** — QR flow only

### Currency Detection Priority

```
1. DEV_FORCE_CURRENCY env var (dev only)
2. ip-api.com geo lookup by real IP
3. Fallback: NPR
```

### Stripe Whitelist (14 currencies)

```
USD  EUR  GBP  AUD  CAD  SGD  AED  CHF
JPY  HKD  NZD  SEK  NOK  DKK
```

Any other currency detected → falls back to USD for Stripe.

### FX Rate Cache

```
Source:   open.er-api.com/v6/latest/NPR
TTL:      1 hour (in-memory) + Next.js fetch cache (3600s)
Shared:   /api/currency AND /api/checkout/create-order
```

---

**End of Document**
