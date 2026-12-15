# Shopping & Order Lifecycle — Complete Documentation

The complete customer journey: from first seeing a product, through adding to bag, checkout, payment, order confirmation, and the full order lifecycle to delivery.

---

## Table of Contents

1. [Journey Overview](#1-journey-overview)
2. [Stage 1 — Discovering a Product](#2-stage-1--discovering-a-product)
3. [Stage 2 — Viewing the Product Detail Page](#3-stage-2--viewing-the-product-detail-page)
4. [Stage 3 — Adding to the Bag (Wishlist)](#4-stage-3--adding-to-the-bag-wishlist)
5. [Stage 4 — Reviewing the Bag](#5-stage-4--reviewing-the-bag)
6. [Stage 5 — Checkout Page](#6-stage-5--checkout-page)
7. [Stage 6 — Live Shipping Quote](#7-stage-6--live-shipping-quote)
8. [Stage 7 — Placing the Order](#8-stage-7--placing-the-order)
9. [Stage 8 — Payment (Nepal QR / International Stripe)](#9-stage-8--payment-nepal-qr--international-stripe)
10. [Stage 9 — Order Confirmation Page](#10-stage-9--order-confirmation-page)
11. [Stage 10 — Post-Payment Confirmation](#11-stage-10--post-payment-confirmation)
12. [Stage 11 — Post-Checkout Account Conversion](#12-stage-11--post-checkout-account-conversion)
13. [Order Lifecycle States](#13-order-lifecycle-states)
14. [Order Tracking](#14-order-tracking)
15. [Edge Cases & Recovery Paths](#15-edge-cases--recovery-paths)
16. [Full End-to-End Flow Diagram](#16-full-end-to-end-flow-diagram)

---

## 1. Journey Overview

```
Discover → View PDP → Select Variant → Add to Bag → Review Bag →
Checkout Form → Shipping Quote → Place Order → Pay (QR or Stripe) →
Confirmation → (Guest: Account Conversion) → Order Fulfilled → Track
```

Two parallel tracks exist throughout:

| Track | Bag Storage | Order Source at Checkout | Payment |
|---|---|---|---|
| **Guest** | `localStorage` | Request body (`items` array) | QR (Nepal) or Stripe (Intl) |
| **Logged-in** | `wishlist_items` DB table | Server fetches wishlist directly | QR (Nepal) or Stripe (Intl) |

Both tracks produce identical orders. Guests can check out with zero friction, and optionally convert to an account after payment.

---

## 2. Stage 1 — Discovering a Product

### Entry Points

| Surface | What the Customer Sees |
|---|---|
| Homepage — Collection Highlights | 3–4 "Renaissance" products (tops, bottoms, jackets, knitwear) |
| Homepage — New Arrivals | Lookbook carousel of the 6 newest products, auto-advancing every 4s |
| Homepage — Best Sellers | 4 products via 3-priority selection (manual flag → sales → newest) |
| Category page `/men/[slug]` | Full product grid, tier-filtered, with badges |
| Navbar mega menu | Direct links to subcategories and collections |
| Recommendation grid (on any PDP) | Up to 6 similar products |

### What Determines Visibility

Every product surface passes through `filterProductsByTier(products, userTier, now)`:

- **VIP-exclusive products** (`is_vip_exclusive = true`) — visible to Gold members only, permanently.
- **Early access products** — cascade through tier windows (Gold 48h → Elite 48h → Loyal 24h → public) computed from `early_access_start_date`.
- Everything else — visible to all.

Prices render via `formatPrice(nprAmount)` from `CurrencyContext`, converting NPR into the visitor's local currency (detected via IP geolocation on first page load, cached in `sessionStorage`).

---

## 3. Stage 2 — Viewing the Product Detail Page

**URL:** `/men/product/[slug]` — always `force-dynamic` so stock and images are fresh.

### What Loads

The server fetches, in sequence:
1. The product with all variants, color-tagged images, subcategory
2. Its "Style With" cross-sell pairing (if configured)
3. Up to 6 recommendations (DB RPC `get_product_recommendations`)
4. Its size guide (if enabled)
5. Site settings (return policy, etc.)

The customer then interacts with:

**Color swatches** — selecting a color re-filters the image gallery to that color's images (via `color_name` tagging) and recomputes stock for the color+size variant.

**Size buttons** (or a dropdown for phone-case-style products) — each size maps to a variant with its own stock. Out-of-stock sizes appear grayed out for Regular/Loyal/Guest users; Elite and Gold users can still select them (special order: "Available on Request — Specially made for you").

**Pricing** — Regular/Loyal/Gold/Guest see `formatPrice(base_price)`. Elite users see the `PrivatePricing` card showing their 10% member price, the struck-through regular price, and a savings badge.

**Accordions** — description, care, returns, payment process, shipping info.

**CTA button** states:

| Condition | Button Label | Action |
|---|---|---|
| In stock | "Checkout" | Adds to bag and opens the bag drawer |
| Out of stock, Elite/Gold | "Order Now" | Same — special order flow |
| Out of stock, others | "Out of Stock" | Disabled |

The button triggers the `WishlistButton` click programmatically (`document.querySelector('[aria-label*="wishlist"]').click()`), which adds the selected variant and opens the drawer.

---

## 4. Stage 3 — Adding to the Bag (Wishlist)

**Component:** `WishlistButton` (bookmark icon, top-right of the PDP info panel)

### What Gets Added

```ts
{
    id: variantId || productId,   // variant-level uniqueness
    name, price (NPR), image,
    color, size, slug,
    variant_id, product_id,       // required for checkout
    quantity: 1,
    custom_measurements?,          // if tailoring measurements were entered
}
```

### Guest Path

The item is appended to `localStorage["wishlist"]` (skipping duplicates by `variant_id` / `product_id`), and the `WishlistDrawer` slides open.

### Logged-In Path

An **optimistic update** adds the item to local state immediately, the drawer opens, and `POST /api/wishlist/add` fires with `product_id`, `variant_id`, `quantity`, and any `custom_measurements`. On success, the server response replaces the optimistic item (real IDs, stock, image). On failure, the item is rolled back. The `ALREADY_IN_WISHLIST` error is handled silently — the drawer just opens.

### Stock Note

`useWishlistStock()` enriches every bag item with live stock data, so the bag and checkout surfaces can warn about out-of-stock items before order placement.

---

## 5. Stage 4 — Reviewing the Bag

Two surfaces: the slide-in **WishlistDrawer** (appears on add) and the full **`/wishlist`** page.

### Wishlist Page (`WishlistPageContent`)

- Lists all items with images, color/size, quantities, and stock status
- Per-item: remove, change quantity, change variant
- Subtotal computed with member pricing for Elite users (`calculateMemberPrice` per line)
- "Proceed to Checkout" button → `/checkout`

Guests see their localStorage items; logged-in users see DB items synced through `WishlistContext`. On login, any guest localStorage items are migrated to the DB automatically and localStorage is cleared.

---

## 6. Stage 5 — Checkout Page

**URL:** `/checkout` — `CheckoutClient` orchestrates everything.

### Page Load Sequence

1. **Silent pending-order cleanup** — if the customer has a `stripe_pending_order` in `sessionStorage` (from an abandoned Stripe attempt), it is cancelled via `POST /api/checkout/cancel-stripe` and stock is refreshed. This also runs on BFCache restore (browser back).
2. **User data fetch** — `GET /api/checkout/user-data` returns the logged-in user's email and default address; the form is prefilled. Guests start blank (country defaults to Nepal).
3. **Bag items** load from `WishlistContext` + `useWishlistStock`.

### Form Fields (Zod-validated)

| Field | Validation |
|---|---|
| email | valid email, required |
| fullName | min 2 chars |
| phone | min 10 chars |
| address1 | min 5 chars |
| city | min 2 chars — required for shipping calculation |
| state | min 2 chars |
| country | from dropdown (blocked countries excluded, Nepal first) |
| postalCode / address2 | optional |

### Layout

```
┌──────────────────────────┬─────────────────────┐
│ CheckoutForm             │ OrderSummary        │
│                          │                     │
│  Contact Information     │  Item list w/ images│
│   email, phone           │  qty + line totals  │
│                          │  "View Measurements"│
│  Shipping Address        │   (tailored items)  │
│   country, name,         │                     │
│   address, city, state   │  Subtotal          │
│                          │  Shipping  → live  │
│  Delivery                │  Total     → live  │
│   (intl: speed radios)   │                     │
│                          │  [Pay] button      │
└──────────────────────────┴─────────────────────┘
```

### Order Summary Live Values

- **Subtotal** — member-priced per line for Elite, then summed
- **Shipping** — "Calculating…", "Enter city to calculate", a price, "Free", or "Free · Gold Benefit" (international economy for Gold members)
- **Total** — shows "—" until a definite shipping cost exists
- For foreign-currency visitors, a disclaimer notes the final charge is confirmed on the payment page

### Pay Button Disabled When

Form invalid, no items, any item missing `variant_id`, quote loading, quote error, or shipping cost unknown. This guarantees the order can never be placed without a validated shipping amount.

---

## 7. Stage 6 — Live Shipping Quote

**Endpoint:** `POST /api/shipping/quote`

The quote re-fetches whenever country, city, or the item set changes — debounced 600ms, with stale-response guarding (a fetch counter invalidates late arrivals) and request aborting.

**Request:** `items: [{variant_id, quantity}]`, `country`, `city`, `is_bespoke`
**Response:** both speed quotes at once:

```json
{
  "economy":  { "shipping_cost_npr": 3400, "is_free": false },
  "express":  { "shipping_cost_npr": 6800, "is_free": false },
  "dap_notice_required": true
}
```

Domestic (Nepal) orders see only a standard-delivery notice (cost derives from city: valley vs. outside). International orders see Economy (14–16 days) and Express (7 days) radio options with prices. If `dap_notice_required`, a customs/duties (DAP) notice is displayed.

The quote is display-only at this stage — the server recalculates shipping authoritatively in `create-order`.

---

## 8. Stage 7 — Placing the Order

**Endpoint:** `POST /api/checkout/create-order`

### Request

```ts
{
    shipping_address: { ...form fields },
    shipping_speed: 'economy' | 'express' | 'standard',
    currency: 'NPR' | 'USD' | ...,   // from CurrencyContext
    items?: [guest items with variant_id + quantity],
    previous_order_number?, previous_order_token?,  // guest stale-order cleanup
    customer_notes?
}
```

### Server Steps (in order)

1. **Validate** the request with Zod; normalize the country, reject blocked countries
2. **Resolve payment path** — `currency === 'NPR'` → manual QR; anything else → Stripe (whitelist-resolved, USD fallback)
3. **Load items** — signed-in: full wishlist from DB with product/variant details and weights. Guest: only `variant_id` + `quantity` trusted; names, prices, colors, sizes, and images are all re-fetched from the DB (client-supplied prices ignored)
4. **Stale Stripe order cleanup** — finds the user's (or the token-verified guest's) pending Stripe orders, expires their open Stripe sessions, cancels the orders (compare-and-set on `pending`/`pending`), so only one active checkout exists
5. **Stock validation** — each variant must be available; Elite/Gold may buy out-of-stock variants (special orders); insufficient quantity returns per-item errors
6. **Totals** — subtotal (10% off for Elite/Gold), shipping via `calculateShipping` (tier-aware, weight-based, zone-based for international), total
7. **FX freeze** (Stripe only) — fetch rate, compute `charge_amount` in minor units, set `payment_expires_at` = now + 31 min
8. **Order number** — `generate_order_number()` RPC → `DH-YYYY-NNNN`
9. **Special order detection** — flags out-of-stock items ordered by Elite/Gold
10. **Insert** the `orders` row (pending/pending) and `order_items` snapshot rows
11. **Stripe session** (Stripe only) — creates the Checkout Session with the frozen amount; returns `session_url`
12. **Guest token** — `generateOrderAccessToken(order_number, email)` HMAC token returned for guest access
13. **Emails** — order confirmation (tier-aware template) + admin notification; special-order alert if applicable

### Client Handling of the Response

**Stripe:** `sessionStorage['stripe_pending_order'] = {order_number, token}` is written, then `window.location.href = session_url` (hard redirect). The bag is intentionally **not** cleared — items remain until payment succeeds.

**QR (Nepal):** the bag is cleared immediately, and the customer is routed to `/order-confirmation/[order_number]?token=...`.

For logged-in users, the shipping address is also saved via `PUT /api/profile/address` (failure doesn't block the order).

---

## 9. Stage 8 — Payment

### Nepal (Manual QR)

The confirmation page auto-opens the `PaymentDrawer` (because `payment_provider !== 'stripe'` and status is pending):

1. A QR code for the bank transfer is displayed with the NPR amount
2. The customer pays via mobile banking
3. The customer uploads a screenshot of the payment receipt
4. `payment_status` moves to `processing` (screenshot received, awaiting admin verification)
5. Admin reviews the receipt in the admin panel and confirms → `succeeded`, `order_status: confirmed`

The customer can re-open the drawer to re-upload ("Uploaded the wrong screenshot? Re-upload here").

### International (Stripe Checkout)

The customer lands on Stripe's hosted page, pays in their local currency, and is redirected back to the site (success → confirmation page; cancel → `/checkout?cancelled=1&order=...&token=...`).

**Cancellation path:** the checkout page detects `cancelled=1`, calls `POST /api/checkout/cancel-stripe` with the order number + token. If Stripe reports the session was actually paid (`ALREADY_PAID`), the customer is redirected to the confirmation page instead. Otherwise the pending order is cancelled, stock is restored, the bag is refreshed, and the message "Checkout was cancelled. Your items remain safely in your bag." is shown.

**Success path — webhook:** Stripe fires `checkout.session.completed`. The handler verifies `session.amount_total` and `session.currency` match the order's frozen `charge_amount`/`charge_currency`. On match: payment `succeeded`, order `confirmed`, stock decremented (DB trigger), confirmation + admin emails sent. On mismatch: admin is alerted, the order stays pending for manual review/refund.

---

## 10. Stage 9 — Order Confirmation Page

**URL:** `/order-confirmation/[order_number]?token=...` (token for guests)

The page fetches the order (`GET /api/orders/[order_number]`, token-authenticated for guests) and renders a status-aware header:

| State | Header |
|---|---|
| QR pending | "Order Created — Payment Required" + auto-opened PaymentDrawer |
| QR processing | "Screenshot Received — Awaiting Verification" with re-upload link |
| Stripe pending | "Confirming Your Payment" — auto-polls every 3s, up to 5 times, for webhook confirmation |
| Succeeded | "Your order is confirmed—Thank You" |
| Failed | "Payment Incomplete for Order #..." + re-upload receipt button |
| Refunded | "Order #... Refunded" |
| Cancelled | "Order #... Cancelled" (stock restored) |

Below the header: delivery details, shipping method (Economy/Express/International for international orders), the item list with quantities (a "Custom" tag marks tailored items), and the financial summary — subtotal, shipping (with "Free · Gold Member Benefit" where applicable), and total.

When Stripe payment succeeds, the page clears `stripe_pending_order` from sessionStorage and clears the bag.

---

## 11. Stage 10 — Post-Payment Confirmation

Once payment is confirmed:

1. Stock is decremented by the `decrease_stock_on_payment_success()` DB trigger
2. The customer receives the tier-aware confirmation email (amounts in NPR for QR orders, in the charge currency for Stripe orders)
3. Admin receives the order notification (both NPR total and Stripe charge amount)
4. `calculate_user_tier()` runs, updating the customer's tier and spend stats
5. For near-Gold customers, VIP eligibility is checked and an invitation may be created

Order fulfilment then proceeds through the admin panel: `processing` → `shipped` (with tracking email) → `delivered` (with delivery email).

---

## 12. Stage 11 — Post-Checkout Account Conversion

For guests, the `ModalManager` on the confirmation page offers account creation:

1. `POST /api/auth/check-email` with the order email
   - Account exists → "Sign in" drawer (`SigninWithOrderDrawer`) which signs in and links the order
   - No account → signup form with password
2. `POST /api/auth/signup-post-checkout` with email, password, order_number:
   - Creates the auth user (no email verification — the order proves identity)
   - Upserts the profile
   - Links `orders.user_id`
   - Saves the shipping address as default
   - Runs tier calculation
3. The customer is logged in; the order appears in `/profile`

Skipping the modal leaves the order fully trackable as a guest.

---

## 13. Order Lifecycle States

### `payment_status`

```
pending → (QR: processing → succeeded)   |   (Stripe: succeeded via webhook)
pending → failed                         (session expired, cancelled)
succeeded → refunded                      (Stripe charge.refunded)
```

### `order_status`

```
pending → confirmed → processing → shipped → delivered
pending → cancelled  (stale cleanup, failed payment, refund, admin action)
```

### State Triggers

| Transition | Trigger |
|---|---|
| pending → confirmed | Stripe webhook (verified amount) or admin QR approval |
| pending → failed | Stripe session expired / payment failed |
| confirmed → processing | Admin action |
| processing → shipped | Admin action (shipping email sent) |
| shipped → delivered | Admin action (delivery email sent) |
| any → cancelled | Refund, stale cleanup before retry, admin cancellation |
| pending → processing (QR) | Customer uploads payment screenshot |

Both statuses are stored per order; the confirmation page and tracking surfaces derive the display state from the combination.

---

## 14. Order Tracking

### Logged-In Customers

`/profile` → Orders tab. `GET /api/orders` returns all their orders with full item details, newest first.

### Guests

**Track Order drawer** (navbar link): `POST /api/orders/track` with order number + email. On match, the order data plus an HMAC access token is returned. The token authenticates all further guest access to that order (`GET /api/orders/[order_number]?token=...`).

The token is `HMAC-SHA256(ORDER_TOKEN_SECRET, order_number + ":" + email)` — it lets guests act on their own order without an account, without exposing other orders.

---

## 15. Edge Cases & Recovery Paths

### Abandoned Stripe Checkout (Back Button)

Returning to `/checkout` triggers silent cleanup: the stored pending order is cancelled (session expired), stock is released, and the bag is refetched. If Stripe reveals the session was actually paid, the customer is redirected to confirmation instead.

### Stripe Cancel URL

`/checkout?cancelled=1&order=...&token=...` cancels the order, restores stock, clears the URL params, and shows a non-destructive notice. The bag is untouched.

### Retry Checkout with a Pending Order

`create-order` itself performs stale cleanup using the guest's `previous_order_number` + `previous_order_token` (token-verified) or the signed-in user's `user_id`, so a retry never double-reserves stock.

### Amount/Currency Mismatch (Stripe)

If the webhook's charged amount differs from the frozen `charge_amount`, the order is NOT confirmed; admin is alerted by email; the customer's payment is manually refunded, which then cancels the order and releases stock.

### Out-of-Stock at Checkout

`INSUFFICIENT_STOCK` returns per-item details (product, variant, available vs. requested). Elite/Gold can still order out-of-stock items — those become special orders flagged `is_special_order`, with an admin alert email.

### Exchange Rate Unavailable

`EXCHANGE_RATE_UNAVAILABLE` (503) — the customer is told to retry; no order is created.

### International Rates Not Verified

With `RATES_VERIFIED = false`, production international checkouts are blocked with `RATES_NOT_VERIFIED`; dev still allows them.

### Items Missing variant_id

If any bag item lacks a `variant_id` (legacy data), the Pay button stays disabled and a warning tells the customer to remove and re-add the item.

---

## 16. Full End-to-End Flow Diagram

```
CUSTOMER LANDS ON SITE
        │
        ▼
CurrencyContext detects local currency (IP → /api/currency)
        │
        ▼
DISCOVER PRODUCT
  Homepage sections / category grid / navbar / recommendations
  (tier-filtered; VIP-exclusives hidden from non-Gold;
   early-access cascade applied)
        │
        ▼
VIEW PDP  /men/product/[slug]
  Color swatch → gallery switches (color_name match)
  Size select → variant stock check
  Elite sees PrivatePricing (10% off)
  Reads accordions; opens size guide if present
        │
        ▼
ADD TO BAG (WishlistButton)
  Guest: localStorage append → drawer opens
  Logged-in: optimistic add → POST /api/wishlist/add → server item
        │
        ▼
REVIEW BAG  /wishlist or drawer
  Adjust qty / variant; see stock; subtotal (member-priced for Elite)
        │
        ▼
CHECKOUT  /checkout
  Silent pending-Stripe cleanup (if any)
  Prefill from saved address (logged-in)
  Fill form (Zod-validated)
  Country + city + items change → debounced POST /api/shipping/quote
  Choose speed (intl: economy/express)
  Total confirmed → [Pay] enabled
        │
        ▼
PLACE ORDER  POST /api/checkout/create-order
  Server: validate → load items (DB-trusted) → stale cleanup →
  stock check → totals (tier discount + shipping) → FX freeze →
  order number DH-YYYY-NNNN → insert order + items →
  Stripe session (intl) or QR order (Nepal) → emails
        │
   ┌────┴────────────────────┐
   ▼                         ▼
NEPAL (QR)              INTERNATIONAL (STRIPE)
   │                         │
PaymentDrawer           Hard redirect to Stripe
auto-opens              Customer pays in local currency
   │                         │
Customer pays           ┌────┴─────┐
via bank QR         success      cancel
   │                    │            │
Uploads            Webhook:      /checkout?cancelled=1
screenshot         verify amt    → cancel order
   │               + currency    → restore stock
processing         → confirm     → "items remain
   │               → decrement   in your bag"
Admin verifies      stock
   │               → emails
   ▼                    │
confirmed               ▼
   └────┬───────────────┘
        ▼
CONFIRMATION PAGE  /order-confirmation/[order_number]
  Status-aware header (pending/processing/succeeded/...)
  Delivery + item details + totals
  Stripe pending: auto-poll 5×3s
  Success: clear bag + sessionStorage
        │
        ▼
GUEST? → ModalManager
  Email exists → SigninWithOrderDrawer (link order)
  No account  → signup-post-checkout
                (create user, link order, save address, tier calc)
        │
        ▼
FULFILMENT (Admin)
  confirmed → processing → shipped → delivered
  Status emails at each step
        │
        ▼
TRACKING
  Logged-in: /profile orders tab
  Guest: Track Order drawer (order# + email → HMAC token)
        │
        ▼
TIER PROGRESSION (after each confirmed order)
  calculate_user_tier → update profiles.tier
  Elite/Gold: 10% discount on future checkouts
  Near-Gold: VIP invitation created
```

---

## Quick Reference

### APIs in the Purchase Flow

| Endpoint | Role |
|---|---|
| `GET /api/currency` | Detect visitor currency for price display |
| `GET /api/checkout/user-data` | Prefill logged-in checkout |
| `POST /api/shipping/quote` | Live economy/express quote preview |
| `POST /api/checkout/create-order` | Create order + payment session |
| `POST /api/checkout/cancel-stripe` | Cancel a pending Stripe order |
| `POST /api/webhooks/stripe` | Confirm/expire/refund Stripe payments |
| `GET /api/orders/[order_number]` | Order detail (token for guests) |
| `POST /api/orders/track` | Guest order tracking lookup |
| `POST /api/auth/check-email` | Signup vs signin decision |
| `POST /api/auth/signup-post-checkout` | Guest → account conversion |
| `POST /api/auth/signin-with-order` | Sign in and link guest order |

### Client-Side Storage Keys

| Key | Storage | Contents |
|---|---|---|
| `wishlist` | localStorage | Guest bag items |
| `dh_currency_info` | sessionStorage | Detected currency + rate |
| `stripe_pending_order` | sessionStorage | `{order_number, token}` for the active Stripe attempt |

### Order Number Format

`DH-YYYY-NNNN` — generated by DB RPC, sequential per year.

---

**End of Document**
