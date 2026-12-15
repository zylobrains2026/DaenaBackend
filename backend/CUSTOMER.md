# Customer System — Complete Documentation

How customers browse, shop, pay, track orders, manage accounts, and progress through the loyalty tier system on Deana Harlandé.

---

## Table of Contents

1. [Customer Types](#1-customer-types)
2. [Authentication & Account Creation](#2-authentication--account-creation)
3. [Browsing & Product Discovery](#3-browsing--product-discovery)
4. [Wishlist — The Shopping Cart](#4-wishlist--the-shopping-cart)
5. [Checkout Flow](#5-checkout-flow)
6. [Payment Methods](#6-payment-methods)
7. [Order Statuses](#7-order-statuses)
8. [Order Tracking](#8-order-tracking)
9. [Post-Checkout Account Conversion](#9-post-checkout-account-conversion)
10. [Customer Profile & Account](#10-customer-profile--account)
11. [Shipping](#11-shipping)
12. [Pricing & Currency](#12-pricing--currency)
13. [Loyalty Tier System](#13-loyalty-tier-system)
14. [Tier Benefits in Detail](#14-tier-benefits-in-detail)
15. [Early Access & Product Gating](#15-early-access--product-gating)
16. [Bespoke & Custom Tailoring](#16-bespoke--custom-tailoring)
17. [VIP Appointments](#17-vip-appointments)
18. [Wishlist Migration on Login](#18-wishlist-migration-on-login)
19. [Email Notifications](#19-email-notifications)
20. [Customer Data Stored](#20-customer-data-stored)
21. [Full End-to-End Flow Diagram](#21-full-end-to-end-flow-diagram)

---

## 1. Customer Types

There are two customer types on the platform:

| Type | Description |
|---|---|
| **Guest** | Shops and checks out without an account. Items are stored in `localStorage`. Can track orders by order number + email. |
| **Registered** | Has a Supabase auth account. Wishlist persisted in DB. Full order history. Tier progression. Saved addresses. |

Both types can place fully functional orders. The site never forces account creation before checkout.

---

## 2. Authentication & Account Creation

### Sign Up / Sign In

Authentication is handled through a **slide-in drawer** (`AuthDrawerSimple`) that appears anywhere on the site. It does not navigate away from the current page.

**Sign up flow:**
1. Customer enters email, name, and password.
2. Supabase Auth creates the user.
3. A `handle_new_user` database trigger automatically creates a matching `profiles` row.
4. Customer is logged in immediately — no email verification required for the standard sign-up path.

**Sign in flow:**
1. Customer enters email and password.
2. Supabase Auth validates credentials and returns a session.
3. `WishlistContext` detects the new session, fetches wishlist from DB, and migrates any `localStorage` items.

### Session Persistence

Sessions are managed by Supabase SSR helpers (`@supabase/ssr`). The session is stored in cookies and available on both server and client. Server components read it via `createServerSupabaseClient()`.

### Password Reset

Standard Supabase password reset via email link. Template: `email-templates/reset-password.html`.

---

## 3. Browsing & Product Discovery

### Storefront Structure

```
/                           → Home (Hero, New Arrivals, Best Sellers, Collection Highlights)
/men/[slug]                 → Category or collection listing page
/men/product/[slug]         → Product detail page (PDP)
/wishlist                   → Full wishlist / cart page
/tiers                      → Public tier benefits page
/bespoke                    → Bespoke tailoring landing
/journal/[slug]             → Editorial articles
```

### Home Page Sections

| Section | Data Source | Tier-Aware |
|---|---|---|
| Hero | Static | No |
| Maison Section | Static copy | No |
| Collection Highlights | `getCollectionHighlights()` | Yes |
| New Arrivals | `getNewArrivals()` | Yes |
| Best Sellers | `getBestSellers()` (3-tier priority) | Yes |

**Best Sellers priority logic:**
1. Products manually flagged `is_best_seller = true`
2. Products with the highest actual sales (`best_sellers_view`)
3. Fallback to newest active products

The homepage uses `export const dynamic = "force-dynamic"` and `revalidate = 0` so each request gets fresh data — this prevents VIP-exclusive products from leaking into a cached response seen by non-VIP visitors.

### Category Pages `/men/[slug]`

Products are fetched server-side, then filtered client-side based on the customer's tier. The slug can be:
- A subcategory (`knitwear`, `sneakers`)
- A collection (`renaissance`, `new-arrivals`, `best-sellers`)
- A category-level page (`all-ready-to-wear`, `all-accessories`)

Products are merged from two sources for collections: `products.subcategory_id` direct matches and `product_collections` table many-to-many links, deduplicated by product ID.

### Product Detail Page `/men/product/[slug]`

Each PDP fetches:
- Full product data (variants, images, material, care instructions)
- Color-matched image gallery
- Size guide (if enabled on the product)
- "Style With" cross-sell (1:1 pairing defined per product)
- Recommendations (via `get_product_recommendations()` DB function)

**Color-matched images:** When a customer selects a color variant, the gallery switches to images tagged with that `color_name`. If no color-specific images exist, all images are shown.

---

## 4. Wishlist — The Shopping Cart

The wishlist doubles as the shopping cart. There is no separate cart. When a customer adds an item to the wishlist, those items become what they check out with.

### Guest Customers

- Items stored in `localStorage` under key `wishlist`.
- Items passed in the checkout request body.
- Server **always re-fetches prices from the DB** — client-supplied prices are ignored.

### Logged-In Customers

- Items stored in the `wishlist_items` DB table.
- Server fetches items directly from the DB at checkout — the request body items list is not used.
- Full variant data (stock, color, size, weight) is fetched alongside each wishlist item.

### Wishlist Operations

| Action | Guest | Logged-In |
|---|---|---|
| Add item | `localStorage` | `POST /api/wishlist/add` |
| Remove item | `localStorage` | `DELETE /api/wishlist/remove` |
| Update quantity | `localStorage` | `PATCH /api/wishlist/quantity` |
| Change variant (size/color) | Not supported | `PATCH /api/wishlist/variant` |
| Attach tailoring measurements | Not supported | `PUT /api/wishlist/measurements` |

### Duplicate Detection

Before adding, `WishlistContext` checks:
1. Same `variant_id` already in wishlist → open drawer silently, no duplicate added.
2. Same `product_id` with no variant → open drawer silently.
3. `ALREADY_IN_WISHLIST` from API → open drawer silently.

### Optimistic Updates

All mutations use optimistic UI: the item is immediately added/removed/updated in local state. If the API call fails, the state rolls back to its previous value.

### Wishlist Drawer

A slide-in drawer (`WishlistDrawer`) opens automatically when an item is added. It shows all items with quantity controls, variant info, and subtotal. Proceeding from the drawer goes to `/checkout`.

---

## 5. Checkout Flow

**Route:** `POST /api/checkout/create-order`

### Step-by-Step

```
Customer clicks "Checkout"
        │
        ▼
CheckoutForm renders
  - Shipping address fields
  - Country selection (from COUNTRIES list)
  - Shipping speed selection (Economy / Express for international)
  - Customer notes (optional)
  - Order summary sidebar showing items + calculated shipping
        │
        ▼
Customer submits form → POST /api/checkout/create-order
        │
        ▼
Server: 1. Validate & parse request (Zod schema)
        2. Normalize + validate destination country
        3. Determine payment path (NPR → QR, other → Stripe)
        4. Authenticate: signed-in or guest?
        5. Fetch items:
           - Signed-in: fetch from wishlist_items DB
           - Guest: re-fetch all prices/names from DB by variant_id (never trust client)
        6. Stale Stripe session cleanup (expire any open pending sessions)
        7. Stock validation per item (with Elite/Gold "always available" logic)
        8. Calculate subtotal, tier discount (10% for Elite/Gold), shipping
        9. FX rate freeze (Stripe only)
       10. Generate order number (DH-YYYY-NNNN)
       11. Check for special order items (out-of-stock items ordered by Elite/Gold)
       12. Insert order + order_items into DB
       13. Create Stripe Checkout Session OR mark as manual_qr
       14. Clear wishlist (signed-in users)
       15. Return { order_number, payment_provider, stripe_url OR order_token }
        │
        ▼
Client:
  - Stripe → redirect to Stripe Checkout
  - QR → show payment drawer for QR upload
```

### Server-Side Price Validation (Guest Security)

For guest checkouts, the server fetches the full product and variant record from DB using only the `variant_id` from the request. It rebuilds:
- Product name
- Price (`base_price` from `products`)
- Color, size (from `product_variants`)
- Weight (from variant or product fallback)

The client-submitted `price`, `name`, `color`, and `size` fields are completely ignored.

### Stale Session Cleanup

Before creating a new Stripe order, the server finds any existing `pending` Stripe orders from the same customer (matched by `user_id` for signed-in users, or by `order_number` + verified HMAC token for guests). Each stale order's Stripe session is expired and the order is cancelled. This ensures one active checkout at a time.

### Stock Validation Rules

| Customer Tier | Behaviour |
|---|---|
| Regular, Loyal, Guest | Must have `stock_quantity > 0` to purchase |
| Elite (premium), Gold (vip) | Can purchase even when `stock_quantity = 0` (special order) |

When a Elite/Gold customer orders an out-of-stock item:
- The order is flagged `is_special_order = true`
- Admin receives a special order alert email

---

## 6. Payment Methods

### Nepal Customers (NPR)

Payment method: **Manual QR**

After order creation:
1. A `PaymentDrawer` slides in showing a QR code for bank transfer.
2. Customer transfers the NPR amount.
3. Customer uploads a screenshot of the payment confirmation.
4. Admin reviews and manually confirms the order.
5. Order status moves from `pending` → `confirmed`.

### International Customers (Stripe)

Payment method: **Stripe Checkout**

After order creation:
1. Customer is redirected to a hosted Stripe Checkout page.
2. The charge is in the customer's local currency (not NPR).
3. 14 supported currencies: USD, EUR, GBP, AUD, CAD, SGD, AED, CHF, JPY, HKD, NZD, SEK, NOK, DKK.
4. Any other detected currency falls back to USD.
5. The FX rate is frozen at order creation — the customer always pays the amount shown.
6. Stripe Checkout session expires in 31 minutes.

### Stripe Webhook Lifecycle

| Stripe Event | Action |
|---|---|
| `checkout.session.completed` | Verify charge amount/currency match, confirm order, decrement stock, send emails |
| `checkout.session.expired` | Mark order `payment_status: failed`, release reserved stock |
| `charge.refunded` | Mark order cancelled, release stock |
| `payment_intent.payment_failed` | Mark order failed |

**Amount/currency mismatch guard:** If the actual Stripe charge doesn't exactly match what the order was created with (`charge_amount` + `charge_currency`), the order is not confirmed. Admin receives an alert. The order stays pending for manual review.

---

## 7. Order Statuses

### `order_status`

| Status | Meaning |
|---|---|
| `pending` | Order placed, payment not yet confirmed |
| `confirmed` | Payment confirmed (Stripe webhook or admin QR approval) |
| `processing` | Being prepared for shipment |
| `shipped` | Dispatched — tracking info available |
| `delivered` | Delivered to customer |
| `cancelled` | Cancelled (payment failed, refunded, or admin action) |

### `payment_status`

| Status | Meaning |
|---|---|
| `pending` | Awaiting payment |
| `processing` | Payment in transit (rare) |
| `succeeded` | Payment confirmed |
| `failed` | Payment failed or session expired |
| `refunded` | Fully refunded via Stripe |

---

## 8. Order Tracking

### Logged-In Customers

Visible at `/profile` → Orders tab.

`GET /api/orders` returns all orders for the authenticated user, ordered newest first. Each order includes full item details with product images, variant info, and current statuses.

### Guest Customers

Guests track via a **Track Order drawer** accessible from the navbar.

`POST /api/orders/track`
- Input: `order_number` (e.g. `DH-2026-0042`) + `email`
- Server matches both fields; returns order data + an HMAC access token
- The token is stored in `sessionStorage` and used for subsequent guest actions (like cancelling a Stripe session)

The token is generated with:
```
HMAC-SHA256(ORDER_TOKEN_SECRET, order_number + ":" + email)
```

This allows guests to perform authorized operations on their own order without an account, without exposing raw DB access.

### Order Detail Page

`/order-confirmation/[order_number]` — shown after checkout. For signed-in users, fetched directly. For guests, the order token is passed as a query parameter.

---

## 9. Post-Checkout Account Conversion

After a successful checkout, guests see a modal prompting them to create an account.

**Flow:**
1. Modal checks `POST /api/auth/check-email` with the checkout email.
   - If the email already has an account → show "Sign In" prompt instead.
   - If no account → show "Create Account" form.
2. Customer sets a password.
3. `POST /api/auth/signup-post-checkout`:
   - Creates Supabase auth user with `email_confirm: true` (no verification email needed — they just placed an order, identity is confirmed).
   - Creates or updates the `profiles` row.
   - Links the guest order (`orders.user_id = new_user_id`).
   - Saves the checkout shipping address as the default address.
   - Runs `calculate_user_tier()` to assign the correct starting tier based on the order total.
4. Customer is immediately logged in. The order now appears in their order history.

If the customer skips account creation, the order remains as a guest order and is fully trackable by order number + email.

---

## 10. Customer Profile & Account

**Page:** `/profile`

### Profile Sections

| Section | Data |
|---|---|
| **Account Info** | Name, email, phone — editable via `PUT /api/profile` |
| **Password** | Change password via `POST /api/profile/password` |
| **Orders** | Full order history with statuses and item images |
| **Addresses** | Saved shipping addresses — one marked as default |
| **Measurements** | Body measurements for tailoring (chest, waist, hips, etc.) — stored in `profiles.measurements` JSONB |
| **Tier Status** | Current tier, spend stats, progress toward next tier |
| **Bespoke Orders** | Custom tailoring order history |

### Saved Addresses

Customers can save multiple addresses. One is marked `is_default = true`. The default address auto-populates the checkout shipping form.

API: `GET/POST /api/profile/address`

### Body Measurements

For tailoring orders, customers can save body measurements to their profile. These pre-fill the tailoring drawer at checkout.

API: `GET/PUT /api/profile/measurements`

---

## 11. Shipping

### Nepal (Domestic)

| Customer | City | Cost |
|---|---|---|
| Regular / Loyal / Guest | Kathmandu, Bhaktapur, Lalitpur | NPR 100 |
| Regular / Loyal / Guest | Outside Kathmandu Valley | NPR 200 |
| Elite (premium) / Gold (vip) | Anywhere in Nepal | Free |

Speed is always `standard` for domestic orders. Express is not offered domestically.

Delivery estimate: 5 days.

### International

**Currently blocked in production** — `RATES_VERIFIED = false` gates international checkout until carrier rates are finalized.

When enabled, rates are zone-based:

| Zone | Economy (NPR/kg) | Express (NPR/kg) |
|---|---|---|
| South Asia | 3,000 | 6,000 |
| Asia Pacific | 4,000 | 8,000 |
| Middle East | 4,500 | 9,000 |
| Europe | 5,000 | 10,000 |
| North America | 5,500 | 11,000 |
| Oceania | 5,700 | 11,400 |
| Latin America | 6,300 | 12,600 |
| Africa | 6,500 | 13,000 |

**Billable weight** = `ceil((items weight + 400g packaging) / 500) * 500 g`, minimum 500g.

**Gold (VIP) international shipping:**
- Economy: free
- Express: pays only the Express surcharge (= economy rate, since express = 2× economy)

**Elite (premium), Loyal, Regular, Guest:** Pay full rate for chosen speed.

### Blocked Countries

Some countries are blocked from shipping entirely (`isBlockedCountry()` check). Attempting to checkout to a blocked country returns `BLOCKED_COUNTRY` error.

---

## 12. Pricing & Currency

All prices are stored in **NPR (Nepalese Rupee)**. The site converts to the visitor's local currency for display only.

### How Prices Display

1. On page load, `CurrencyContext` calls `GET /api/currency`.
2. The server geolocates the visitor's IP and returns their local currency + live exchange rate.
3. Result is cached in `sessionStorage` for the browser session.
4. `formatPrice(nprAmount)` in every component multiplies NPR by the rate and formats with `Intl.NumberFormat`.

```
Visitor from Nepal → "Rs. 12,000"
Visitor from USA   → "$90.24"
Visitor from UK    → "£71.52"
Visitor from India → "₹1,002.00"
```

### What Customers Actually Pay

| Customer Location | Payment Currency | Amount |
|---|---|---|
| Nepal | NPR | Exact NPR total (displayed price) |
| International | Local currency (or USD fallback) | Converted at frozen FX rate |

The FX rate for international orders is frozen at the moment the checkout session is created. The customer pays exactly what was shown — rate drift during the 31-minute checkout window does not affect the charge.

---

## 13. Loyalty Tier System

Every registered customer has a tier. Tier is calculated automatically after each confirmed order by the `calculate_user_tier()` DB function.

### Tier Thresholds

| Tier | Display Name | Requirements | Spend Type |
|---|---|---|---|
| `regular` | Regular | 0–1 purchases OR < USD 10,000 | Lifetime |
| `loyal` | Loyal | 2–3 purchases AND ≥ USD 10,000 | Lifetime |
| `premium` | Elite | 6–10 purchases AND USD 70,000–100,000 | Annual |
| `vip` | Gold | ≥ 20 purchases AND ≥ USD 300,000 | Annual — **Invite Only** |

**Gold is invite-only.** Even if a customer meets the spend and purchase thresholds, they receive an invitation that they must accept. Admin can also manually invite any customer regardless of thresholds.

### How Tier is Calculated

After every successful order:
1. `calculate_user_tier(user_id)` DB function runs.
2. It aggregates `lifetime_purchases`, `lifetime_spend`, `annual_purchases`, and `annual_spend` from confirmed orders on the user's account.
3. The tier field on `profiles` is updated.
4. For customers nearing Gold criteria, `POST /api/vip/check-eligibility` runs automatically — if eligible, a `vip_invitations` row is created.

### Tier Downgrade

Tiers can go down. If a customer's annual spend drops below the Elite or Gold threshold (at their tier anniversary), a `tier_warnings` record is created and a warning email is sent. If they don't restore their spend before the next review, the tier is lowered.

### Viewing Tier Status

Customers see their current tier, lifetime spend, annual spend, and progress toward the next tier on the `/profile` page. The public `/tiers` page shows all tier benefits without requiring a login.

---

## 14. Tier Benefits in Detail

### Regular

- Standard pricing
- Access to all public products
- Email support

### Loyal

- 24-hour early access to new product drops and restocks
- Private restock alerts
- Exclusive mailing list
- Priority email support

### Elite (premium)

Everything in Loyal, plus:
- 48-hour early access to new drops
- **10% member discount** on all orders (applied automatically at checkout)
- Reserved limited-edition pieces (access to `is_vip_exclusive = false` premium-reserved inventory)
- **Free tailoring & alterations** on all orders
- Free domestic shipping (Nepal)
- Dedicated support line

### Gold (vip)

Everything in Elite, plus:
- Pre-drop access (before all other tiers)
- Exclusive Gold-only pieces (`is_vip_exclusive = true` products)
- Private shopping appointments
- Priority sizing & made-to-order access
- Personal stylist access
- Private event invitations
- Complimentary gift wrapping
- Free international economy shipping

### Discount Mechanics

The 10% discount for Elite and Gold is applied server-side in `create-order`:

```ts
const isMember = userTier === 'premium' || userTier === 'vip';
const subtotal = isMember
  ? Math.round(regularSubtotal * 0.9)
  : regularSubtotal;
const appliedTierDiscount = regularSubtotal - subtotal;
```

The discount amount is stored on the order as `applied_tier_discount` in NPR. Guests and Regular/Loyal customers receive no discount.

---

## 15. Early Access & Product Gating

Products can be restricted to certain tiers before their public launch date.

### Product Fields

| Field | Type | Purpose |
|---|---|---|
| `early_access_tier` | `text` | Minimum tier to see/buy this product early |
| `early_access_start_date` | `timestamptz` | When the early access window opens |
| `early_access_end_date` | `timestamptz` | When early access ends and product goes public |
| `is_vip_exclusive` | `boolean` | Product visible/purchasable only by Gold (VIP) customers — permanently |

### Filtering Logic

On homepage and category pages, products are filtered by the server against the user's tier before rendering. A product set to `early_access_tier = 'loyal'` will not appear for a `regular` customer during the early access window.

The homepage uses `force-dynamic` rendering to prevent any tier-filtered response from being served from a Next.js cache to a customer of a different tier.

### Early Access Windows

| Tier | Early Access Hours Before Public |
|---|---|
| Regular | 0 (public launch only) |
| Loyal | 24 hours before public |
| Elite | 48 hours before public |
| Gold | Before everyone (pre-drop) |

---

## 16. Bespoke & Custom Tailoring

### Bespoke Inquiry

Non-binding contact form at `/bespoke`. Submits name, phone, preferred date, and purpose to `bespoke_inquiries` table. Admin reviews and follows up.

### Custom Tailoring on Standard Products

Any product can support custom tailoring measurements at checkout.

**Flow:**
1. On the PDP, a **Tailoring Section** shows measurement fields.
2. Customer enters measurements (or selects from their saved profile measurements).
3. Measurements are saved to `wishlist_items.custom_measurements` (JSONB).
4. At checkout, the server detects items with `custom_measurements`, sets `is_custom_tailoring = true` on the order, and aggregates all measurement sets into `orders.custom_measurements`.
5. The order is flagged for special handling.

For Elite and Gold customers, tailoring is free — no surcharge is added.

### Bespoke Orders (Full Custom)

Full bespoke orders (garments built from scratch) are managed separately in `bespoke_orders` table. These are created and tracked through the admin panel after the initial inquiry.

---

## 17. VIP Appointments

Gold (VIP) customers can book private shopping appointments at the Signature House in Jhamsikhel.

**Booking:** A slide-in `VIPAppointmentDrawer` on the PDP or profile page.

`POST /api/appointments`

Appointment data stored in `vip_appointments` table with:
- Customer ID
- Preferred date/time
- Purpose / notes
- Status (`pending`, `confirmed`, `completed`, `cancelled`)

Both the customer and admin receive confirmation emails on booking.

---

## 18. Wishlist Migration on Login

When a guest logs in, any items they added to their wishlist as a guest are automatically migrated to their DB wishlist.

**Migration steps (run inside `WishlistProvider`):**
1. After auth state changes to a logged-in user, `migrateLocalStorageToDatabase()` runs.
2. For each item in `localStorage["wishlist"]` that has a `variant_id` and `product_id`, it calls `POST /api/wishlist/add`.
3. After all items are migrated, `localStorage["wishlist"]` is deleted.
4. The wishlist is re-fetched from the DB to show the merged result.

Duplicate detection on the server prevents the same variant from being added twice if the customer already had it in their DB wishlist before the migration.

---

## 19. Email Notifications

Customers receive emails via **Resend** at key lifecycle events.

| Trigger | Email Sent |
|---|---|
| Order placed (Stripe, payment confirmed) | Order confirmation (tier-aware template) |
| Order placed (QR, pending) | Order confirmation with payment instructions |
| Order shipped | Shipping update with tracking info |
| Order delivered | Delivery confirmation |
| Order cancelled / refunded | Cancellation notice |
| VIP invitation available | Gold invitation email (TODO: not yet implemented) |
| Tier downgrade warning | Tier warning email |
| Appointment booked | Appointment confirmation |
| Waitlist signup | Waitlist confirmation |

### Tier-Aware Order Confirmation Emails

The order confirmation email template varies by customer tier. Each tier gets a different subject line and body copy that acknowledges their membership status.

Separate templates: `order-confirmation-regular.html`, `order-confirmation-loyal.html`, `order-confirmation-premium.html` (Elite), `order-confirmation-vip.html` (Gold).

### Currency in Emails

- **NPR (QR) orders:** All amounts shown in NPR. `"Total: Rs. 12,000"`
- **Stripe orders:** All amounts shown in the charge currency using the frozen FX rate. `"Total: $90.24 USD"`

The email never mixes currencies. Each line item is independently converted to the charge currency minor units, then formatted for display.

---

## 20. Customer Data Stored

### `profiles` table

| Column | Description |
|---|---|
| `id` | UUID, matches `auth.users.id` |
| `email` | Customer email |
| `full_name` | Display name |
| `phone` | Phone number |
| `role` | `customer` or `admin` |
| `tier` | `regular`, `loyal`, `premium`, `vip` |
| `tier_updated_at` | Last tier change timestamp |
| `is_vip_invited` | Whether a Gold invitation has been sent |
| `measurements` | JSONB body measurements for tailoring |
| `lifetime_purchases` | Total confirmed order count |
| `lifetime_spend` | Total confirmed spend in USD equivalent |
| `annual_purchases` | Purchases in the current 12-month window |
| `annual_spend` | Spend in the current 12-month window |

### `addresses` table

Stores multiple shipping addresses per user. `is_default` flags the auto-fill address.

### `orders` table (customer-visible fields)

| Column | Description |
|---|---|
| `order_number` | `DH-YYYY-NNNN` format |
| `email` | Used for guest access control |
| `shipping_address` | Full address JSONB |
| `subtotal` | In NPR |
| `shipping_cost` | In NPR |
| `total` | In NPR |
| `applied_tier_discount` | Discount in NPR (0 for Regular/Loyal/Guest) |
| `currency` | Always `NPR` |
| `charge_currency` | Actual Stripe currency (null for QR orders) |
| `charge_amount` | Stripe minor units (null for QR orders) |
| `fx_rate` | FX rate frozen at checkout (null for QR) |
| `payment_provider` | `stripe` or `manual_qr` |
| `payment_status` | `pending`, `succeeded`, `failed`, `refunded` |
| `order_status` | `pending` → `confirmed` → `processing` → `shipped` → `delivered` |
| `is_custom_tailoring` | Whether any item had custom measurements |
| `is_special_order` | Whether any item was out-of-stock (Elite/Gold only) |
| `customer_notes` | Free text notes from customer |

---

## 21. Full End-to-End Flow Diagram

```
VISITOR ARRIVES AT DEANAHARLANDE.COM
           │
           ▼
CurrencyContext: Detect IP currency → cache in sessionStorage
           │
           ▼
Browses homepage / category pages
  Products displayed with prices in local currency (formatPrice)
  Tier-aware filtering: VIP-exclusive products hidden from non-VIP
           │
           ▼
Visits Product Detail Page /men/product/[slug]
  Selects color → gallery switches to color-matched images
  Selects size (if applicable)
  Optionally adds custom tailoring measurements
  Clicks "Add to Wishlist" → WishlistDrawer slides in
           │
           ▼
WishlistDrawer open
  Shows all items, quantities, subtotal in local currency
  Can update quantity, change variant (logged-in), remove items
  Clicks "Checkout"
           │
           ▼
/checkout
  CheckoutForm: Fill shipping address, notes
  Select country → system auto-detects domestic vs international
  International: Select Economy or Express speed
  Order Summary sidebar shows items + shipping cost (live calculated)
           │
           ▼
Submits checkout → POST /api/checkout/create-order
  Server validates everything, calculates totals, freezes FX (Stripe)
           │
    ┌──────┴──────┐
    │             │
  Nepal         International
  (NPR)         (Stripe)
    │             │
    ▼             ▼
PaymentDrawer  Redirect to Stripe Checkout
(QR code)      Customer pays in local currency
Customer pays  Stripe fires webhook
uploads proof  checkout.session.completed
    │             │
    ▼             ▼
Admin confirms   Webhook verifies charge amount/currency
payment          Stock decremented by DB trigger
    │             │
    └──────┬──────┘
           │
           ▼
Order status → confirmed
Customer receives order confirmation email (tier-aware template)
Admin receives order notification email
           │
           ▼
/order-confirmation/[order_number]
  Shows full order summary
  Guest: prompted to create account (post-checkout conversion)
  Creating account: links order, saves address, calculates tier
           │
           ▼
Admin updates status: processing → shipped → delivered
Customer receives email at each status change
           │
           ▼
Customer in /profile:
  Views order history
  Sees current tier + spend progress
  Manages addresses + measurements
           │
           ▼
Tier auto-calculated after each confirmed order
  Regular → Loyal  : 2 purchases AND $10K+ lifetime spend
  Loyal → Elite    : 6 purchases AND $70K+ annual spend
  Elite → Gold     : Invite required (20 purchases + $300K annual)
           │
           ▼
Elite/Gold benefits activate immediately:
  - 10% discount applied at next checkout server-side
  - Early access products visible on category pages
  - Gold-only products visible on homepage + category pages
  - Free domestic shipping calculated in create-order
  - Free international economy shipping calculated in create-order
```

---

## Quick Reference

### Customer Paths

```
Guest           → Browse → Add to localStorage wishlist → Checkout → QR or Stripe → Track by order# + email
Registered      → Browse → Add to DB wishlist → Checkout → QR or Stripe → View in /profile
Guest + Convert → Checkout → Confirm → Create account → Order linked → Full profile access
```

### Checkout Item Source

```
Signed-in user → DB wishlist_items (server fetches directly)
Guest          → Request body variant_ids (server rebuilds from DB)
```

### Tier Discount Application

```
Regular / Loyal / Guest → 0% discount
Elite (premium)         → 10% off subtotal (server-side, automatic)
Gold (vip)              → 10% off subtotal (server-side, automatic)
```

### Payment Provider Selection

```
currency === 'NPR'  → manual_qr  (Nepal customers)
currency !== 'NPR'  → stripe     (International customers)
```

### Order Number Format

```
DH-2026-0042
 │   │    └── Sequential number, zero-padded to 4 digits
 │   └────── Year
 └────────── Brand prefix
```

### Guest Order Token

```
HMAC-SHA256(ORDER_TOKEN_SECRET, orderNumber + ":" + email)
Stored in sessionStorage by the client
Sent in stale-cleanup and order-access requests to authenticate guests
```

---

**End of Document**
