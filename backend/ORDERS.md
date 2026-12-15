# Orders — Complete Documentation

Full reference for the order system: database schema, lifecycle, checkout flow, payment providers, Stripe webhooks, admin management, and API endpoints.

---

## Table of Contents

1. [System Overview](#1-system-overview)
2. [Database Schema](#2-database-schema)
3. [Enums & Allowed Values](#3-enums--allowed-values)
4. [Order Lifecycle](#4-order-lifecycle)
5. [Checkout Flow — Step by Step](#5-checkout-flow--step-by-step)
6. [Payment Providers](#6-payment-providers)
7. [Stripe Integration](#7-stripe-integration)
8. [Webhook Events Handled](#8-webhook-events-handled)
9. [Stock Deduction Logic](#9-stock-deduction-logic)
10. [Tier Pricing & Discounts](#10-tier-pricing--discounts)
11. [Shipping Calculation](#11-shipping-calculation)
12. [Special Orders](#12-special-orders)
13. [Custom Tailoring Orders](#13-custom-tailoring-orders)
14. [In-Store / Manual Orders](#14-in-store--manual-orders)
15. [Guest Orders & Order Tracking](#15-guest-orders--order-tracking)
16. [Order Access Token (Security)](#16-order-access-token-security)
17. [Admin Order Management](#17-admin-order-management)
18. [API Endpoints Reference](#18-api-endpoints-reference)
19. [Validation Rules](#19-validation-rules)
20. [Email Notifications](#20-email-notifications)

---

## 1. System Overview

```
Customer adds to wishlist / guest builds cart
           │
           ▼
POST /api/checkout/create-order
  ├── Validate & normalize inputs (Zod)
  ├── Auth check (signed-in vs guest)
  ├── Fetch items (DB wishlist vs request body)
  ├── Stale pending order cleanup (Stripe only)
  ├── Stock validation (tier-aware)
  ├── Calculate totals + tier discount
  ├── Calculate shipping
  ├── [Stripe] Freeze FX rate, create Stripe Checkout Session
  ├── Generate order number (DB function)
  ├── Create order record (payment_status: pending)
  ├── Create order_items records
  └── Return { order_number, payment_url / QR details }

           │
           ▼
Customer pays
  ├── QR / Manual: Admin verifies screenshot → marks confirmed
  └── Stripe: Webhook handles confirmation automatically

           │
           ▼
Admin manages: processing → shipped → delivered
```

---

## 2. Database Schema

### `orders` Table — All Columns

| Column | Type | Constraint | Default | Description |
|---|---|---|---|---|
| `id` | `UUID` | `PRIMARY KEY` | `gen_random_uuid()` | Internal order ID |
| `order_number` | `TEXT` | `NOT NULL UNIQUE` | Auto-generated | Human-readable ID (DH-2026-0001) |
| `user_id` | `UUID` | FK → `profiles(id)` | `NULL` | Null for guest orders |
| `email` | `TEXT` | `NOT NULL` | — | Customer email (always present) |
| `phone` | `TEXT` | — | `NULL` | Customer phone |
| **Shipping Address** | | | | |
| `shipping_address` | `JSONB` | `NOT NULL` | — | Full address object |
| `shipping_country` | `TEXT` | `NOT NULL` | `'Nepal'` | Canonical country name |
| `shipping_speed` | `TEXT` | `CHECK` | `'standard'` | Delivery speed |
| `shipping_weight_grams` | `INTEGER` | — | `NULL` | Raw packed weight |
| `shipping_billable_weight_grams` | `INTEGER` | — | `NULL` | Billable weight (after rounding) |
| `shipping_rate_per_kg` | `NUMERIC(10,2)` | — | `NULL` | Rate used (international only) |
| `tracking_number` | `TEXT` | — | `NULL` | Courier tracking number |
| `shipped_at` | `TIMESTAMPTZ` | — | `NULL` | Dispatch timestamp |
| `delivered_at` | `TIMESTAMPTZ` | — | `NULL` | Delivery timestamp |
| **Financials** | | | | |
| `subtotal` | `DECIMAL(10,2)` | `NOT NULL CHECK (>= 0)` | — | Items total (after tier discount) |
| `shipping_cost` | `DECIMAL(10,2)` | `NOT NULL CHECK (>= 0)` | `0` | Shipping charge in NPR |
| `total` | `DECIMAL(10,2)` | `NOT NULL CHECK (>= 0)` | — | `subtotal + shipping_cost` |
| `currency` | `TEXT` | `NOT NULL` | `'NPR'` | Base currency (always NPR) |
| `applied_tier_discount` | `DECIMAL(10,2)` | — | `0` | Discount amount for Premium/VIP |
| **Stripe / Payment** | | | | |
| `payment_provider` | `TEXT` | `CHECK` | — | `stripe`, `manual_qr`, `in_store` |
| `payment_status` | `TEXT` | `CHECK` | `'pending'` | Current payment state |
| `payment_method` | `TEXT` | — | `NULL` | `card`, `cash`, `qr`, etc. |
| `stripe_payment_intent_id` | `TEXT` | `UNIQUE` | `NULL` | Stripe PI ID |
| `stripe_checkout_session_id` | `TEXT` | `UNIQUE` | `NULL` | Stripe Checkout Session ID |
| `charge_amount` | `INTEGER` | — | `NULL` | Amount in smallest unit (Stripe) |
| `charge_currency` | `TEXT` | — | `NULL` | Currency charged in (USD, EUR) |
| `fx_rate` | `NUMERIC` | — | `NULL` | Frozen FX rate at order time |
| `fx_rate_at` | `TIMESTAMPTZ` | — | `NULL` | When FX rate was fetched |
| `payment_expires_at` | `TIMESTAMPTZ` | — | `NULL` | Stripe session expiry |
| `payment_screenshot_url` | `TEXT` | — | `NULL` | QR payment proof image URL |
| **Order State** | | | | |
| `order_status` | `TEXT` | `CHECK` | `'pending'` | Current order stage |
| `order_source` | `TEXT` | `CHECK NOT NULL` | `'online'` | `online` or `in_store` |
| `customer_notes` | `TEXT` | — | `NULL` | Notes from customer |
| `admin_notes` | `TEXT` | — | `NULL` | Internal audit trail |
| **Flags** | | | | |
| `is_custom_tailoring` | `BOOLEAN` | — | `false` | Has measurement specs |
| `custom_measurements` | `JSONB` | — | `NULL` | Measurement data per item |
| `is_special_order` | `BOOLEAN` | — | `false` | Had OOS items at purchase |
| **In-Store** | | | | |
| `completed_at` | `TIMESTAMPTZ` | — | `NULL` | Manual completion time |
| `in_store_discount_percentage` | `INTEGER` | `CHECK (0-100)` | `0` | In-store discount % |
| `in_store_discount_amount` | `DECIMAL(10,2)` | `CHECK (>= 0)` | `0` | In-store discount amount |
| **Timestamps** | | | | |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL` | `NOW()` | Order creation time |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL` | `NOW()` | Last update time |

---

### `order_items` Table

| Column | Type | Constraint | Default | Description |
|---|---|---|---|---|
| `id` | `UUID` | `PRIMARY KEY` | `gen_random_uuid()` | Item ID |
| `order_id` | `UUID` | `NOT NULL` FK → `orders(id)` CASCADE | — | Parent order |
| `product_id` | `UUID` | FK → `products(id)` SET NULL | `NULL` | Product (nullable if deleted) |
| `variant_id` | `UUID` | FK → `product_variants(id)` SET NULL | `NULL` | Variant (nullable if deleted) |
| `product_name` | `TEXT` | `NOT NULL` | — | Snapshot of product name |
| `variant_details` | `TEXT` | `NOT NULL` | — | e.g., `"Navy / M"` |
| `unit_price` | `DECIMAL(10,2)` | `NOT NULL CHECK (>= 0)` | — | Price at time of order |
| `quantity` | `INT` | `NOT NULL CHECK (> 0)` | — | Units ordered |
| `subtotal` | `DECIMAL(10,2)` | `NOT NULL CHECK (>= 0)` | — | `unit_price × quantity` |
| `was_out_of_stock` | `BOOLEAN` | — | `false` | Was OOS when ordered |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL` | `NOW()` | Creation time |

---

### `shipping_address` JSONB Structure

```json
{
  "email":      "customer@example.com",
  "fullName":   "John Doe",
  "phone":      "+977 984-1234567",
  "address1":   "Jhamsikhel, Pulchowk Marg",
  "address2":   "Near Thamel (optional)",
  "city":       "Lalitpur",
  "state":      "Bagmati",
  "postalCode": "44700",
  "country":    "Nepal"
}
```

---

## 3. Enums & Allowed Values

### `order_status`

| Value | Meaning | Who Sets It |
|---|---|---|
| `pending` | Waiting for payment | System (on creation) |
| `confirmed` | Payment received & verified | Stripe webhook / Admin |
| `processing` | Being prepared/tailored | Admin |
| `shipped` | Dispatched to courier | Admin |
| `delivered` | Received by customer | Admin |
| `cancelled` | Cancelled | System / Admin |

**CHECK constraint:**
```sql
CHECK (order_status IN ('pending', 'confirmed', 'processing', 'shipped', 'delivered', 'cancelled'))
```

### `payment_status`

| Value | Meaning |
|---|---|
| `pending` | Awaiting payment |
| `processing` | QR screenshot uploaded, awaiting admin verification |
| `succeeded` | Payment confirmed |
| `failed` | Payment failed / session expired |
| `refunded` | Full refund issued |

**CHECK constraint:**
```sql
CHECK (payment_status IN ('pending', 'processing', 'succeeded', 'failed', 'refunded'))
```

### `payment_provider`

| Value | Description |
|---|---|
| `stripe` | International card payment via Stripe Checkout |
| `manual_qr` | eSewa / bank QR screenshot verification |
| `in_store` | Cash or card at physical store |

### `order_source`

| Value | Description |
|---|---|
| `online` | Placed via website |
| `in_store` | Manually created by admin |

**CHECK constraint:**
```sql
CHECK (order_source IN ('online', 'in_store'))
```

### `shipping_speed`

| Value | Description | Applies To |
|---|---|---|
| `standard` | Standard Nepal delivery | Nepal only |
| `economy` | Economy international (14-16 days) | International |
| `express` | Express international (7 days) | International |

---

## 4. Order Lifecycle

```
                        ┌──────────────────────────────┐
                        │          CREATED              │
                        │   order_status: pending       │
                        │   payment_status: pending     │
                        └──────────────┬───────────────┘
                                       │
                   ┌───────────────────┼───────────────────────────┐
                   │                   │                           │
        [QR/Manual Payment]    [Stripe Checkout]         [In-Store Sale]
                   │                   │                           │
                   ▼                   ▼                           ▼
         Screenshot uploaded    Customer pays on       Admin marks completed
         payment_status:        Stripe hosted page     immediately
         → 'processing'         Webhook fires          order_status: 'confirmed'
                   │                   │               payment_status: 'succeeded'
                   │                   ▼
                   │        checkout.session.completed
                   │        order_status → 'confirmed'
                   │        payment_status → 'succeeded'
                   │        wishlist cleared
                   │        confirmation email sent
                   ▼
         Admin verifies screenshot
         → marks order_status: 'confirmed'
         → payment_status: 'succeeded'
         → confirmation email sent
                   │
                   ▼
         ┌─────────────────────┐
         │      CONFIRMED      │
         │  payment verified   │
         └──────────┬──────────┘
                    │
                    ▼
         ┌─────────────────────┐
         │     PROCESSING      │
         │  being prepared     │
         └──────────┬──────────┘
                    │
                    ▼
         ┌─────────────────────┐
         │      SHIPPED        │
         │  tracking number    │
         └──────────┬──────────┘
                    │
                    ▼
         ┌─────────────────────┐
         │     DELIVERED       │  ← Final state (normal)
         └─────────────────────┘

         ┌─────────────────────┐
         │     CANCELLED       │  ← Final state (failure)
         │  stock released     │
         └─────────────────────┘
```

---

## 5. Checkout Flow — Step by Step

**Endpoint:** `POST /api/checkout/create-order`

### Step 1 — Request Validation (Zod)

```ts
// Required fields
shipping_address: {
  email:      string (valid email)
  fullName:   string (min 2 chars)
  phone:      string (min 10 chars)
  address1:   string (min 5 chars)
  city:       string (min 2 chars)
  state:      string (min 2 chars)
  country:    string
}
// Optional
shipping_speed: 'standard' | 'economy' | 'express'
items:          array (guest only)
customer_notes: string
currency:       3-char code (default: 'NPR')
```

### Step 2 — Country Validation

- Server normalizes country name (handles aliases, typos)
- Checks blocked countries list
- Sets `canonicalCountry` for consistent DB storage

### Step 3 — Auth Check

```
Signed-in user → fetch wishlist from DB (trust nothing from client)
Guest user     → use items from request body, re-fetch prices from DB
```

> **Security:** Guest item prices, names, and product details are **never trusted from the client**. The server re-fetches all product data by `variant_id`.

### Step 4 — Stale Order Cleanup (Stripe only)

Before processing a new Stripe checkout, any existing `pending` Stripe orders are:
1. Retrieved from Stripe to check session status
2. If `open` → expired via Stripe API
3. If `expired` → marked `cancelled` + `failed` in DB via Compare-and-Set

This prevents double-booking inventory across concurrent checkout attempts.

### Step 5 — Stock Validation

For each item:
1. Fetch variant from DB (`stock_quantity`, `is_available`)
2. Run `canPurchaseProduct(stock_quantity, userTier)` — premium members may purchase OOS items
3. Check requested quantity ≤ available stock
4. Collect all errors, return all at once (not one at a time)

### Step 6 — Pricing & Totals

```
regularSubtotal = sum(price × quantity)
subtotal = isMember ? floor(regularSubtotal × 0.9) : regularSubtotal
           (Premium / VIP get 10% discount)
applied_tier_discount = regularSubtotal - subtotal
```

### Step 7 — Shipping Calculation

```
isNepal = country is Nepal
effectiveSpeed = isNepal ? 'standard' : (input speed or 'economy')
shippingResult = calculateShipping({ tier, country, city, speed, items })
shipping = shippingResult.shipping_cost
```

### Step 8 — FX Rate (Stripe only)

```
Fetch live rate for charge currency (USD, EUR, etc.)
chargeAmount = convert(total_NPR, rate, chargeCurrency)  → minor units
expiresAt = now + 31 minutes  (Stripe session window)
```

### Step 9 — Order Number Generation

```sql
SELECT generate_order_number()
-- Returns: 'DH-2026-0042'
-- Format: DH-{YYYY}-{NNNN zero-padded}
-- SECURITY DEFINER function (bypasses RLS)
```

### Step 10 — Create `orders` Record

Uses `serviceClient` (bypasses RLS) to insert with `payment_status: 'pending'`.

### Step 11 — Create `order_items` Records

Snapshot of product data at time of purchase:
- `product_name` — copied from product
- `variant_details` — `"Navy / M"`
- `unit_price` — price at time of order
- `was_out_of_stock` — flag for special order items

### Step 12 — Stripe Session / QR Return

```
Stripe:
  → stripe.checkout.sessions.create(...)
  → return { payment_url, order_number, order_id }

QR/Manual:
  → return { order_number, order_id, qr_details }
```

---

## 6. Payment Providers

### Manual QR (`manual_qr`)

Used for Nepal-based customers paying via eSewa or bank QR.

**Flow:**
1. Customer submits order → gets `order_number`
2. Customer scans QR, pays, uploads screenshot
3. Admin sees screenshot in order detail view
4. Admin verifies payment → changes `order_status` to `confirmed`
5. `payment_status` auto-set to `succeeded` when order is confirmed by admin

**Fields used:**
- `payment_screenshot_url` — Supabase Storage URL of uploaded screenshot
- `payment_method` — set to `'qr'` by admin

### Stripe (`stripe`)

Used for international customers paying by card.

**Flow:**
1. Customer selects non-NPR currency
2. API creates Stripe Checkout Session with frozen FX rate
3. Customer pays on Stripe hosted page
4. Stripe fires `checkout.session.completed` webhook
5. Webhook confirms order automatically

**Fields used:**
- `stripe_checkout_session_id`
- `stripe_payment_intent_id`
- `charge_amount` — in Stripe minor units (cents)
- `charge_currency` — USD, EUR, etc.
- `fx_rate` — frozen at order creation time
- `payment_expires_at` — 31 minutes from creation

### In-Store (`in_store`)

Used by admin to create manual orders for walk-in customers.

**Flow:**
1. Admin opens `/admin/orders/manual`
2. Fills customer + item details
3. Chooses payment: `cash` or `card`
4. Order created with `order_source: 'in_store'`, immediately `confirmed`

**Fields used:**
- `order_source: 'in_store'`
- `payment_method: 'cash' | 'card'`
- `in_store_discount_percentage`
- `in_store_discount_amount`
- `completed_at`

---

## 7. Stripe Integration

### Checkout Session Creation

```ts
stripe.checkout.sessions.create({
  mode: 'payment',
  currency: chargeCurrency,          // e.g., 'usd'
  amount_total: chargeAmount,        // in minor units (cents)
  client_reference_id: orderId,
  metadata: { order_id: orderId, order_number: orderNumber },
  success_url: `${siteUrl}/order-confirmation/${orderNumber}?session_id={CHECKOUT_SESSION_ID}`,
  cancel_url: `${siteUrl}/checkout`,
  expires_at: expiresAtUnix,         // now + 31 minutes
})
```

### FX Rate Freezing

The NPR total is converted to the charge currency **once** at order creation using a live rate:

```
chargeAmount = round(total_NPR / rate) → minor units
```

The rate is stored in `fx_rate` and `fx_rate_at` for audit. If a customer pays a different amount (rate drift), the webhook detects a **mismatch** and does NOT confirm the order.

### Session Expiry

Stripe checkout sessions expire after **31 minutes**. If expired:
- Stripe fires `checkout.session.expired`
- Webhook cancels the order (`order_status: cancelled`, `payment_status: failed`)

---

## 8. Webhook Events Handled

**Endpoint:** `POST /api/webhooks/stripe`  
**Security:** Stripe signature verified with `STRIPE_WEBHOOK_SECRET`

### `checkout.session.completed`

Triggered when customer completes payment on Stripe.

```
1. Verify payment_status = 'paid'
2. Lookup order by stripe_checkout_session_id
3. Verify amount + currency match frozen charge_amount/charge_currency
4. If mismatch → alert admin, do NOT confirm
5. If order already cancelled → auto-refund (late payment)
6. Compare-and-Set: pending+pending → confirmed+succeeded
7. Clear customer wishlist (variants that were ordered)
8. Send order confirmation emails
```

**Compare-and-Set pattern:**
```sql
UPDATE orders
SET order_status='confirmed', payment_status='succeeded'
WHERE id=? AND order_status='pending' AND payment_status='pending'
```
This ensures exactly-once confirmation even with concurrent webhook retries.

### `checkout.session.expired`

Triggered when session times out (31 min window).

```
1. Lookup order by session ID
2. If already succeeded/refunded → no-op
3. If already cancelled → no-op
4. Compare-and-Set: pending+pending → cancelled+failed
```

### `payment_intent.payment_failed`

Triggered on card decline or bank rejection.

```
1. Lookup order by stripe_payment_intent_id
2. Append decline note to admin_notes (timestamp + error message)
3. Do NOT change order/payment status
   (session may still be retried with a different card)
```

### `charge.refunded`

Triggered when a refund is issued from the Stripe dashboard.

```
Partial refund:
  → Append note to admin_notes only, no status change

Full refund:
  → Set payment_status = 'refunded' (order_status unchanged)
  → If order was 'confirmed' or 'shipped' → alert admin (manual stock/ship review)
  → Send customer refund notice email

Full refund of amount-mismatch order:
  → Set order_status = 'cancelled', payment_status = 'refunded'
  → Releases stock via DB trigger
```

### Late Payment Auto-Refund

If a customer's Stripe payment arrives **after** the order was already cancelled (session expired + customer somehow still paid):

```
1. checkout.session.completed fires for a cancelled order
2. Webhook detects order_status = 'cancelled'
3. Auto-refund via stripe.refunds.create({ idempotencyKey: 'refund-{orderId}' })
4. Set payment_status = 'refunded'
5. Send customer notification email
```

---

## 9. Stock Deduction Logic

Stock is deducted **after** successful payment, via a database trigger:

```sql
CREATE TRIGGER trigger_decrease_stock
  AFTER UPDATE ON orders
  FOR EACH ROW
  EXECUTE FUNCTION decrease_stock_on_payment_success();
```

**Function logic:**
```sql
-- Only runs when payment_status changes TO 'succeeded'
IF NEW.payment_status = 'succeeded' AND OLD.payment_status != 'succeeded' THEN
  UPDATE product_variants
  SET
    stock_quantity = stock_quantity - ordered_qty,
    is_available = CASE WHEN stock_quantity - ordered_qty <= 0 THEN false ELSE true END
  FROM order_items
  WHERE order_items.order_id = NEW.id
    AND product_variants.id = order_items.variant_id;
END IF;
```

### Tier-Based Stock Rules (`canPurchaseProduct`)

| Stock | Regular / Loyal | Premium / VIP |
|---|---|---|
| `> 0` | ✅ Can purchase | ✅ Can purchase |
| `= 0` | ❌ Out of stock | ✅ Can purchase (special order) |

Premium and VIP members can purchase out-of-stock items. These become **Special Orders** (`is_special_order: true`).

---

## 10. Tier Pricing & Discounts

### Member Discount

| Tier | Discount | Applies To |
|---|---|---|
| `regular` | None | — |
| `loyal` | None | — |
| `premium` | **10% off** | Subtotal |
| `vip` | **10% off** | Subtotal |

```ts
const isMember = userTier === 'premium' || userTier === 'vip';
const subtotal = isMember
  ? Math.round(regularSubtotal * 0.9)
  : regularSubtotal;
const appliedTierDiscount = isMember ? regularSubtotal - subtotal : 0;
```

`applied_tier_discount` is stored on the order and shown in the financial breakdown.

### Shipping Benefits

| Tier | Nepal | International |
|---|---|---|
| `regular` | Standard rate | Paid |
| `loyal` | Standard rate | Paid |
| `premium` | Free | Reduced / Free |
| `vip` | Free | Free (economy) |

---

## 11. Shipping Calculation

**Function:** `calculateShipping()` from `src/lib/constants/shipping.ts`

### Nepal Orders

- Always `speed: 'standard'`
- Flat rate or free depending on tier
- No weight calculation

### International Orders

```
billableWeight = max(actualWeight, volumetricWeight)
rate = rate_per_kg[country_zone][speed]
shipping_cost = billableWeight × rate
```

**Speed options:**
- `economy` — 14-16 days
- `express` — 7 days

### Error Types

| Error | Code | Meaning |
|---|---|---|
| `ShippingBlockedCountryError` | `BLOCKED_COUNTRY` | Country on blocked list |
| `ShippingUnknownCountryError` | `UNKNOWN_COUNTRY` | Country not recognized |
| `ShippingRatesNotVerifiedError` | `RATES_NOT_VERIFIED` | International rates temporarily paused |

---

## 12. Special Orders

A **Special Order** is one where at least one item was **out of stock** at the time of purchase. Only Premium and VIP members can place special orders.

**Flags set on order:**
- `is_special_order: true`
- `order_items.was_out_of_stock: true` per OOS item

**Admin visibility:**
- Amber "Special Order" badge on order detail page
- "⭐ Made to Order" badge on each OOS item in the order list
- Alert banner: "Estimated fulfillment: 2-3 weeks"

**Email:**
- Customer receives a special order notification email (different template)

---

## 13. Custom Tailoring Orders

A **Custom Tailoring Order** contains items with customer-provided body measurements.

**Flags set on order:**
- `is_custom_tailoring: true`
- `custom_measurements: JSONB` — measurements per item

### Measurements Structure

```json
{
  "item_1_Pure Merino Wool Sweater": {
    "chest": "42",
    "waist": "36",
    "hips": "40",
    "shoulder": "18",
    "sleeve_length": "24",
    "body_length": "28",
    "notes": "Please add 1 inch extra to chest"
  }
}
```

**Admin visibility:**
- Gold "Custom Tailoring Commission" badge on order
- Full measurement table displayed in order detail
- Scissors icon indicator

---

## 14. In-Store / Manual Orders

Admins can create orders for walk-in customers via `/admin/orders/manual`.

**Route:** `POST /api/admin/orders/manual`

**Fields unique to in-store orders:**

| Field | Description |
|---|---|
| `order_source` | `'in_store'` |
| `payment_method` | `'cash'` or `'card'` |
| `completed_at` | Timestamp of in-store purchase |
| `in_store_discount_percentage` | 0-100% discount |
| `in_store_discount_amount` | Computed discount value |

**Behavior:**
- Created directly as `order_status: 'confirmed'`, `payment_status: 'succeeded'`
- Stock deducted immediately via trigger
- No Stripe session created
- Admin email notification sent

---

## 15. Guest Orders & Order Tracking

### Guest Checkout

Guests can check out without creating an account. The order is stored with `user_id: null`.

**Security:** Guest items prices/names are re-fetched from DB by `variant_id` — client-provided prices are ignored.

### Order Tracking

**Endpoint:** `POST /api/orders/track`

```json
Request:
{
  "order_number": "DH-2026-0042",
  "email": "customer@example.com"
}

Response:
{
  "success": true,
  "data": {
    "order": { ...order fields minus admin_notes, stripe_pi_id, shipping rates },
    "token": "<hmac-token>"
  }
}
```

The returned `token` is used for subsequent guest actions (re-checkout retry, signing up post-checkout).

### Post-Checkout Account Creation

After a guest order, the customer can create an account. Their order is then linked to their new user profile.

---

## 16. Order Access Token (Security)

**File:** `src/lib/orders/order-token.ts`

Guests receive a short-lived **HMAC token** to prove ownership of their order without being signed in.

```ts
// Generate
generateOrderAccessToken(order_number, email)
→ HMAC-SHA256(order_number + email, ORDER_TOKEN_SECRET)

// Verify
verifyOrderAccessToken(token, order_number)
→ Compare provided token vs expected HMAC
```

**Used for:**
- Guest stale order cleanup (verify before cancelling previous order)
- Post-checkout account creation (link order to new account)
- Order tracking API (returned on successful track lookup)

**Secret:** `ORDER_TOKEN_SECRET` environment variable (never in code)

---

## 17. Admin Order Management

### Order List (`/admin/orders`)

- Paginated table with filters
- Columns: Order #, Customer, Date, Status, Payment, Total, Items
- Filters: status, payment_provider, date range, search

### Order Detail (`/admin/orders/{id}`)

**Sections:**
1. **Header** — Order number, payment provider badge, status selector, action buttons
2. **Alerts** — Mismatch alert (Stripe amount mismatch), Special Order banner
3. **Items** — Product image, name, size, color, price, "Made to Order" badge if OOS
4. **Measurements** — Custom tailoring specs (if applicable)
5. **Financial Breakdown** — Subtotal, tier discount, shipping, total
6. **Payment Info** — Status, method, provider, Stripe dashboard links
7. **Shipping Info** — Address, speed, country, tracking
8. **Customer Info** — Name, email, tier badge
9. **Admin Notes** — Audit trail of all status changes and webhook events

### Status Management

```
Admin selects new status from dropdown
→ PATCH /api/admin/orders/{id}
  body: { status: "confirmed", payment_status: "succeeded" (auto for non-Stripe) }

Allowed transitions (business logic):
  pending → confirmed / cancelled
  confirmed → processing
  processing → shipped
  shipped → delivered
  any → cancelled (with Stripe warning if payment_status=succeeded)
```

**Auto behavior when confirming non-Stripe order:**
- `payment_status` automatically set to `'succeeded'`
- Stock deduction trigger fires
- Confirmation email sent to customer

### Email Customer

Admin can send custom emails from the order detail page using:
- Pre-built templates: "Payment Verified", "Order Dispatched", "Custom Tailoring Update", "Payment Proof Required"
- Or free-form custom subject + body

**Endpoint:** `POST /api/admin/orders/{id}` with `{ subject, message }`

---

## 18. API Endpoints Reference

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/checkout/create-order` | Public | Create new order |
| `GET` | `/api/orders` | Signed-in | Get user's orders |
| `GET` | `/api/orders/{order_number}` | Signed-in | Get single order |
| `POST` | `/api/orders/track` | Public | Guest order tracking |
| `POST` | `/api/orders/custom-tailoring` | Signed-in | Submit tailoring order |
| `GET` | `/api/admin/orders` | Admin | List all orders |
| `GET` | `/api/admin/orders/{id}` | Admin | Order detail |
| `PATCH` | `/api/admin/orders/{id}` | Admin | Update status |
| `POST` | `/api/admin/orders/{id}` | Admin | Send customer email |
| `POST` | `/api/admin/orders/manual` | Admin | Create in-store order |
| `POST` | `/api/checkout/cancel-stripe` | Public | Cancel pending Stripe order |
| `GET` | `/api/checkout/user-data` | Signed-in | Pre-fill checkout from profile |
| `POST` | `/api/webhooks/stripe` | Stripe (sig) | Stripe webhook handler |

---

## 19. Validation Rules

### Create Order

| Field | Rule |
|---|---|
| `email` | Valid email format |
| `fullName` | Min 2 characters |
| `phone` | Min 10 characters |
| `address1` | Min 5 characters |
| `city` | Min 2 characters |
| `state` | Min 2 characters |
| `country` | Valid, non-blocked country |
| `shipping_speed` | `standard`, `economy`, or `express` only |
| `currency` | Exactly 3 characters |
| `items` (guest) | At least one item, each with valid `variant_id` (UUID) |
| `quantity` per item | Integer 1–20 |

### Order Items (DB)

| Field | Rule |
|---|---|
| `unit_price` | `>= 0` |
| `quantity` | `> 0` |
| `subtotal` | `>= 0` |

### In-Store Discount (DB)

| Field | Rule |
|---|---|
| `in_store_discount_percentage` | Integer `0-100` |
| `in_store_discount_amount` | `>= 0` |

---

## 20. Email Notifications

### Sent Automatically

| Trigger | Recipients | Template |
|---|---|---|
| Order confirmed (Stripe webhook) | Customer + Admin | Tier-specific order confirmation |
| Order confirmed (Admin manual) | Customer | Order confirmation |
| Late payment auto-refund | Customer | Refund notification |
| Full refund processed | Customer | Refund notice |
| New order created (admin alert) | Admin | Admin order notification |
| Stripe amount mismatch | Admin | Critical alert |

### Sent Manually

| Action | Triggered By | Template |
|---|---|---|
| "Email Customer" button | Admin | Custom subject + body |
| Payment Verified template | Admin | Pre-built template |
| Order Dispatched template | Admin | Pre-built template |
| Custom Tailoring Update | Admin | Pre-built template |
| Payment Proof Required | Admin | Pre-built template |

### Tier-Specific Confirmation Emails

The confirmation email template varies by customer tier:

| Tier | Template | Extras |
|---|---|---|
| `regular` | Standard | — |
| `loyal` | Loyal tier | Loyalty recognition |
| `premium` | Premium tier | Discount confirmation |
| `vip` | VIP tier | VIP concierge messaging |

---

## Quick Reference

### Order Number Format

```
DH-{YEAR}-{SEQUENCE}
e.g. DH-2026-0001, DH-2026-0042
```

### Status Badge Colors (Admin UI)

| Status | Style |
|---|---|
| `pending` | Yellow |
| `confirmed` | Blue |
| `processing` | Blue |
| `shipped` | Indigo |
| `delivered` | Green |
| `cancelled` | Red |

### Payment Provider Badges (Admin UI)

| Provider | Style |
|---|---|
| `stripe` | Blue — "Card (Stripe)" |
| `manual_qr` | Purple — "Manual QR" |
| `in_store` | Amber — "In-Store" |

### Critical Environment Variables

| Variable | Purpose |
|---|---|
| `STRIPE_SECRET_KEY` | Stripe API client |
| `STRIPE_WEBHOOK_SECRET` | Webhook signature verification |
| `NEXT_PUBLIC_STRIPE_PUBLISHABLE_KEY` | Client-side Stripe |
| `ORDER_TOKEN_SECRET` | HMAC token for guest order access |
| `NEXT_PUBLIC_SITE_URL` | Used in Stripe success/cancel URLs |

---

**End of Document**
