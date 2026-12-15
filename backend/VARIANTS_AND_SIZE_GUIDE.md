# Variants & Size Guide — Complete Documentation

This document covers how product variants (size/color SKUs) and the size guide system work from database schema through admin management, frontend display, and customer interaction.

---

## Table of Contents

1. [Variants — Overview](#1-variants--overview)
2. [Variant Data Model](#2-variant-data-model)
3. [How Variants Are Created & Managed (Admin)](#3-how-variants-are-created--managed-admin)
4. [How Variants Appear on the Product Page (Frontend)](#4-how-variants-appear-on-the-product-page-frontend)
5. [Variants in the Wishlist](#5-variants-in-the-wishlist)
6. [Variants at Checkout](#6-variants-at-checkout)
7. [Variants in Orders](#7-variants-in-orders)
8. [The `has_sizes` Flag](#8-the-has_sizes-flag)
9. [Size Guide — Overview](#9-size-guide--overview)
10. [Size Guide Data Model](#10-size-guide-data-model)
11. [Templates — The Frozen Superset](#11-templates--the-frozen-superset)
12. [Per-Product Size Guide Configuration](#12-per-product-size-guide-configuration)
13. [Size Guide Validation Logic](#13-size-guide-validation-logic)
14. [Size Guide Admin API](#14-size-guide-admin-api)
15. [Size Guide on the Product Page (Frontend)](#15-size-guide-on-the-product-page-frontend)
16. [Size Guide on Product Duplicate](#16-size-guide-on-product-duplicate)
17. [RLS & Access Control](#17-rls--access-control)
18. [API Reference Summary](#18-api-reference-summary)

---

## 1. Variants — Overview

Every product can have multiple **variants**. A variant is a specific, purchasable combination of **color** and **size** for a product. It is the atomic unit of inventory — stock is tracked per variant, not per product.

```
Product: "Classic Navy Jumper"
  └─ Variant: Navy / S   — stock: 5
  └─ Variant: Navy / M   — stock: 10
  └─ Variant: Navy / L   — stock: 3
  └─ Variant: Cream / M  — stock: 7
```

Customers select a color then a size; the resulting pair maps to exactly one `product_variants` row. That row's UUID (`variant_id`) is what goes into the wishlist, order items, and inventory ledger.

---

## 2. Variant Data Model

### `product_variants` table

```sql
CREATE TABLE product_variants (
  id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  product_id    UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
  size          TEXT NOT NULL,
  color         TEXT NOT NULL,
  color_hex     TEXT NOT NULL,       -- hex code for UI color swatch e.g. '#1a1a2e'
  stock_quantity INT NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
  is_available  BOOLEAN NOT NULL DEFAULT true,
  sku           TEXT UNIQUE,         -- optional stock-keeping unit
  weight_grams  INT,                 -- per-variant weight override (NULL = use product weight)
  created_at    TIMESTAMPTZ DEFAULT NOW(),
  updated_at    TIMESTAMPTZ DEFAULT NOW()
);
```

### TypeScript type (`src/types/index.ts`)

```typescript
interface ProductVariant {
  id: string;
  size: string;
  color: string;
  color_hex: string;
  stock_quantity: number;
  is_available: boolean;
  sku: string | null;
}
```

### Admin-side variant type (`src/types/admin.ts`)

```typescript
interface ProductVariant {
  id: string;
  size: string;
  color: string;
  color_hex: string;
  stock_quantity: number;
  sku: string;
  weight_grams?: number | null;  // per-variant weight override
}
```

### Key column rules

| Column | Rule |
|---|---|
| `stock_quantity` | Never goes below 0 (DB CHECK constraint). Decremented on reservation, restored on release. |
| `is_available` | Manual toggle. `false` = blocked from checkout entirely, regardless of stock. |
| `color_hex` | Required, NOT NULL. Used for color swatches. Must be a valid hex code. |
| `sku` | Optional but unique when set. Cleared to `null` when a product is duplicated. |
| `weight_grams` | If set, overrides the parent product's `weight_grams` for shipping calculation. If null, falls back to product-level weight. |

---

## 3. How Variants Are Created & Managed (Admin)

**API:** `PATCH /api/admin/products/[id]`  
**File:** `src/app/api/admin/products/[id]/route.ts`

The admin product editor sends a single `PATCH` request with three separate lists for variant operations:

### Adding new variants (`variants_to_add`)

```typescript
variants_to_add: [
  {
    size: 'M',
    color: 'Cream',
    color_hex: '#F5F0E8',
    stock_quantity: 10,
    sku: 'JUMPER-CREAM-M',
    weight_grams: 450,  // optional override
  }
]
```

These are inserted directly into `product_variants` with a fresh `id`. No ledger entry is written for initial stock — inventory tracking begins from the first `reserve` or `set_variant_stock` call.

### Updating existing variants (`variants_to_update`)

```typescript
variants_to_update: [
  {
    id: '<variant-uuid>',
    size: 'L',
    stock_quantity: 15,     // changing stock triggers set_variant_stock()
    color_hex: '#1a1a2e',
  }
]
```

**Stock changes are special:** when `stock_quantity` is included in an update, the API calls the `set_variant_stock()` SQL RPC instead of updating the column directly. This writes an `adjustment` ledger entry in `inventory_movements`.

```typescript
// Admin route code
await serviceClient.rpc('set_variant_stock', {
  p_variant_id: variant.id,
  p_new_qty: variant.stock_quantity,
  p_reason: 'adjustment',
  p_note: 'Admin product editor update',
});
```

After that, the other fields (size, color, color_hex, sku, weight_grams) are updated in a separate direct `UPDATE`.

### Deleting variants (`variants_to_delete`)

```typescript
variants_to_delete: ['<variant-uuid-1>', '<variant-uuid-2>']
```

Deletes the rows from `product_variants`. FK cascade rules handle child rows:
- `inventory_movements.variant_id` → `ON DELETE CASCADE` (ledger history is deleted too)
- `wishlist_items.variant_id` → `ON DELETE CASCADE`
- `order_items.variant_id` → `ON DELETE SET NULL` (order history is preserved, variant reference nulled)

### Weight validation

Both `variants_to_add` and `variants_to_update` validate `weight_grams`:
- Must be an integer between 1 and 20,000.
- `null` or empty string is accepted (falls back to product-level weight).
- Anything else returns HTTP 400.

---

## 4. How Variants Appear on the Product Page (Frontend)

**Data fetched by:** `getProductBySlug()` in `src/lib/api/products.ts`

All variants for a product are fetched in a single query alongside images:

```typescript
variants: product_variants(
  id,
  size,
  color,
  color_hex,
  stock_quantity,
  is_available,
  sku
)
```

### Color swatch logic

The product page renders one color swatch per unique color found in the variants array. When a color swatch is clicked:
1. The selected color updates state.
2. The size options re-render, showing only sizes available in that color (and marking out-of-stock sizes).
3. Product images filter to show only images where `color_name` matches the selected color.

### Size selector logic

Sizes are rendered from the variants filtered by the currently selected color. Each size button shows:
- **Available:** `is_available = true` AND `stock_quantity > 0`
- **Out of stock:** `is_available = true` AND `stock_quantity = 0` (shown but disabled; Premium/VIP can still add)
- **Hidden/blocked:** `is_available = false` (completely excluded from UI)

### Image-variant relationship

Product images have a `color_name` column that links them to a specific variant color. When a customer switches color, the image gallery filters to show only images with that `color_name`. If no images match the selected color, all images are shown as a fallback.

---

## 5. Variants in the Wishlist

### Adding to wishlist

When a customer clicks "Add to Wishlist" on the product page, the `variant_id` of the currently selected variant is stored alongside `product_id` in `wishlist_items`.

```typescript
// WishlistButton.tsx
await addToWishlist({
  id: variantId || productId,
  variant_id: variantId,
  product_id: productId,
  size: selectedSize,
  color: selectedColor,
  quantity: 1,
});
```

The `isInWishlist()` check uses `variant_id` as the primary identifier — the same product in a different size/color is a different wishlist entry.

### Changing variant in wishlist (size/color swap)

**API:** `PATCH /api/wishlist/variant`  
**File:** `src/app/api/wishlist/variant/route.ts`

Customers can change the size or color of a wishlist item without removing it and re-adding.

```typescript
// Request body
{
  wishlist_item_id: '<wishlist-row-uuid>',
  new_variant_id: '<new-variant-uuid>'
}
```

**Validation chain:**
1. Auth check — must be logged in.
2. Wishlist item must exist and belong to the requesting user.
3. New variant must exist in `product_variants`.
4. New variant must belong to the **same product** — cross-product swaps are rejected with `INVALID_VARIANT`.
5. Same variant — rejected with `SAME_VARIANT` (no-op).
6. Stock check — new variant must have `is_available = true` AND `stock_quantity >= 1`.

**Two outcomes:**

| Scenario | What happens |
|---|---|
| New variant not yet in wishlist | `variant_id` and `updated_at` are updated on the existing row. Quantity resets to 1. |
| New variant already in wishlist | **Merge:** quantities are summed (capped at `stock_quantity`), old row is deleted, existing row is updated with combined quantity. |

The merge cap formula:
```typescript
const combinedQuantity = Math.min(
  existingItem.quantity + currentItem.quantity,
  newVariant.stock_quantity
);
```

---

## 6. Variants at Checkout

**File:** `src/app/api/checkout/create-order/route.ts`

At checkout, the server never trusts client-sent price, name, color, or size. It always re-fetches from the DB:

```typescript
// Guest path: rebuild every field from DB
const { data: dbVariants } = await supabaseService
  .from('product_variants')
  .select(`
    id,
    product_id,
    color,
    size,
    weight_grams,
    products!inner (name, base_price, weight_grams, images)
  `)
  .in('id', variantIds);
```

For signed-in users, items come from the `wishlist_items` table with a joined `product_variants!inner` — the same DB-authoritative data.

Each `order_item` row stores:
- `variant_id` — FK to `product_variants`
- `variant_details` — human-readable string e.g. `"Navy / M"` (denormalized for order history preservation)
- `unit_price` — price at time of purchase
- `quantity`

The `variant_details` string is generated as:
```typescript
function formatVariantDetails(color: string, size?: string): string {
  return size ? `${color} / ${size}` : color;
}
```

### Weight resolution for shipping

```typescript
const weight = variant.weight_grams ?? product.weight_grams ?? null;
```

The variant-level `weight_grams` takes precedence. If null, the product-level weight is used. Both can be null — the shipping calculation handles that case with a default.

---

## 7. Variants in Orders

### In `order_items` table

| Column | Value |
|---|---|
| `variant_id` | UUID of `product_variants` row (nullable — SET NULL if variant deleted) |
| `variant_details` | `"Color / Size"` string — preserved even if variant is later deleted |
| `product_name` | Product name at time of order — preserved even if product is later renamed |

This denormalization means order history is never broken by future variant or product changes.

### In the admin order view

The admin order detail page parses `variant_details` to extract size and color for display. The parser handles both `"Color / Size"` and `"Size / Color"` orderings by checking common size labels (XS, S, M, L, XL, etc.) to determine which part is size and which is color.

---

## 8. The `has_sizes` Flag

Products have a `has_sizes` boolean on the `products` table (default `true`).

| Value | Meaning |
|---|---|
| `true` | Product has size variants (S, M, L, XL, etc.) — size selector is shown |
| `false` | Product is one-size or size is not applicable (e.g. some accessories) — size selector is hidden |

When `has_sizes = false`:
- The product page skips the size selector UI.
- Variants may still exist (for different colors), but `size` values are typically `"FREE SIZE"` or `"ONE SIZE"`.
- Checkout still uses `variant_id` normally.

---

## 9. Size Guide — Overview

The size guide system lets admins attach a measurement chart to any product. Customers can view it on the product page as a modal with an interactive table showing measurements per body part per size.

The system has two layers:

```
size_guide_templates          (global — admin creates once, frozen forever)
       │
       └─ product_size_guides (per product — admin configures which sizes/body parts
                                to show and fills in the actual measurements)
```

A template defines the **universe of possible sizes and body parts**. A product size guide is a **subset** of a template, with actual measurement values filled in.

---

## 10. Size Guide Data Model

### `size_guide_templates` table

```sql
CREATE TABLE size_guide_templates (
  id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name        TEXT NOT NULL UNIQUE,
  description TEXT,
  sizes       JSONB NOT NULL DEFAULT '[]',  -- e.g. ["XS","S","M","L","XL","XXL"]
  body_parts  JSONB NOT NULL DEFAULT '[]',  -- e.g. ["Length","Chest","Shoulder","Sleeve Length"]
  is_frozen   BOOLEAN NOT NULL DEFAULT true,
  created_at  TIMESTAMPTZ DEFAULT now(),
  updated_at  TIMESTAMPTZ DEFAULT now()
);
```

### `product_size_guides` table

```sql
CREATE TABLE product_size_guides (
  id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  product_id         UUID NOT NULL UNIQUE REFERENCES products(id) ON DELETE CASCADE,
  template_id        UUID NOT NULL REFERENCES size_guide_templates(id) ON DELETE RESTRICT,
  is_enabled         BOOLEAN NOT NULL DEFAULT false,
  selected_sizes     JSONB NOT NULL DEFAULT '[]',       -- subset of template sizes
  selected_body_parts JSONB NOT NULL DEFAULT '[]',      -- subset of template body_parts
  measurements       JSONB NOT NULL DEFAULT '{}',       -- MeasurementMatrix
  unit               TEXT NOT NULL DEFAULT 'inches',    -- 'inches' or 'cm'
  created_at         TIMESTAMPTZ DEFAULT now(),
  updated_at         TIMESTAMPTZ DEFAULT now()
);
```

One product can have **at most one** size guide row (`UNIQUE` on `product_id`).

### `MeasurementMatrix` type

```typescript
// { [bodyPart]: { [size]: value } }
type MeasurementMatrix = Record<string, Record<string, string>>;

// Example:
{
  "Chest":    { "S": "38", "M": "40", "L": "42" },
  "Shoulder": { "S": "16.5", "M": "17", "L": "17.5" },
  "Length":   { "S": "27", "M": "28", "L": "29" }
}
```

Values are stored as strings to support ranges (e.g. `"40-42"`) and special values (e.g. `"—"` for not applicable).

---

## 11. Templates — The Frozen Superset

Templates are created **once** and are **permanently frozen** — their `sizes` and `body_parts` arrays can never be changed after creation. This protects data integrity: if 50 products are using a template, changing the template's sizes would silently invalidate all their measurement matrices.

### Frozen enforcement — two layers

**1. Database trigger** (`prevent_frozen_template_mutation`):

```sql
CREATE OR REPLACE FUNCTION prevent_frozen_template_mutation()
RETURNS TRIGGER AS $$
BEGIN
  IF OLD.is_frozen = true THEN
    IF NEW.sizes IS DISTINCT FROM OLD.sizes THEN
      RAISE EXCEPTION 'Cannot modify sizes on a frozen size guide template...';
    END IF;
    IF NEW.body_parts IS DISTINCT FROM OLD.body_parts THEN
      RAISE EXCEPTION 'Cannot modify body parts on a frozen size guide template...';
    END IF;
  END IF;
  NEW.updated_at = now();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;
```

**2. API-level guard** (`PATCH /api/admin/size-guide-templates/[id]`):

```typescript
if (body.sizes !== undefined) {
  if (JSON.stringify(currentTemplate.sizes) !== JSON.stringify(body.sizes)) {
    return NextResponse.json({ error: 'Sizes cannot be added or removed from a frozen template...' }, { status: 400 });
  }
}
```

Both layers independently enforce immutability. The API guard fires first; the trigger is a safety net.

### What CAN be edited on a template

Only `name` and `description` are mutable. These are cosmetic metadata changes that do not affect any product's measurement data.

### Deleting a template

A template can only be deleted if **zero products** reference it. The DELETE endpoint checks:

```typescript
const { count: productCount } = await supabase
  .from('product_size_guides')
  .select('id', { count: 'exact', head: true })
  .eq('template_id', id);

if (productCount > 0) {
  return NextResponse.json({
    error: `Cannot delete template. It is currently assigned to ${productCount} product(s).`
  }, { status: 409 });
}
```

The FK constraint `ON DELETE RESTRICT` on `product_size_guides.template_id` also prevents deletion at the DB level.

### Seeded default templates

Two templates are pre-seeded in migration `20260927140000`:

**Upper Body Standard**
- Sizes: `XS, S, M, L, XL, XXL`
- Body parts: `Length, Chest, Shoulder, Sleeve Length, Bicep, Neck, Hem Width`

**Bottoms Standard**
- Sizes: `30, 31, 32, 33`
- Body parts: `Waist, Inseam, Hip`

---

## 12. Per-Product Size Guide Configuration

Each product's size guide is configured independently and stored in `product_size_guides`. An admin can:

1. **Choose a template** — sets the superset of allowed sizes and body parts.
2. **Select a subset of sizes** — e.g. show only M, L, XL from the template's full range.
3. **Select a subset of body parts** — e.g. show only Chest and Shoulder, not all 7.
4. **Fill in measurement values** — a matrix of `{ bodyPart: { size: value } }`.
5. **Set the unit** — `"inches"` or `"cm"`.
6. **Enable or disable** — `is_enabled = false` hides the size guide from customers even if data exists.

### Saving via the admin product editor

The size guide config is part of the `UpdateProductRequest` body sent to `PATCH /api/admin/products/[id]`:

```typescript
size_guide: {
  template_id: '<uuid>',
  is_enabled: true,
  selected_sizes: ['S', 'M', 'L'],
  selected_body_parts: ['Chest', 'Shoulder', 'Length'],
  measurements: {
    Chest:    { S: '38', M: '40', L: '42' },
    Shoulder: { S: '16.5', M: '17', L: '17.5' },
    Length:   { S: '27', M: '28', L: '29' },
  },
  unit: 'inches',
}
```

The API upserts the row (insert if new, update if existing) using `ON CONFLICT (product_id)`.

### Setting size guide to null

```typescript
size_guide: null
```

This does NOT delete the row. It sets `is_enabled = false`, preserving the measurement data. The size guide link disappears from the product page.

---

## 13. Size Guide Validation Logic

**File:** `src/lib/size-guide/validation.ts`  
**Function:** `validateProductSizeGuide(input)`

Every save to `product_size_guides` goes through this validation layer before the DB write. It:

1. **Fetches the template** from the DB to get the authoritative `sizes` and `body_parts` arrays.
2. **Validates selected_sizes** — every size must exist in `template.sizes`. Unknown sizes are rejected.
3. **Validates selected_body_parts** — every body part must exist in `template.body_parts`. Unknown parts are rejected.
4. **Enforces minimums when enabled** — if `is_enabled = true`, at least one size and one body part must be selected.
5. **Preserves template ordering** — selected sizes and body parts are reordered to match the template's canonical order (e.g. template has `["XS","S","M","L","XL","XXL"]`, admin sends `["L","S","XL"]` → stored as `["S","L","XL"]`).
6. **Sanitizes the measurement matrix** — strips measurements for body parts or sizes not in the selected subsets.

```typescript
// Ordering is enforced
const orderedSizes = templateSizes.filter(s => rawSelectedSizes.includes(s));
const orderedBodyParts = templateBodyParts.filter(p => rawSelectedBodyParts.includes(p));

// Matrix is stripped of unselected keys
for (const [bodyPart, sizeMap] of Object.entries(rawMeasurements)) {
  if (!orderedBodyParts.includes(bodyPart)) continue; // drop unselected body part
  sanitizedMeasurements[bodyPart] = {};
  for (const [size, val] of Object.entries(sizeMap)) {
    if (orderedSizes.includes(size)) {  // only keep selected sizes
      sanitizedMeasurements[bodyPart][size] = val.trim();
    }
  }
}
```

If validation fails, the API returns HTTP 400 with a descriptive error message. The DB write never happens.

---

## 14. Size Guide Admin API

### Templates

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/admin/size-guide-templates` | List all templates with `product_count` (how many products use each) |
| `POST` | `/api/admin/size-guide-templates` | Create a new frozen template |
| `GET` | `/api/admin/size-guide-templates/[id]` | Get a single template with its assigned products |
| `PATCH` | `/api/admin/size-guide-templates/[id]` | Update `name` and/or `description` only |
| `DELETE` | `/api/admin/size-guide-templates/[id]` | Delete a template (only if no products reference it) |

### Product Size Guide

The size guide for a product is managed entirely through the main product editor endpoint:

| Method | Endpoint | Description |
|---|---|---|
| `PATCH` | `/api/admin/products/[id]` | Upsert or disable size guide via `size_guide` field in body |

The admin product detail `GET` returns the size guide in the response:

```typescript
// Response includes:
{
  ...productFields,
  size_guide: {
    id, product_id, template_id, is_enabled,
    selected_sizes, selected_body_parts,
    measurements, unit,
    template: { id, name, sizes, body_parts, is_frozen }
  }
}
```

---

## 15. Size Guide on the Product Page (Frontend)

**Component:** `src/components/products/SizeGuideModal.tsx`  
**Data source:** `getProductBySlug()` in `src/lib/api/products.ts`

### Fetching

The size guide is fetched server-side when the product detail page loads:

```typescript
const { data: sizeGuideData } = await supabase
  .from('product_size_guides')
  .select(`
    id, product_id, template_id, is_enabled,
    selected_sizes, selected_body_parts, measurements, unit,
    template: size_guide_templates (id, name, sizes, body_parts, is_frozen)
  `)
  .eq('product_id', productData.id)
  .maybeSingle();
```

Only shown to customers when `is_enabled = true`. The RLS policy on `product_size_guides` enforces this:
```sql
CREATE POLICY "Anyone can view active product size guides"
  ON product_size_guides FOR SELECT
  USING (is_enabled = true);
```

A disabled size guide returns `null` from `maybeSingle()` under the customer's RLS context.

### Trigger point

The size guide link appears in two places on the product page:
1. The `SizeSelectorDrawer` — a "Size Guide" link appears at the bottom of the drawer when `onOpenSizeGuide` prop is passed.
2. Direct link near the size selector on the product detail page.

Both open `SizeGuideModal` with `isOpen = true`.

### Modal behavior

The `SizeGuideModal` component:

- **Unit switcher:** Inches ↔ CM. Values are converted on-the-fly using multiplication/division by 2.54.
  - If stored unit is `cm` and user switches to `inches`: `value / 2.54`
  - If stored unit is `inches` and user switches to `cm`: `value * 2.54`
  - Rounded to 1 decimal place.
  - Non-numeric values (e.g. `"40-42"`, `"—"`) are shown as-is without conversion.

- **Selected size highlight:** If a size is currently selected on the product page, its column in the table is highlighted in gold and labeled "Selected".

- **Clickable size headers:** Clicking a size in the table header calls `onSelectSize(size)` — this updates the selected size on the product page (the modal doubles as a size picker).

- **How to measure tips:** A collapsible section showing measuring instructions for each displayed body part. Tips are defined in the component:

```typescript
const HOW_TO_MEASURE_TIPS: Record<string, string> = {
  Length:         'Measured straight down from the highest point of the shoulder seam...',
  Chest:          'Measured flat across the chest from armpit to armpit, then doubled.',
  Shoulder:       'Measured straight across the back from shoulder seam to shoulder seam.',
  'Sleeve Length':'Measured from the shoulder seam along the outer edge of the sleeve...',
  Bicep:          'Measured across the widest part of the upper arm...',
  Neck:           'Measured around the base of the neck where the collar sits.',
  'Hem Width':    'Measured straight across the bottom opening of the garment.',
  Waist:          'Measured flat across the top waistband of the garment, then doubled.',
  Inseam:         'Measured along the inner leg seam from the crotch point down...',
  Hip:            'Measured flat across the widest point of the hips/seat, then doubled.',
  Thigh:          'Measured flat across the leg at 1 inch below the crotch seam, then doubled.',
  'Leg Opening':  'Measured flat across the bottom hem of the leg opening.',
};
```

- **Material and fit notes:** Displayed in the modal header when present on the product.

- **Scroll lock:** `document.body.style.overflow = 'hidden'` while modal is open.

- **ESC to close:** Keyboard listener detects ESC key.

- **Portal rendering:** Rendered via `createPortal(…, document.body)` to escape any `overflow: hidden` parent containers.

---

## 16. Size Guide on Product Duplicate

**API:** `POST /api/admin/products/[id]/duplicate`  
**File:** `src/app/api/admin/products/[id]/duplicate/route.ts`

When an admin duplicates a product, the size guide is fully copied to the new product:

```typescript
if (sourceSizeGuide) {
  await serviceClient.from('product_size_guides').insert({
    product_id: newId,
    template_id: sourceSizeGuide.template_id,
    is_enabled: sourceSizeGuide.is_enabled,
    selected_sizes: sourceSizeGuide.selected_sizes,
    selected_body_parts: sourceSizeGuide.selected_body_parts,
    measurements: sourceSizeGuide.measurements,  // deep copy of JSONB
    unit: sourceSizeGuide.unit,
  });
}
```

This creates an **independent row** — editing the duplicate's measurements does not affect the original, and vice versa. Both products point to the same `template_id` (templates are shared), but their measurement matrices are separate rows.

---

## 17. RLS & Access Control

### `size_guide_templates`

| Operation | Who |
|---|---|
| SELECT | Anyone (public — templates are reference data) |
| INSERT / UPDATE / DELETE | Admin only (`profiles.role = 'admin'`) |

### `product_size_guides`

| Operation | Who |
|---|---|
| SELECT | Anyone, but **only rows where `is_enabled = true`** |
| INSERT / UPDATE / DELETE | Admin only |

The admin product API uses the **service role client** (`createServiceSupabaseClient`) for all writes to `product_size_guides`, bypassing RLS. The service role has unrestricted access, so disabled size guides can still be read and updated by admin.

---

## 18. API Reference Summary

### Variant APIs

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/admin/products/[id]` | Get product with full variant array |
| `PATCH` | `/api/admin/products/[id]` | Add/update/delete variants via `variants_to_add`, `variants_to_update`, `variants_to_delete` |
| `PATCH` | `/api/wishlist/variant` | Change variant of a wishlist item (with merge handling) |

### Size Guide APIs

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/admin/size-guide-templates` | List all templates |
| `POST` | `/api/admin/size-guide-templates` | Create new frozen template |
| `GET` | `/api/admin/size-guide-templates/[id]` | Get template + products using it |
| `PATCH` | `/api/admin/size-guide-templates/[id]` | Edit name/description only |
| `DELETE` | `/api/admin/size-guide-templates/[id]` | Delete if unused |
| `PATCH` | `/api/admin/products/[id]` | Upsert/disable product size guide via `size_guide` field |
| `GET` | `/api/admin/products/[id]` | Returns product with `size_guide` attached |

### Error Codes

| Code | Meaning |
|---|---|
| `VARIANT_NOT_FOUND` | Variant UUID does not exist in `product_variants` |
| `INVALID_VARIANT` | Variant exists but belongs to a different product |
| `SAME_VARIANT` | Attempting to swap to the already-selected variant |
| `OUT_OF_STOCK` | Variant is unavailable or has zero stock |
| `MERGE_FAILED` | DB error during wishlist item merge |
| `UPDATE_FAILED` | DB error during variant swap |
