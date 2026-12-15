# In-Store Sale — Complete Documentation

This document covers how physical (walk-in) sales are recorded in the system: the admin UI flow, the backend API, customer account handling, stock management, pricing, emails, and how in-store orders appear in analytics.

---

## Table of Contents

1. [Overview](#1-overview)
2. [How It Differs from Online Orders](#2-how-it-differs-from-online-orders)
3. [Admin UI — Navigation](#3-admin-ui--navigation)
4. [4-Step Form Flow](#4-4-step-form-flow)
   - [Step 1 — Customer Lookup](#step-1--customer-lookup)
   - [Step 2 — Product Selection](#step-2--product-selection)
   - [Step 3 — Order Details](#step-3--order-details)
   - [Step 4 — Review & Submit](#step-4--review--submit)
5. [Backend API — POST /api/admin/orders/manual](#5-backend-api--post-apiadminordersmanual)
6. [Customer Account Handling](#6-customer-account-handling)
7. [Pricing & Discount Logic](#7-pricing--discount-logic)
8. [Stock Deduction](#8-stock-deduction)
9. [Order Record — What Gets Stored](#9-order-record--what-gets-stored)
10. [Email Notifications](#10-email-notifications)
11. [Tier Recalculation After Sale](#11-tier-recalculation-after-sale)
12. [Analytics & Revenue Tracking](#12-analytics--revenue-tracking)
13. [Backdating Orders](#13-backdating-orders)
14. [Database Columns Specific to In-Store](#14-database-columns-specific-to-in-store)
15. [Validation & Error Reference](#15-validation--error-reference)

---

## 1. Overview

The in-store sale feature lets an admin record a physical walk-in purchase into the same `orders` database that powers online sales. This means:

- In-store revenue counts toward the customer's tier spend (and can trigger tier upgrades).
- Stock is decremented exactly the same way as online orders.
- The customer receives an order confirmation email.
- All in-store orders appear in the admin orders list alongside online orders.
- Revenue is tracked separately as `inStoreRevenue` in dashboard analytics.

**Location:** `src/app/admin/orders/manual/page.tsx`  
**Admin sidebar link:** Orders → In-Store Sale  
**API endpoint:** `POST /api/admin/orders/manual`

---

## 2. How It Differs from Online Orders

| Aspect | Online Order | In-Store Order |
|---|---|---|
| Created by | Customer on website | Admin in admin panel |
| Payment flow | Stripe or QR screenshot | Cash / Card / Bank Transfer / Other |
| Payment status at creation | `pending` | `succeeded` immediately |
| Order status at creation | `pending` | `delivered` immediately |
| Shipping cost | Calculated per weight/country | Always `0` |
| Shipping address | Customer's delivery address | Empty `{}` object |
| `order_source` | `online` | `in_store` |
| `payment_provider` | `stripe` or `manual_qr` | `in_store` |
| Stock reservation step | `reserve_order_stock()` called after Stripe session | `reserve_order_stock()` called immediately after order insert |
| Webhook processing | Required for Stripe | Not applicable |
| Tier discount | Applied automatically | Not applied — uses in-store discount instead |
| In-store discount | Not applicable | 0–100% custom percentage |
| `completed_at` | Set when delivered | Set to `order_date` immediately |

---

## 3. Admin UI — Navigation

The in-store sale form is accessible from two places in the admin panel:

**Desktop sidebar** (`src/components/admin/AdminSidebar.tsx`):
```
Orders  ──────────────── /admin/orders
  └─ In-Store Sale ───── /admin/orders/manual   (Store icon)
```

**Mobile nav** (`src/components/admin/AdminMobileNav.tsx`):
Same nested structure, same route.

The page is server-side rendered with an admin auth check — non-admins are redirected before the form component even loads.

---

## 4. 4-Step Form Flow

The form is orchestrated by `ManualOrderForm` (`src/components/admin/manual-order/ManualOrderForm.tsx`). It manages global state across four steps, allowing navigation back to any previous step without losing data. All step state is held in a single `OrderFormState` object:

```typescript
interface OrderFormState {
  currentStep: 1 | 2 | 3 | 4 | 'success';
  customer: CustomerData | null;
  items: OrderItem[];
  details: OrderDetailsData | null;
  orderResult?: { order_id: string; order_number: string; total: number };
}
```

A `StepIndicator` component shows the current progress at the top of the form.

---

### Step 1 — Customer Lookup

**Component:** `src/components/admin/manual-order/CustomerLookup.tsx`

The admin enters the customer's email address. The form hits `GET /api/admin/customers?email=…` to look them up in the `profiles` table.

**Two outcomes:**

#### Existing Customer
- A green ✓ card appears showing: email, tier badge, lifetime spend, full name.
- No password required.
- Admin clicks "Continue to Products".

#### New Customer
- A blue card appears with a "New Customer" label.
- Admin must provide an **initial password** for the new account.
- The password is passed to the backend where it is used to create a Supabase auth user.
- The customer receives a welcome email explaining how to log in and change their password.

The `CustomerData` type passed forward:
```typescript
interface CustomerData {
  email: string;
  isNew: boolean;
  password?: string;        // only for new customers
  profile?: {
    id: string;
    email: string;
    tier: string;
    lifetime_spend: number;
    full_name?: string;
  };
}
```

---

### Step 2 — Product Selection

**Component:** `src/components/admin/manual-order/ProductSelector.tsx`

Admin searches for products by name. The search hits `GET /api/admin/products?search=…&include_variants=true&limit=10` with a 300ms debounce.

**Selection flow:**
1. Search results show up to 10 products with thumbnail, name, base price, and variant count.
2. Click a product → size buttons appear (one per unique size in that product's variants).
3. Out-of-stock sizes are shown as disabled with "(Out)" label.
4. Select a size → color buttons appear, filtered to that size.
5. Select a color → quantity controls appear with stock available shown.
6. Click "Add to Order" → item is added to the running list.

**Duplicate variant handling:** If the same `variant_id` is added again, quantities are summed rather than creating a duplicate row.

**Cart display:** All added items are shown below with product name, variant details, quantity × price, and a remove button. Running subtotal is shown at top right.

The `OrderItem` type:
```typescript
interface OrderItem {
  product_id: string;
  variant_id: string;
  product_name: string;
  variant_details: string;      // e.g. "M / Navy"
  quantity: number;
  unit_price: number;           // base_price from DB
  stock_available: number;      // from variant.stock_quantity
}
```

**Price used:** The variant's `price` field if set, otherwise `product.base_price`. Prices are shown in NPR only — in-store orders are always NPR.

---

### Step 3 — Order Details

**Component:** `src/components/admin/manual-order/OrderDetails.tsx`

Three inputs:

| Field | Options | Default |
|---|---|---|
| Payment Method | Cash, Card, Bank Transfer, Other | Cash |
| Discount | 0%, 5%, 10%, 15%, 20% | 0% |
| Order Date | Date picker (max = today) | Today's date |
| Notes | Free text (optional) | Empty |

**Backdating:** The date picker has `max={today}` — admins can set any past date to record historical sales. The `order_date` becomes both `created_at` and `completed_at` on the order record.

The `OrderDetailsData` type:
```typescript
interface OrderDetailsData {
  payment_method: 'cash' | 'card' | 'bank_transfer' | 'other';
  order_date: string;             // ISO 8601
  notes?: string;
  discount_percentage?: number;   // 0-20
}
```

---

### Step 4 — Review & Submit

**Component:** `src/components/admin/manual-order/OrderSummary.tsx`

A full summary card shows:
- Customer email, tier, lifetime spend (or "New Customer" badge)
- Every item with product name, variant, quantity, unit price, line total
- Payment method and order date
- Notes (if any)
- Pricing breakdown: subtotal → discount line → total
- Email notification preview: lists both recipient addresses

**Email correction for new customers:** A pencil icon on the customer section lets admin fix a typo in the email before submitting. Clicking saves triggers a re-lookup to check if the corrected email already exists, and updates `CustomerData` state accordingly.

**On "Create Order":** Calls `POST /api/admin/orders/manual`. On success, navigates to the `success` step showing order number, total, and buttons for "Create Another Sale" and "View Order".

---

## 5. Backend API — POST /api/admin/orders/manual

**File:** `src/app/api/admin/orders/manual/route.ts`

### Request schema (Zod validated)

```typescript
{
  email: string;                    // customer email
  password?: string;                // required only for new customers
  items: Array<{
    product_id: string;             // UUID
    variant_id: string;             // UUID
    quantity: number;               // 1–100
    unit_price: number;             // positive decimal
  }>;
  payment_method: 'cash' | 'card' | 'bank_transfer' | 'other';
  order_date: string;               // ISO 8601 datetime
  notes?: string;
  discount_percentage?: number;     // 0–100
}
```

### Processing steps (in order)

```
1. Admin auth check
2. Zod validation of request body
3. Stock validation — all variants must exist and have sufficient stock
4. Customer lookup (or creation)
5. Calculate order totals
6. Generate order number (via generate_order_number() RPC)
7. Insert order record (service role, bypasses RLS)
8. Insert order_items rows
9. reserve_order_stock(order_id) — deduct stock from product_variants
10. Recalculate customer tier
11. Send emails (non-blocking, failures logged but do not fail the request)
12. Return success response
```

### Success response

```json
{
  "success": true,
  "data": {
    "order_id": "<uuid>",
    "order_number": "DH-XXXXXXX",
    "customer_email": "customer@example.com",
    "is_new_customer": false,
    "total": 15000,
    "tier_after": "loyal"
  }
}
```

---

## 6. Customer Account Handling

### Existing customer

Looked up via `profiles` table by email (case-insensitive). No auth changes are made. The existing `user_id` is attached to the order.

### New customer

If no profile exists for the email, the backend creates a full Supabase auth account:

```typescript
await supabaseService.auth.admin.createUser({
  email: email.toLowerCase(),
  password,
  email_confirm: true,          // skip email verification
  user_metadata: {
    email: email.toLowerCase(),
    created_via: 'in_store_purchase',
  },
});
```

Key notes:
- `email_confirm: true` skips the verification email — the account is immediately active.
- A 500ms wait follows before reading the profile, allowing the DB trigger that auto-creates `profiles` rows to complete.
- If the profile row is not found after the wait, the auth user is **deleted** (rollback) and a 500 error is returned.
- The `created_via: 'in_store_purchase'` metadata is stored in the auth user's metadata for audit purposes.

---

## 7. Pricing & Discount Logic

In-store orders use a **flat percentage discount** set by the admin, not the automatic tier-based pricing used online.

```typescript
const subtotal = items.reduce(
  (sum, item) => sum + item.unit_price * item.quantity, 0
);

const discountAmount = discount_percentage
  ? (subtotal * discount_percentage) / 100
  : 0;

const total = subtotal - discountAmount;
// shipping is always 0 for in-store
```

The result is stored on the order as:
- `subtotal` — sum of all line totals before discount
- `in_store_discount_percentage` — the percentage value (e.g. `10`)
- `in_store_discount_amount` — the calculated NPR amount (e.g. `1500`)
- `total` — final amount after discount
- `applied_tier_discount` — always `0` for in-store (tier discounts are online-only)
- `shipping_cost` — always `0`

---

## 8. Stock Deduction

Stock deduction uses the same `reserve_order_stock()` function as online orders. This is called immediately after the order items are inserted:

```typescript
await supabaseService.rpc('reserve_order_stock', {
  p_order_id: order.id,
});
```

This atomically subtracts `quantity` from `stock_quantity` for each variant and writes `reason = 'reserve'` entries in `inventory_movements`.

Since the order is immediately set to `delivered` and `payment_status = 'succeeded'`, the stock is permanently consumed — no release will ever happen (the release trigger only fires on `order_status = 'cancelled'`).

If `reserve_order_stock()` fails (e.g. a race condition where stock was depleted between validation and reservation), the error is **logged but does not fail the request**. The order is created with a note in the console. This is a known non-fatal case — the stock validation earlier in the request reduces but does not eliminate the race window.

---

## 9. Order Record — What Gets Stored

```typescript
{
  order_number:               'DH-XXXXXXX',
  user_id:                    '<customer-uuid>',
  email:                      'customer@example.com',
  order_source:               'in_store',
  payment_provider:           'in_store',
  order_status:               'delivered',
  payment_status:             'succeeded',
  payment_method:             'cash',           // or card/bank_transfer/other
  subtotal:                   15000,
  shipping_cost:              0,
  total:                      13500,
  currency:                   'NPR',
  applied_tier_discount:      0,
  in_store_discount_percentage: 10,
  in_store_discount_amount:   1500,
  is_custom_tailoring:        false,
  is_special_order:           false,
  admin_notes:                'Notes from admin',   // or null
  shipping_address:           {},               // empty — no shipping
  created_at:                 '<order_date>',   // backdatable
  completed_at:               '<order_date>',   // same as created_at
}
```

Order items:
```typescript
{
  order_id:         '<order-uuid>',
  product_id:       '<product-uuid>',
  variant_id:       '<variant-uuid>',
  product_name:     'Classic Navy Jumper',
  variant_details:  'Navy / M',
  unit_price:       15000,
  quantity:         1,
  subtotal:         15000,
  was_out_of_stock: false,
}
```

---

## 10. Email Notifications

Two emails are sent after every successful in-store order. Both are fire-and-forget (`.catch()` only logs failures — a failed email never fails the order creation).

### Customer Confirmation Email

**Template:** `src/lib/email/templates/in-store-order-confirmation.ts`  
**Subject:** `Order Confirmation - DH-XXXXXXX`

Sent to the customer's email address. Contains:
- "🏪 In-Store Purchase" green badge
- Order number and purchase date
- Customer tier badge (if not Regular)
- For new customers: welcome box with login instructions
- Full itemized purchase list
- Pricing summary showing: subtotal → in-store discount line (green) → Total Paid
- Payment method used
- Store address (Jhamsikhel, Lalitpur)
- "Shop Online" CTA button

**New customer welcome box** (shown when `is_new_customer = true`):
```
Welcome to Deana Harlande!
Your account has been created!

To access your account:
1. Visit our website and click the account icon
2. Log in with your email: [email]
3. We recommend changing your password after your first login

Your current tier: REGULAR
```

### Admin Notification Email

**Template:** `src/lib/email/templates/admin-instore-notification.ts`  
**Subject:** `New In-Store Sale - DH-XXXXXXX`  
**Recipient:** `ADMIN_EMAIL` env variable

A green-header email sent to the admin. Contains:
- Order number + sale date/time
- "🎉 NEW CUSTOMER" blue banner if applicable
- Customer name, email, tier badge
- Stats bar: total items | payment method | total amount
- Full items sold list
- Pricing breakdown
- "View Order Details" button linking to `/admin/orders/[order_number]`

---

## 11. Tier Recalculation After Sale

After the order is created and items are stored, the backend calls `calculateUserTier(userId)` to recalculate the customer's tier based on their updated lifetime/annual spend:

```typescript
let tierAfter = customerTier;
try {
  const tierInfo = await calculateUserTier(userId);
  tierAfter = tierInfo.tier;
} catch (error) {
  console.error('Tier calculation error:', error);
  // Order is NOT failed if tier calc fails
}
```

The new tier is included in the success response (`tier_after`) so the admin can see if the sale triggered an upgrade. The `profiles` table is updated by `calculateUserTier` internally.

---

## 12. Analytics & Revenue Tracking

**File:** `src/lib/admin/analytics.ts`

The dashboard analytics function queries `orders` with `order_source` to split revenue:

```typescript
if (o.order_source === 'in_store') {
  inStoreRevenue += amount;
} else {
  onlineRevenue += amount;
}
```

This produces separate `onlineRevenue` and `inStoreRevenue` figures shown on the admin dashboard. Both contribute to `totalLifetimeRevenue`.

Cancelled orders are excluded (`WHERE order_status != 'cancelled'`).

---

## 13. Backdating Orders

The `order_date` field in the form defaults to today but can be set to any past date using the date picker. The backend uses this date for both `created_at` and `completed_at` on the order record:

```typescript
const orderDate = new Date(orderData.order_date);

// On order insert:
created_at:   orderDate.toISOString(),
completed_at: orderDate.toISOString(),
```

This allows staff to enter sales that were missed, record historical data during system migration, or log sales made when the system was offline.

---

## 14. Database Columns Specific to In-Store

The `orders` table has columns that are populated exclusively (or differently) for in-store orders:

| Column | In-Store Value | Online Value |
|---|---|---|
| `order_source` | `'in_store'` | `'online'` (default) |
| `payment_provider` | `'in_store'` | `'stripe'` or `'manual_qr'` |
| `order_status` | `'delivered'` (immediate) | `'pending'` (starts here) |
| `payment_status` | `'succeeded'` (immediate) | `'pending'` (starts here) |
| `payment_method` | `'cash'`, `'card'`, etc. | `'card'` (Stripe) or null |
| `in_store_discount_percentage` | 0–100 | null |
| `in_store_discount_amount` | Calculated NPR value | null |
| `applied_tier_discount` | Always `0` | Tier-based discount amount |
| `shipping_cost` | Always `0` | Calculated by weight/country |
| `shipping_address` | `{}` (empty object) | Full address JSONB |
| `completed_at` | Set to `order_date` | null (set when status → delivered) |
| `is_special_order` | Always `false` | `true` if OOS Premium purchase |
| `is_custom_tailoring` | Always `false` | `true` if custom measurements |

---

## 15. Validation & Error Reference

### Request validation (Zod)

| Field | Rule |
|---|---|
| `email` | Must be a valid email format |
| `password` | Min 1 character — only required for new customers |
| `items` | At least 1 item required |
| `items[].product_id` | Valid UUID |
| `items[].variant_id` | Valid UUID |
| `items[].quantity` | Integer, 1–100 |
| `items[].unit_price` | Positive decimal |
| `payment_method` | One of: `cash`, `card`, `bank_transfer`, `other` |
| `order_date` | Valid ISO 8601 datetime string |
| `discount_percentage` | 0–100 (optional) |

### Stock validation

For each item, the server checks:
1. `product_id` exists in `products` table
2. `variant_id` exists in `product_variants` and belongs to that product
3. `variant.stock_quantity >= item.quantity`

If any check fails, the full request is rejected with a descriptive message:
```
"Insufficient stock for Classic Navy Jumper (M/Navy). Available: 2, Requested: 5"
```

### New customer validation

- If the email does not exist in `profiles`, `password` must be provided. If missing → `400 "Password is required for new customers"`.
- If `createNewUser()` fails (Supabase error), the auth user is deleted and `500` is returned.
- If the profile trigger does not create the `profiles` row within 500ms, the auth user is deleted and `500` is returned.

### Error codes returned to frontend

| HTTP | Error message | Cause |
|---|---|---|
| `400` | Validation failed | Zod schema mismatch |
| `400` | `"Insufficient stock for …"` | Stock check failed for an item |
| `400` | `"Password is required for new customers"` | No password provided for new email |
| `500` | `"Failed to generate order number"` | `generate_order_number()` RPC error |
| `500` | `"Failed to create order"` | DB insert error on `orders` table |
| `500` | `"Failed to create auth user: …"` | Supabase auth error during new user creation |
| `500` | `"Failed to create user profile"` | Profile trigger did not fire in time |
| `401` | `"Unauthorized"` | Admin not authenticated |
| `403` | `"Forbidden - Admin access required"` | Authenticated but not admin role |
