# Membership Tier System — Complete Documentation

Full reference for Deana Harlandé's customer loyalty tier system: thresholds, benefits, calculation logic, early access, VIP invitations, database schema, and all API endpoints.

---

## Table of Contents

1. [System Overview](#1-system-overview)
2. [The Four Tiers](#2-the-four-tiers)
3. [Tier Thresholds](#3-tier-thresholds)
4. [Tier Benefits](#4-tier-benefits)
5. [Tier Calculation Logic](#5-tier-calculation-logic)
6. [Database Schema — Profiles Columns](#6-database-schema--profiles-columns)
7. [Database Functions](#7-database-functions)
8. [Tier Tracking — How Stats Are Updated](#8-tier-tracking--how-stats-are-updated)
9. [Early Access System](#9-early-access-system)
10. [VIP Invitation System](#10-vip-invitation-system)
11. [Product Visibility by Tier](#11-product-visibility-by-tier)
12. [Pricing & Discounts by Tier](#12-pricing--discounts-by-tier)
13. [Shipping Benefits by Tier](#13-shipping-benefits-by-tier)
14. [Stock & Special Orders by Tier](#14-stock--special-orders-by-tier)
15. [Frontend UI Components](#15-frontend-ui-components)
16. [API Endpoints Reference](#16-api-endpoints-reference)
17. [Admin Tier Management](#17-admin-tier-management)
18. [Tier Progress Calculation](#18-tier-progress-calculation)
19. [Full System Flow Diagram](#19-full-system-flow-diagram)

---

## 1. System Overview

Deana Harlandé uses a **four-tier loyalty membership system** that rewards customers based on their purchase history. Tiers unlock progressively more exclusive benefits including early product access, pricing discounts, free tailoring, and private appointments.

```
REGULAR → LOYAL → PREMIUM (Elite) → VIP (Gold)
```

Tiers are:
- **Automatically calculated** based on purchase count and total spend
- **Stored** on the `profiles` table
- **Re-evaluated** after every successful order payment
- **VIP** is invitation-only (admin-sent or auto-triggered by criteria)

---

## 2. The Four Tiers

| Tier | Display Name | Internal Name | Icon | Color |
|---|---|---|---|---|
| Regular | Regular | `regular` | Award | `#888888` |
| Loyal | Loyal | `loyal` | Star | `#6B7280` |
| Premium | **Elite** | `premium` | Sparkles | `#9c7f43` (Gold) |
| VIP | **Gold** | `vip` | Crown | `#252220` (Dark) |

> **Note:** `premium` is displayed as "Elite" and `vip` is displayed as "Gold" in the UI.

---

## 3. Tier Thresholds

### Regular → Loyal (Lifetime, AND condition)

| Requirement | Value |
|---|---|
| Lifetime purchases | ≥ 2 orders |
| Lifetime spend | ≥ NPR 10,000 |
| Period | **Lifetime** (never resets) |

### Loyal → Premium / Elite (Annual, AND condition)

| Requirement | Value |
|---|---|
| Annual purchases | ≥ 6 orders in rolling 12 months |
| Annual spend | ≥ NPR 70,000 in rolling 12 months |
| Period | **Annual** (rolling 1-year window) |

### Premium → VIP / Gold (Annual, OR condition)

| Requirement | Value | Condition |
|---|---|---|
| Annual purchases | ≥ 20 orders | OR |
| Annual spend | ≥ NPR 300,000 | OR |
| Admin invitation | Manual invite | Always grants VIP |

> **VIP is the only tier that uses OR logic.** All others require both spend AND purchase criteria to be met simultaneously.

### Complete Threshold Table

```
Tier       | Purchases     | Spend (NPR)        | Period    | Logic
-----------|---------------|--------------------|-----------|------
Regular    | 0–1           | 0 – 9,999          | Lifetime  | default
Loyal      | ≥ 2           | ≥ 10,000           | Lifetime  | AND
Premium    | ≥ 6           | ≥ 70,000           | Annual    | AND
VIP        | ≥ 20 (OR)     | ≥ 300,000 (OR)     | Annual    | OR + invite
```

---

## 4. Tier Benefits

### Benefits Comparison Table

| Benefit | Regular | Loyal | Premium (Elite) | VIP (Gold) |
|---|---|---|---|---|
| **Early Access** | None | 24 hours | 48 hours | 48 hours (first) |
| **Discount** | 0% | 0% | **10% off** | **10% off** |
| **Free Tailoring** | ❌ | ❌ | ✅ | ✅ |
| **VIP Appointments** | ❌ | ❌ | ❌ | ✅ |
| **Private Pricing** | ❌ | ❌ | ✅ | ✅ |
| **Free Shipping (Nepal)** | Standard | Standard | ✅ Free | ✅ Free |
| **Free Shipping (Intl)** | Paid | Paid | Reduced | ✅ Free (economy) |
| **OOS Purchase** | ❌ | ❌ | ✅ Special Order | ✅ Special Order |
| **Exclusive Products** | ❌ | ❌ | ❌ | ✅ VIP Exclusives |

### Detailed Benefit Descriptions

#### Regular
- Standard pricing
- Access to public sales and collections
- No early access

#### Loyal
- **24-hour early access** to new product drops and restocks before the general public
- Same pricing as Regular

#### Premium (Elite)
- **48-hour early access** window (before Loyal and Regular)
- **10% member discount** on all orders (applied at checkout, stored as `applied_tier_discount`)
- **Free tailoring** on orders
- **Private pricing** — sees exclusive price tiers
- Can purchase **out-of-stock items** (Special Orders, 2–3 week fulfillment)
- Free domestic shipping

#### VIP (Gold)
- All Elite benefits plus:
- **First access** — sees products before anyone (first 48 hours of early access window)
- **Private VIP appointments** at the Signature House
- **Exclusive Gold products** — `is_vip_exclusive` items invisible to all other tiers
- Free international shipping (economy speed)
- Access to in-store VIP appointment booking

---

## 5. Tier Calculation Logic

**DB Function:** `calculate_user_tier(p_user_id UUID) RETURNS TEXT`

### Algorithm (checks from highest to lowest tier)

```sql
1. Is is_vip_invited = TRUE?
   → Return 'vip' (permanent manual invitation)

2. Annual purchases ≥ 20 AND annual spend ≥ 300,000?
   → Return 'vip' (auto-qualified, must maintain annually)

3. Annual purchases ≥ 6 AND annual spend ≥ 70,000?
   → Return 'premium'

4. Lifetime purchases ≥ 2 AND lifetime spend ≥ 10,000?
   → Return 'loyal'

5. Otherwise:
   → Return 'regular'
```

### Key Design Decisions

**Manual VIP invitation is permanent:**
If `is_vip_invited = TRUE`, the user stays VIP regardless of their purchase history. Only an admin can revoke this by calling `revoke_vip()`.

**Criteria-based VIP must be maintained annually:**
If a user auto-qualified for VIP but their annual stats drop below the threshold next year, they will recalculate back to Premium or lower.

**Revoking VIP:**
`revoke_vip()` sets `is_vip_invited = FALSE` and immediately recalculates tier from purchase history. The user may drop to Premium, Loyal, or Regular depending on their current stats.

---

## 6. Database Schema — Profiles Columns

All tier-related data is stored on the `profiles` table alongside the user's core data.

### Tier Identity Columns

| Column | Type | Default | Description |
|---|---|---|---|
| `tier` | `TEXT` | `'regular'` | Current tier: `regular`, `loyal`, `premium`, `vip` |
| `tier_updated_at` | `TIMESTAMPTZ` | `NOW()` | When tier was last recalculated |
| `is_vip_invited` | `BOOLEAN` | `false` | Whether admin has permanently granted VIP |
| `vip_invite_type` | `VARCHAR(20)` | `NULL` | `'criteria'` or `'manual'` |
| `is_vip_eligible` | `BOOLEAN` | `false` | Meets VIP criteria but not yet invited |

### Tier Tracking / Stats Columns

| Column | Type | Default | Description |
|---|---|---|---|
| `lifetime_spend` | `DECIMAL(10,2)` | `0` | Total NPR spent across all time |
| `annual_spend` | `DECIMAL(10,2)` | `0` | NPR spent in rolling 12 months |
| `purchase_count` | `INTEGER` | `0` | Total completed orders ever |
| `annual_purchase_count` | `INTEGER` | `0` | Completed orders in rolling 12 months |
| `tier_anniversary_date` | `DATE` | `NULL` | First order date (anchor for annual window) |
| `last_tier_check` | `DATE` | `NULL` | Last date tier was calculated |

### CHECK Constraint

```sql
CHECK (tier IN ('regular', 'loyal', 'premium', 'vip'))
```

### Indexes

```sql
CREATE INDEX idx_profiles_tier ON profiles(tier);
CREATE INDEX idx_profiles_vip_invited ON profiles(is_vip_invited);
CREATE INDEX idx_profiles_tier_anniversary ON profiles(tier_anniversary_date);
CREATE INDEX idx_profiles_last_tier_check ON profiles(last_tier_check);
```

---

## 7. Database Functions

All functions use `SECURITY DEFINER` — they run with the privileges of the defining user (service role), bypassing RLS.

### `calculate_user_tier(p_user_id UUID) → TEXT`

Recalculates and returns the correct tier based on purchase history.

```sql
SELECT calculate_user_tier('user-uuid-here');
-- Returns: 'regular' | 'loyal' | 'premium' | 'vip'
```

**Uses:**
- `orders` table — counts orders with `payment_status = 'succeeded'`
- Lifetime: all time
- Annual: `created_at >= NOW() - INTERVAL '1 year'`

---

### `get_user_tier_stats(p_user_id UUID) → TABLE`

Returns current stats without changing anything.

```sql
SELECT * FROM get_user_tier_stats('user-uuid-here');
-- Returns:
-- lifetime_purchases | lifetime_spend | annual_purchases | annual_spend
-- 5                  | 45000.00       | 3               | 22000.00
```

---

### `promote_to_vip(p_user_id UUID) → VOID`

Admin-only. Sets `tier = 'vip'`, `is_vip_invited = TRUE`.

```sql
SELECT promote_to_vip('user-uuid-here');
```

**Called from:** `src/lib/tiers/update-tier.ts` → `promoteToVip()`

---

### `revoke_vip(p_user_id UUID) → VOID`

Admin-only. Sets `is_vip_invited = FALSE` then recalculates tier.

```sql
SELECT revoke_vip('user-uuid-here');
-- User may drop to premium/loyal/regular based on purchase history
```

**Called from:** `src/lib/tiers/update-tier.ts` → `revokeVip()`

---

### `get_vip_candidates() → TABLE`

Returns users who meet VIP criteria but haven't been invited yet.

```sql
SELECT * FROM get_vip_candidates();
-- Returns: user_id, email, full_name, annual_spend, annual_purchases, current_tier
-- Criteria: annual_purchases >= 20 AND annual_spend >= 300,000
--           AND is_vip_invited = FALSE
--           AND role = 'customer'
-- Ordered by annual_spend DESC
```

**Used in:** Admin panel VIP candidates list

---

## 8. Tier Tracking — How Stats Are Updated

### After Every Successful Order

When `payment_status` changes to `'succeeded'` (via DB trigger), the tier tracking trigger fires:

```sql
CREATE TRIGGER trigger_update_tier_tracking
  AFTER UPDATE ON orders
  FOR EACH ROW
  EXECUTE FUNCTION update_tier_tracking_on_order();
```

**What the trigger does:**
1. Recalculates `lifetime_spend`, `annual_spend`
2. Recalculates `purchase_count`, `annual_purchase_count`
3. Sets `tier_anniversary_date` if not already set (first order date)
4. Calls `calculate_user_tier()` to get new tier
5. Updates `profiles.tier` and `profiles.tier_updated_at`
6. Checks VIP eligibility — if newly qualified, creates `vip_invitations` record

### TypeScript Layer (`updateUserTier`)

The TypeScript function in `src/lib/tiers/update-tier.ts` can also be called manually:

```ts
await updateUserTier(userId, {
  tier: 'loyal',
  lifetimeSpend: 15000,
  annualSpend: 15000,
  purchaseCount: 2,
  annualPurchaseCount: 2,
});
```

---

## 9. Early Access System

### How It Works

Products can have an **early access window** that restricts visibility to higher tiers before releasing to the public. The system uses a **cascading window model** based on a single `early_access_start_date`.

### Cascading Window Timeline

```
early_access_start_date
│
├── T+0h ──── T+48h:    VIP ONLY
│
├── T+48h ─── T+96h:    PREMIUM + VIP
│
├── T+96h ─── T+120h:   LOYAL + PREMIUM + VIP
│
└── T+120h+:            ALL (public access)
```

### Product Fields Used

| Column | Type | Description |
|---|---|---|
| `early_access_tier` | `VARCHAR(20)` | Initial tier (`'vip'`, `'premium'`, `'loyal'`, `'public'`) |
| `early_access_start_date` | `TIMESTAMPTZ` | When the early access window begins |
| `early_access_end_date` | `TIMESTAMPTZ` | When all access restrictions lift |
| `is_vip_exclusive` | `BOOLEAN` | Permanently VIP-only (never goes public) |

### Filter Logic (`filterProductsByTier`)

**File:** `src/lib/products/filter-by-tier.ts`

```ts
filterProductsByTier(products, userTier, currentDate)
```

For each product:
1. If `is_vip_exclusive = true` → only VIP can see it, forever
2. Calculate current required tier based on `early_access_start_date` and current time
3. Compare `TIER_HIERARCHY[userTier]` vs `TIER_HIERARCHY[requiredTier]`
4. If user level < required level → hide product

### Tier Hierarchy Numbers

```ts
const TIER_HIERARCHY = {
  regular: 1,
  loyal: 2,
  premium: 3,
  vip: 4,
};
```

### Example

```
Product: "Limited Mongolian Cashmere Coat"
early_access_start_date: 2026-12-01 10:00 AM

Timeline:
  Dec 01 10:00 AM → Dec 03 10:00 AM: VIP only
  Dec 03 10:00 AM → Dec 05 10:00 AM: Premium + VIP
  Dec 05 10:00 AM → Dec 06 10:00 AM: Loyal + Premium + VIP
  Dec 06 10:00 AM onward: Everyone
```

---

## 10. VIP Invitation System

### VIP Invitations Table

```sql
CREATE TABLE vip_invitations (
  id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id          UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
  invitation_type  VARCHAR(20) NOT NULL CHECK (invitation_type IN ('criteria', 'manual')),
  invited_by       UUID REFERENCES profiles(id), -- admin for manual invites
  invited_at       TIMESTAMPTZ DEFAULT NOW(),
  accepted_at      TIMESTAMPTZ,
  status           VARCHAR(20) DEFAULT 'pending' CHECK (status IN ('pending', 'accepted', 'declined')),
  created_at       TIMESTAMPTZ DEFAULT NOW()
);

-- Only ONE pending invitation per user at a time
CREATE UNIQUE INDEX idx_vip_invitations_user_pending
  ON vip_invitations(user_id)
  WHERE status = 'pending';
```

### Two Invitation Types

| Type | Trigger | `invited_by` |
|---|---|---|
| `criteria` | Auto: user reaches ≥20 orders OR ≥300k annual spend | `NULL` |
| `manual` | Admin manually promotes user | Admin's `user_id` |

### VIP Invitation Flow

```
1. User hits VIP criteria (auto) OR admin promotes (manual)
       │
       ▼
2. vip_invitations record created (status: 'pending')
       │
       ▼
3. VipInvitationBanner shown on user's profile/dashboard
       │
       ├── User clicks "Accept Invitation"
       │       │
       │       ▼
       │   POST /api/vip/accept-invitation
       │   → profiles.tier = 'vip'
       │   → profiles.is_vip_invited = TRUE
       │   → vip_invitations.status = 'accepted'
       │   → vip_invitations.accepted_at = NOW()
       │
       └── User clicks "Maybe Later"
               → Invitation stays 'pending', banner dismissed locally
```

### Checking Eligibility

**Endpoint:** `POST /api/vip/check-eligibility`

```json
Request: { "user_id": "uuid" }

Response (eligible):
{
  "eligible": true,
  "annualSpend": 310000,
  "annualPurchases": 22,
  "meetsSpendCriteria": true,
  "meetsPurchaseCriteria": true,
  "invitation_sent": true
}
```

Eligibility uses **OR logic**: meets spend criteria OR meets purchase criteria is sufficient.

### Accepting an Invitation

**Endpoint:** `POST /api/vip/accept-invitation`

```json
Request: { "invitation_id": "uuid" }
```

Sets:
- `vip_invitations.status = 'accepted'`
- `vip_invitations.accepted_at = NOW()`
- `profiles.tier = 'vip'`
- `profiles.is_vip_invited = TRUE`
- `profiles.vip_invite_type = 'criteria'` or `'manual'`

### RLS Policies on `vip_invitations`

| Operation | Policy |
|---|---|
| `SELECT` | User can only read their own invitation |
| `UPDATE` | User can only update their own `pending` invitation |
| `INSERT` | Service role only (never from frontend) |

---

## 11. Product Visibility by Tier

### Visibility Matrix

| Product Type | Regular | Loyal | Premium | VIP |
|---|---|---|---|---|
| Standard public product | ✅ | ✅ | ✅ | ✅ |
| In early access (Loyal window) | ❌ | ✅ | ✅ | ✅ |
| In early access (Premium window) | ❌ | ❌ | ✅ | ✅ |
| In early access (VIP window) | ❌ | ❌ | ❌ | ✅ |
| VIP Exclusive (`is_vip_exclusive`) | ❌ | ❌ | ❌ | ✅ |

### Where Filtering Is Applied

| Location | Function |
|---|---|
| Homepage (Best Sellers, New Arrivals, Collection Highlights) | `filterProductsByTier()` |
| Category pages | `filterProductsByTier()` |
| Search results | `filterProductsByTier()` |
| Product detail pages | `canAccessProduct()` → redirect if no access |
| Wishlist | Filtered at fetch time |

### Server-Side Enforcement

```ts
// In every product listing server component
const userTier = profile?.tier || null;
const products = await getNewArrivals(userTier, 6);
// → Internally calls filterProductsByTier(products, userTier)
```

---

## 12. Pricing & Discounts by Tier

### Member Discount (Premium + VIP)

Premium and VIP members receive **10% off** their entire order at checkout.

```ts
// Applied in POST /api/checkout/create-order
const isMember = userTier === 'premium' || userTier === 'vip';
const subtotal = isMember
  ? Math.round(regularSubtotal * 0.9)
  : regularSubtotal;

const appliedTierDiscount = regularSubtotal - subtotal;
// Stored in orders.applied_tier_discount
```

**Shown to customer as:**
- Pre-checkout: Private pricing displayed (blurred/hidden for lower tiers)
- Order summary: "Member Tier Discount" line item
- Order confirmation email: Discount line visible

### Private Pricing

Premium and VIP members have `hasPrivatePricing: true`. This flag controls whether exclusive pricing labels and blurred prices are shown to lower-tier users on the PDP.

---

## 13. Shipping Benefits by Tier

### Nepal (Domestic)

| Tier | Shipping Cost |
|---|---|
| Regular | Standard rate |
| Loyal | Standard rate |
| Premium | **Free** |
| VIP | **Free** |

### International

| Tier | Economy | Express |
|---|---|---|
| Regular | Paid (weight-based) | Paid |
| Loyal | Paid | Paid |
| Premium | Reduced | Paid |
| VIP | **Free** | Paid |

The `calculateShipping()` function in `src/lib/constants/shipping.ts` checks `tier` and applies the correct rate.

---

## 14. Stock & Special Orders by Tier

### Out-of-Stock Purchasing

Premium and VIP members can purchase items with `stock_quantity = 0`. These become **Special Orders**.

**Function:** `canPurchaseProduct(stockQuantity, userTier)`

```ts
// File: src/lib/orders/can-purchase-product.ts
canPurchaseProduct(0, 'regular')  → { canPurchase: false,  reason: 'Out of stock' }
canPurchaseProduct(0, 'loyal')    → { canPurchase: false,  reason: 'Out of stock' }
canPurchaseProduct(0, 'premium')  → { canPurchase: true,   reason: 'Special order' }
canPurchaseProduct(0, 'vip')      → { canPurchase: true,   reason: 'Special order' }
```

**Result on order:**
- `orders.is_special_order = true`
- `order_items.was_out_of_stock = true`
- Fulfillment timeline: **2–3 weeks**
- Different email template sent to customer

---

## 15. Frontend UI Components

### `TierBadge`

**File:** `src/components/tiers/TierBadge.tsx`

Displays the user's current tier with icon and label.

```tsx
<TierBadge tier="premium" size="md" showIcon={true} />
```

| Prop | Type | Default | Options |
|---|---|---|---|
| `tier` | `TierName` | required | `regular`, `loyal`, `premium`, `vip` |
| `size` | `'sm' \| 'md' \| 'lg'` | `'md'` | — |
| `showIcon` | `boolean` | `true` | — |

**Visual design:**
```
Regular:  Award icon,    grey (#888888),   bg #f5f3ef
Loyal:    Star icon,     grey (#6B7280),   bg #f5f3ef
Premium:  Sparkles icon, gold (#9c7f43),   bg #faf8f5
VIP:      Crown icon,    dark (#252220),   bg white
```

---

### `TierProgress`

**File:** `src/components/tiers/TierProgress.tsx`

Shows current → next tier progress bar with spend and purchase stats.

```tsx
<TierProgress
  currentTier="loyal"
  nextTier="premium"
  progressPercentage={42}
  amountNeeded={48000}
  purchasesNeeded={4}
  currentSpend={22000}
  currentPurchases={2}
/>
```

**Visual:**
- Two `TierBadge` components with an arrow between them
- Animated gold progress bar (Framer Motion, 1s ease)
- Grid showing: Annual Spend | Purchases
- "X amount to go" / "X more needed" hints

---

### `TierBenefitsDrawer`

**File:** `src/components/tiers/TierBenefitsDrawer.tsx`

Slide-in drawer showing all tier benefits for comparison.

---

### `TierBenefitsSection` / `TierBenefitsShowcase`

**Files:** `src/components/tiers/TierBenefitsSection.tsx`, `TierBenefitsShowcase.tsx`

Public-facing benefits display on the `/tiers` page.

---

### `TierWarning`

**File:** `src/components/tiers/TierWarning.tsx`

Warning shown to users about expiring tier status (e.g., annual spend dropping below threshold).

---

### `TierBenefitsDrawer` (triggered from Navbar)

Accessible from the mega menu on the desktop navbar. Opens the tier benefits comparison drawer.

---

### `VipInvitationBanner`

**File:** `src/components/vip/VipInvitationBanner.tsx`

Full-width dark banner displayed when user has a pending VIP invitation.

```tsx
<VipInvitationBanner
  invitationType="criteria"   // or "manual"
  onAccept={handleAccept}
  onDecline={handleDecline}
/>
```

**Visual:**
- Dark `#252220` background with gold blur orbs
- Crown icon with gold gradient circle
- Shows: 15% discount, Exclusive early access, Private appointments
- Two buttons: "Accept Invitation" (white) + "Maybe Later" (outline)

---

### `ProfileTierSection`

**File:** `src/components/profile/ProfileTierSection.tsx`

Shown on the customer profile page. Displays:
- Current tier badge
- Progress bar toward next tier
- Current spend and purchase stats
- VIP invitation banner (if pending)

---

## 16. API Endpoints Reference

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `GET` | `/api/tiers/current` | Signed-in | Current tier + spend stats |
| `GET` | `/api/tiers/progress` | Signed-in | Progress % toward next tier |
| `GET` | `/api/tiers/benefits` | Signed-in | Benefits for current tier |
| `GET` | `/api/tiers/all` | Public | All tier benefits for display |
| `POST` | `/api/vip/check-eligibility` | Service/Admin | Check if user qualifies for VIP |
| `POST` | `/api/vip/accept-invitation` | Signed-in | Accept a pending VIP invitation |

### `GET /api/tiers/current` Response

```json
{
  "success": true,
  "data": {
    "tier": "loyal",
    "annual_spend": 22000,
    "lifetime_spend": 45000,
    "purchase_count": 5,
    "annual_purchase_count": 3,
    "next_tier": "premium",
    "amount_needed": 48000,
    "purchases_needed": 3,
    "tier_anniversary": "2025-03-15T00:00:00.000Z"
  }
}
```

### `GET /api/tiers/progress` Response

```json
{
  "success": true,
  "data": {
    "current_tier": "loyal",
    "next_tier": "premium",
    "progress_percentage": 31,
    "amount_needed": 48000,
    "purchases_needed": 3,
    "current_spend": 22000,
    "current_purchases": 3
  }
}
```

### `GET /api/tiers/benefits` Response

```json
{
  "success": true,
  "data": {
    "tier": "premium",
    "display_name": "Elite",
    "benefits": {
      "early_access_hours": 48,
      "discount_percentage": 10,
      "has_free_tailoring": true,
      "has_vip_appointments": false,
      "has_private_pricing": true
    },
    "description": "48-hour early access, 10% member pricing, and free tailoring"
  }
}
```

---

## 17. Admin Tier Management

### View VIP Candidates

**Admin route:** `/admin/customers` (with VIP tab)

Shows all users who qualify for VIP but haven't been invited yet, ordered by annual spend.

**DB function:** `get_vip_candidates()` returns users with:
- `annual_purchases >= 20` AND `annual_spend >= 300,000`
- `is_vip_invited = FALSE`
- `role = 'customer'`

### Promote to VIP

**API:** `POST /api/admin/vip` (or via admin customers UI)

```ts
// TypeScript
await promoteToVip(userId, 'manual');
// Sets tier='vip', is_vip_invited=TRUE, vip_invite_type='manual'
```

### Revoke VIP

```ts
await revokeVip(userId);
// Sets is_vip_invited=FALSE
// Recalculates tier from purchase history
// Clears vip_invite_type
```

### View Customer Tier in Admin

The `TierBadge` component is reused in admin customer and order views to show each customer's tier at a glance.

---

## 18. Tier Progress Calculation

The progress percentage shown in `TierProgress` is calculated differently per tier transition:

### Regular → Loyal (AND condition)

```
spendProgress    = min(100, lifetimeSpend / 10,000 × 100)
purchaseProgress = min(100, purchaseCount / 2 × 100)
progressPct      = min(spendProgress, purchaseProgress)
```
Both must be satisfied → use the lower value.

### Loyal → Premium (AND condition)

```
spendProgress    = min(100, annualSpend / 70,000 × 100)
purchaseProgress = min(100, annualPurchaseCount / 6 × 100)
progressPct      = min(spendProgress, purchaseProgress)
```

### Premium → VIP (OR condition)

```
spendProgress    = min(100, annualSpend / 300,000 × 100)
purchaseProgress = min(100, annualPurchaseCount / 20 × 100)
progressPct      = max(spendProgress, purchaseProgress)
```
Only one needs to be satisfied → use the higher value.

### VIP (highest tier)

```
progressPct = 100
```

---

## 19. Full System Flow Diagram

```
NEW CUSTOMER SIGNS UP
       │
       ▼
   tier = 'regular'
   purchase_count = 0
   lifetime_spend = 0

       │  Places order, payment succeeds
       ▼
   DB TRIGGER fires
   ─────────────────
   Recalculate stats:
   • lifetime_purchases
   • lifetime_spend
   • annual_purchases (rolling 12 months)
   • annual_spend (rolling 12 months)
   • Set tier_anniversary_date (first order)

   Call calculate_user_tier()
   ──────────────────────────
   VIP (invited)?        → 'vip'
   Annual: ≥20 OR ≥300k? → 'vip'  → create vip_invitations
   Annual: ≥6 AND ≥70k?  → 'premium'
   Lifetime: ≥2 AND ≥10k?→ 'loyal'
   else                  → 'regular'

   Update profiles.tier
       │
       ▼
   TIER BENEFITS UNLOCK
   ─────────────────────
   regular  → standard access
   loyal    → 24h early access
   premium  → 48h early access + 10% off + free tailoring + OOS purchase
   vip      → first access + all elite + appointments + exclusives + free intl shipping

       │   Customer views their profile
       ▼
   TierProgress component shows current stats
   TierBenefitsDrawer shows unlocked benefits

       │   Customer has pending VIP invitation
       ▼
   VipInvitationBanner shown
   Customer clicks "Accept Invitation"
       │
       ▼
   POST /api/vip/accept-invitation
   → profiles.tier = 'vip'
   → profiles.is_vip_invited = TRUE
   → vip_invitations.status = 'accepted'
       │
       ▼
   FULL VIP ACCESS UNLOCKED
   • Gold-exclusive products visible
   • Private appointment booking enabled
   • First 48h of every drop: VIP window
```

---

## Quick Reference

### Tier Internal Names vs Display Names

| Internal | Display | Used In |
|---|---|---|
| `regular` | Regular | UI badges, API responses |
| `loyal` | Loyal | UI badges, API responses |
| `premium` | **Elite** | UI badges, marketing copy |
| `vip` | **Gold** | UI badges, marketing copy |

### Key Constants

```ts
// From tier-rules.ts
TIER_HIERARCHY = { regular: 1, loyal: 2, premium: 3, vip: 4 }

// Early access window (from filter-by-tier.ts)
VIP window:     T+0h  → T+48h   (48 hours exclusive)
Premium window: T+48h → T+96h   (48 hours)
Loyal window:   T+96h → T+120h  (24 hours)
Public:         T+120h+

// Thresholds (from calculate_user_tier SQL function)
Loyal:   lifetime  ≥ 2 orders  AND  ≥ 10,000 NPR
Premium: annual    ≥ 6 orders  AND  ≥ 70,000 NPR
VIP:     annual    ≥ 20 orders  OR  ≥ 300,000 NPR  (or admin invite)
```

### Environment — Tier Columns in `profiles`

```
tier                  TEXT    'regular' | 'loyal' | 'premium' | 'vip'
is_vip_invited        BOOL    Manual VIP grant (permanent)
vip_invite_type       TEXT    'criteria' | 'manual'
lifetime_spend        DECIMAL All-time NPR
annual_spend          DECIMAL Rolling 12-month NPR
purchase_count        INT     All-time orders
annual_purchase_count INT     Rolling 12-month orders
tier_anniversary_date DATE    First order date
tier_updated_at       TSTZ    Last tier recalculation time
last_tier_check       DATE    Last date checked
```

---

**End of Document**
