# Stock Management — Complete Documentation

This document covers how stock (inventory) works end-to-end: how it is stored, how it decrements when items sell, how it restores when orders cancel, and every tool available to manage it manually.

---

## Table of Contents

1. [Data Model](#1-data-model)
2. [Stock Lifecycle Overview](#2-stock-lifecycle-overview)
3. [Phase 1 — Stock Check at Checkout](#3-phase-1--stock-check-at-checkout)
4. [Phase 2 — Stock Reservation](#4-phase-2--stock-reservation)
5. [Phase 3 — Payment Confirmation (Stripe)](#5-phase-3--payment-confirmation-stripe)
6. [Phase 4 — Order Cancellation & Stock Release](#6-phase-4--order-cancellation--stock-release)
7. [Inventory Movements Ledger](#7-inventory-movements-ledger)
8. [Manual Stock Management (Admin)](#8-manual-stock-management-admin)
9. [Auto-Cancel of Stale Orders (pg_cron)](#9-auto-cancel-of-stale-orders-pg_cron)
10. [Premium Tier "Always Available" Logic](#10-premium-tier-always-available-logic)
11. [Special Orders (Out-of-Stock Purchases)](#11-special-orders-out-of-stock-purchases)
12. [QR / Manual Payment Orders](#12-qr--manual-payment-orders)
13. [In-Store (POS) Orders](#13-in-store-pos-orders)
14. [Stock in the Admin Panel](#14-stock-in-the-admin-panel)
15. [Key Database Functions Reference](#15-key-database-functions-reference)
16. [Edge Cases & Guards](#16-edge-cases--guards)

---

## 1. Data Model

### `product_variants` table

Every sellable SKU is a **product variant**. Stock is tracked at the variant level, not the product level.

| Column | Type | Notes |
|---|---|---|
| `id` | UUID | Primary key |
| `product_id` | UUID | FK → `products` |
| `size` | TEXT | e.g. `S`, `M`, `XL` |
| `color` | TEXT | e.g. `Navy` |
| `color_hex` | TEXT | e.g. `#1a1a2e` |
| `stock_quantity` | INT | Current on-hand stock. Never goes below 0 (DB CHECK constraint). |
| `is_available` | BOOLEAN | Manual availability flag. `true` = shows in UI. |
| `sku` | TEXT | Unique stock-keeping unit |
| `weight_grams` | INT | Used for shipping calculation |

**Important distinction:**
- `stock_quantity` is the live count. It goes down on reservation and up on release.
- `is_available` is a manual toggle. A variant with `is_available = false` is blocked from checkout even if it has stock. A variant with `is_available = true` and `stock_quantity = 0` is "out of stock but visible" — relevant to Premium tier purchases.

### `inventory_movements` table (ledger)

An append-only audit trail for every stock change.

| Column | Type | Notes |
|---|---|---|
| `id` | BIGINT | Auto-increment primary key |
| `variant_id` | UUID | FK → `product_variants` |
| `delta` | INT | Positive = stock added, negative = stock removed |
| `reason` | TEXT | One of: `reserve`, `release`, `adjustment`, `pos_sale`, `restock`, `audit_reset` |
| `order_id` | UUID | FK → `orders` (nullable for manual adjustments) |
| `actor` | UUID | `auth.uid()` of who made the change |
| `note` | TEXT | Human-readable description |
| `stock_after` | INT | Snapshot of `stock_quantity` after the change |
| `created_at` | TIMESTAMPTZ | Timestamp |

A unique index on `(order_id, variant_id, reason)` for `reserve` and `release` reasons ensures each order can only reserve or release each variant once — preventing double-processing.

### `orders` table (stock columns)

| Column | Type | Notes |
|---|---|---|
| `stock_reserved` | BOOLEAN | `true` after `reserve_order_stock()` succeeds |
| `stock_released` | BOOLEAN | `true` after stock has been given back (default `false` for new orders, `true` for legacy) |

---

## 2. Stock Lifecycle Overview

```
Customer adds items to wishlist / cart
              │
              ▼
    POST /api/checkout/create-order
              │
     ┌────────┴────────────┐
     │  Stock check (soft)  │  ← checks stock_quantity + tier eligibility
     └────────┬────────────┘
              │ passes
              ▼
     Order record created (payment_status = 'pending')
              │
              ▼
    reserve_order_stock(order_id) called
              │
     ┌────────┴────────────────────────┐
     │  Atomic SQL: deduct stock_qty    │  ← ledger entry reason='reserve'
     │  per variant from order_items    │
     └────────┬────────────────────────┘
              │
    ┌─────────┴──────────────────────────────┐
    │                                         │
    ▼                                         ▼
  Stripe payment                       QR / Manual payment
    │                                         │
    ▼                                         ▼
 Stripe Webhook                        Admin verifies screenshot
 checkout.session.completed             sets payment_status = 'succeeded'
    │                                         │
    ▼                                         ▼
 Order → confirmed / succeeded          Order → confirmed / succeeded
 Stock stays reserved (already deducted)
    │
    ▼
  Order fulfilled → shipped → delivered
  (stock stays consumed, no release)

  ─────────── OR ───────────

 Customer cancels / session expires / admin cancels
    │
    ▼
 order_status set to 'cancelled'
    │
    ▼
 DB trigger fires → release_order_stock(order_id)
    │
    ▼
 stock_quantity restored per ledger  ← ledger entry reason='release'
```

---

## 3. Phase 1 — Stock Check at Checkout

**File:** `src/app/api/checkout/create-order/route.ts`

Before creating an order, the server validates every item against live stock.

```
For each item in the order:
  1. Fetch variant from DB (stock_quantity, is_available)
  2. If is_available = false → reject with 'Product is not available'
  3. Run canPurchaseProduct(stock_quantity, userTier)
     - Regular/Loyal/VIP: stock_quantity must be > 0
     - Premium: can purchase even if stock_quantity = 0 (special order)
  4. If stock_quantity > 0 but stock_quantity < requestedQty → reject
     "Only X items available"
```

If any item fails, the entire request is rejected with `code: 'INSUFFICIENT_STOCK'` and details listing every failed item.

**This is a soft check only — stock is NOT decremented here.**

---

## 4. Phase 2 — Stock Reservation

**SQL Function:** `public.reserve_order_stock(p_order_id uuid)`  
**File:** `supabase/migrations/20261008180000_inventory_ledger_reserve_release.sql`

After the order record is created and the Stripe session is built (or QR order is confirmed), `reserve_order_stock` is called server-side to atomically hold the stock.

### What it does

```sql
FOR each variant in order_items:
  UPDATE product_variants
  SET stock_quantity = stock_quantity - qty
  WHERE id = variant_id AND stock_quantity >= qty
  RETURNING stock_quantity INTO v_after;

  IF not found THEN
    RAISE EXCEPTION 'INSUFFICIENT_STOCK:<variant_id>';
  END IF;

  INSERT INTO inventory_movements (variant_id, delta, reason, order_id, stock_after)
  VALUES (variant_id, -qty, 'reserve', order_id, v_after);

UPDATE orders SET stock_reserved = true WHERE id = order_id;
```

### Key properties

- **Atomic:** Uses `FOR UPDATE` row lock on the order and atomic `UPDATE ... WHERE stock_quantity >= qty`. Two concurrent checkouts for the last unit will never both succeed.
- **Idempotent:** If `stock_reserved = true` already, the function returns immediately without touching stock.
- **Ledger entry:** Every reservation writes a `reason='reserve'` row to `inventory_movements`.
- **Failure mode:** If stock runs out between the soft check and reservation (race condition), the function raises `INSUFFICIENT_STOCK` and the order creation returns an error. The partial order row is rolled back or left in a bad state — the calling code should not proceed to show the user a checkout URL.

---

## 5. Phase 3 — Payment Confirmation (Stripe)

**File:** `src/app/api/webhooks/stripe/route.ts`

Stock was already decremented during reservation. Payment confirmation does **not** touch stock again.

When Stripe fires `checkout.session.completed`:
1. Webhook verifies signature.
2. Looks up order by `stripe_checkout_session_id`.
3. Verifies `amount_total` and `currency` match what was stored on the order (mismatch → alert admin, do not confirm).
4. Compare-and-set update: `order_status = 'confirmed'`, `payment_status = 'succeeded'`, only if the order is currently `pending/pending`.
5. Deletes wishlist items for the purchased variants.
6. Sends order confirmation emails.

**Stock is not touched in this phase.** It was already deducted during reservation.

### Session expiry

When Stripe fires `checkout.session.expired`:
- Sets `order_status = 'cancelled'`, `payment_status = 'failed'`.
- The DB trigger `trigger_release_stock_on_cancel` fires and calls `release_order_stock()`.
- Stock returns to available.

### Late payment (edge case)

If a payment arrives after the session expired and the order was already cancelled:
- Webhook detects `order_status = 'cancelled'`.
- Calls `executeLatePaymentRefund()` — auto-refunds via `stripe.refunds.create`.
- Sets `payment_status = 'refunded'` on the order.
- Sends refund email to customer.
- Stock is **not** released again (it was already released on cancellation).

---

## 6. Phase 4 — Order Cancellation & Stock Release

**SQL Function:** `public.release_order_stock(p_order_id uuid)`  
**DB Trigger:** `trigger_release_stock_on_cancel`

Stock is **only** released when an order is cancelled. It is never released on delivery or shipment.

### What triggers release

| Trigger | How |
|---|---|
| Customer cancels Stripe checkout | `POST /api/checkout/cancel-stripe` → DB update → trigger |
| Stripe session expires | Webhook `checkout.session.expired` → DB update → trigger |
| Stale order auto-cancel (pg_cron) | Cron job → DB update → trigger |
| Admin cancels order | `PATCH /api/admin/orders/[id]` → DB update → trigger |
| Concurrent concellation during late payment | Webhook detects cancelled state, refunds, trigger already fired |

### How release works

```sql
FOR each reserve movement in inventory_movements WHERE order_id = p_order_id AND reason = 'reserve':
  UPDATE product_variants
  SET stock_quantity = stock_quantity + qty
  WHERE id = variant_id;

  INSERT INTO inventory_movements (variant_id, delta, reason, order_id, stock_after)
  VALUES (variant_id, +qty, 'release', order_id, new_stock);

UPDATE orders SET stock_released = true WHERE id = order_id;
RETURN true;
```

### Key properties

- **Returns exactly what the ledger says was reserved.** Even if the order items were changed after reservation, the release amount matches the original `reserve` entries.
- **Idempotent:** If `stock_released = true` or `stock_reserved = false`, returns `false` immediately — no double-release.
- **Ledger entry:** Every release writes a `reason='release'` row.

### Admin cancel of a paid Stripe order

If an admin cancels an order whose `payment_status = 'succeeded'`:
- Stock is released (trigger fires on status change to `cancelled`).
- The API response includes `warning: 'Customer was charged. Refund in the Stripe dashboard.'`
- No automatic refund is issued — admin must handle it in Stripe manually.

---

## 7. Inventory Movements Ledger

Every stock change is recorded in `inventory_movements`. This table is append-only — no rows are ever updated or deleted.

### Reason codes

| Reason | When |
|---|---|
| `reserve` | Stock deducted when an order is created and reservation succeeds |
| `release` | Stock returned when an order is cancelled |
| `adjustment` | Manual stock change via admin product editor |
| `pos_sale` | In-store (POS) sale deducts stock |
| `restock` | Stock added manually (admin restock action) |
| `audit_reset` | Stock set to a specific number via `set_variant_stock()` |

### Querying the ledger

To see the full history for a variant:
```sql
SELECT *
FROM inventory_movements
WHERE variant_id = '<uuid>'
ORDER BY created_at DESC;
```

To see net stock changes for an order:
```sql
SELECT variant_id, sum(delta) AS net_change
FROM inventory_movements
WHERE order_id = '<order_uuid>'
GROUP BY variant_id;
```

---

## 8. Manual Stock Management (Admin)

### Via Admin Product Editor

**File:** `src/app/api/admin/products/[id]/route.ts`

When an admin updates a variant's `stock_quantity` in the product editor:

```typescript
// Uses the set_variant_stock RPC — not a direct DB update
await serviceClient.rpc('set_variant_stock', {
  p_variant_id: variant.id,
  p_new_qty: variant.stock_quantity,
  p_reason: 'adjustment',
  p_note: 'Admin product editor update',
});
```

This writes a ledger entry with `reason = 'adjustment'`.

### Via `set_variant_stock()` SQL function

```sql
SELECT public.set_variant_stock(
  '<variant_uuid>',   -- p_variant_id
  50,                 -- p_new_qty (new absolute value, not a delta)
  'audit_reset',      -- p_reason
  'Restock after supplier delivery'  -- p_note (optional)
);
```

The function:
1. Validates `p_new_qty >= 0`.
2. Locks the variant row (`FOR UPDATE`).
3. Sets `stock_quantity = p_new_qty`.
4. Inserts a ledger entry with `delta = p_new_qty - old_qty`.
5. Returns the new quantity.

Clients (anon, authenticated) cannot call this function directly — it is restricted to service role only.

### Adding a new variant

New variants added in the admin product editor are inserted with an explicit `stock_quantity`. No ledger entry is created for initial stock. Stock tracking begins from the first `reserve` or `set_variant_stock` call.

### Deleting a variant

Deleting a variant cascades and removes its `inventory_movements` rows as well (via `ON DELETE CASCADE` on the `variant_id` FK in `inventory_movements`).

---

## 9. Auto-Cancel of Stale Orders (pg_cron)

**Migration:** `20261008180000_inventory_ledger_reserve_release.sql`

A `pg_cron` job named `cancel-unpaid-orders-24h` runs every 15 minutes:

```sql
UPDATE public.orders
SET order_status = 'cancelled', updated_at = now()
WHERE order_status = 'pending'
  AND payment_status = 'pending'
  AND created_at < now() - interval '24 hours';
```

Any order that has been pending for over 24 hours without payment is automatically cancelled. The `trigger_release_stock_on_cancel` trigger fires for each cancelled row and calls `release_order_stock()`, returning all reserved stock to available.

This covers:
- Abandoned QR payment orders (customer never submitted screenshot).
- Stripe orders where the webhook never arrived (network failure, Stripe outage).

---

## 10. Premium Tier "Always Available" Logic

**File:** `src/lib/orders/can-purchase-product.ts`

```
canPurchaseProduct(stock_quantity, userTier):
  if tier is 'premium' or 'vip':
    → canPurchase = true (even if stock_quantity = 0)
    → if stock_quantity = 0: wasOutOfStock = true
  else:
    → canPurchase = stock_quantity > 0
```

Premium and VIP customers can place an order even when `stock_quantity = 0`. These orders are flagged as **special orders** (`is_special_order = true`). The admin is notified and fulfills them separately (custom production or restock).

When `reserve_order_stock` is called for a special order item with `stock_quantity = 0`:
- The reservation subtracts the quantity, pushing `stock_quantity` to a negative value temporarily.
- The DB `CHECK (stock_quantity >= 0)` constraint would normally block this — the reservation function bypasses this only via the `security definer` context which checks `stock_quantity >= qty` before updating. Since `0 >= qty` (where qty > 0) is false, the reserve would fail for OOS items.

**Therefore:** Special order items (OOS purchases by Premium/VIP) are **not reserved** in the inventory ledger. The order is created with `is_special_order = true` and the admin handles fulfillment manually. Stock is only decremented when the item is physically sourced and the admin records it.

---

## 11. Special Orders (Out-of-Stock Purchases)

When a Premium or VIP customer orders an out-of-stock variant:

1. `is_special_order = true` is set on the order.
2. `was_out_of_stock = true` is recorded per item in `order_items`.
3. The admin receives a **special order alert email**.
4. The order confirmation email to the customer uses a different template noting the item is a special/bespoke order.
5. Stock is not reserved or decremented until the product is sourced.

---

## 12. QR / Manual Payment Orders

For domestic Nepal orders paying via QR code:

1. Order is created with `payment_provider = 'manual_qr'`, `payment_status = 'pending'`.
2. Stock is reserved immediately via `reserve_order_stock()`.
3. Customer submits a screenshot of their payment to the admin.
4. Admin reviews the screenshot and confirms the order via the admin panel.
5. Admin sets `order_status = 'confirmed'` via `PATCH /api/admin/orders/[id]`.
6. This also auto-sets `payment_status = 'succeeded'`.
7. Order confirmation email is sent.

If the customer never pays:
- The pg_cron job cancels the order after 24 hours.
- Stock is released by the cancellation trigger.

---

## 13. In-Store (POS) Orders

**File:** `src/app/api/admin/instore-orders/route.ts` (admin-only endpoint)

For walk-in customers handled by staff:

1. Admin creates an in-store order with `payment_provider = 'in_store'`.
2. Stock is decremented directly by the POS sale — a ledger entry with `reason = 'pos_sale'` is recorded.
3. `payment_status` is set to `'succeeded'` immediately (cash/card at counter).
4. No reservation step — stock is decremented in one shot at sale time.

---

## 14. Stock in the Admin Panel

### Product List

- Total stock per product is calculated by summing `stock_quantity` across all variants.
- Shown in the product table as a single number.

### Product Edit Page

- Each variant row shows its `stock_quantity`.
- Admin can type a new value and save.
- The save calls `set_variant_stock()` via the product update API, writing a ledger entry.

### Order Detail Page

- Shows `order_status` and `payment_status`.
- Admin can transition statuses following the allowed state machine.
- Cancelling an order with paid status warns: "Customer was charged. Refund in the Stripe dashboard."

### State Machine (Order Status)

```
pending → processing → confirmed → shipped → delivered  (terminal)
                                 ↘ cancelled             (terminal)
pending → confirmed → cancelled
pending → cancelled
```

### State Machine (Payment Status)

```
pending → processing → succeeded → refunded  (terminal)
pending → failed → pending (retry)
```

---

## 15. Key Database Functions Reference

| Function | Description |
|---|---|
| `reserve_order_stock(order_id)` | Atomically deducts stock for all items in an order. Raises `INSUFFICIENT_STOCK:<variant_id>` if any variant has insufficient stock. Idempotent. |
| `release_order_stock(order_id)` | Returns stock from ledger `reserve` entries. Only runs if `stock_reserved = true` and `stock_released = false`. Returns `boolean`. |
| `set_variant_stock(variant_id, new_qty, reason, note)` | Sets stock to an absolute value. Writes ledger entry. Use for manual restocks and corrections. Returns new quantity. |
| `decrease_stock_on_payment_success()` | **REMOVED** — was the old trigger. Replaced by the reserve/release system. |
| `release_stock_trigger_fn()` | Trigger wrapper that calls `release_order_stock()` on `order_status = 'cancelled'`. |

---

## 16. Edge Cases & Guards

### Race condition on last unit

Two customers checkout simultaneously for the last unit:
- Both pass the soft stock check (both see `stock_quantity = 1`).
- Both call `reserve_order_stock()`.
- The function uses `UPDATE ... WHERE stock_quantity >= qty` atomically.
- Only one succeeds; the other raises `INSUFFICIENT_STOCK`.
- The losing order creation returns an error — no double-sell.

### Duplicate webhook delivery

Stripe may deliver a webhook event more than once:
- The `stripe_webhook_events` table stores processed event IDs.
- Duplicate events are detected and return `received: true` without reprocessing.
- The Compare-and-Set pattern on `order_status/payment_status` also prevents double-confirmation.

### Admin cancels a cancelled order

- The DB state machine rejects transitions from terminal states.
- `cancelled → cancelled` is not in the allowed transitions map.
- API returns `409 INVALID_ORDER_TRANSITION`.

### Negative stock

- The DB `CHECK (stock_quantity >= 0)` on `product_variants` prevents negative values.
- `set_variant_stock()` raises `NEGATIVE_STOCK` if `p_new_qty < 0`.
- `reserve_order_stock()` checks `stock_quantity >= qty` before updating — if the check fails, no update happens and `INSUFFICIENT_STOCK` is raised.

### Refund does not auto-restock

When Stripe issues a full refund (`charge.refunded` event):
- `payment_status` is set to `'refunded'`.
- `order_status` is **not** changed.
- Stock is **not** restored automatically.
- The admin note on the order reads: *"Full refund issued via Stripe. Review stock restoration manually (set_variant_stock)."*
- An admin alert email is sent if the order was `confirmed` or `shipped`.
- Admin decides whether to restock and calls `set_variant_stock()` manually.

### Stale Stripe session cleanup on retry checkout

When a customer starts Stripe checkout, abandons it, and tries again:
1. The new checkout request finds their previous pending Stripe order(s).
2. It calls `stripe.checkout.sessions.expire()` on the old session.
3. It cancels the old order via CAS (compare-and-set) DB update.
4. The cancel trigger fires, releasing stock.
5. The new order and new Stripe session are created cleanly.

This prevents a user from holding stock across multiple abandoned checkout sessions simultaneously.
