# Bespoke Tailoring — Complete Documentation

This document covers the entire bespoke system: the public customer-facing page and inquiry form, the admin order management pipeline, all API endpoints, the database schema, email lifecycle, and every component involved.

---

## Table of Contents

1. [System Overview](#1-system-overview)
2. [Two Distinct Workflows](#2-two-distinct-workflows)
3. [Database Schema](#3-database-schema)
4. [Public Bespoke Page (`/bespoke`)](#4-public-bespoke-page-bespoke)
5. [Public Inquiry Form — Customer Flow](#5-public-inquiry-form--customer-flow)
6. [Public Inquiry API — `POST /api/bespoke`](#6-public-inquiry-api--post-apibespoke)
7. [Admin Bespoke Panel (`/admin/bespoke`)](#7-admin-bespoke-panel-adminbespoke)
8. [Admin Inquiry Tab](#8-admin-inquiry-tab)
9. [Admin Create Bespoke Order (`/admin/bespoke/create`)](#9-admin-create-bespoke-order-adminbespokecreate)
10. [Admin Create Order API — `POST /api/admin/bespoke-orders`](#10-admin-create-order-api--post-apiadminbespoke-orders)
11. [Admin Order List API — `GET /api/admin/bespoke-orders`](#11-admin-order-list-api--get-apiadminbespoke-orders)
12. [Admin Order Detail Page (`/admin/bespoke/[id]`)](#12-admin-order-detail-page-adminbespokeid)
13. [Admin Order Detail & Update API — `/api/admin/bespoke-orders/[id]`](#13-admin-order-detail--update-api--apiadminbespoke-ordersid)
14. [Bespoke Order Status Lifecycle](#14-bespoke-order-status-lifecycle)
15. [Customer Profile — `GET /api/profile/bespoke-orders`](#15-customer-profile--get-apiprofilebespoke-orders)
16. [Email Notifications — Full Reference](#16-email-notifications--full-reference)
17. [RLS Policies & Access Control](#17-rls-policies--access-control)
18. [Order Number Format](#18-order-number-format)
19. [Frontend Components Reference](#19-frontend-components-reference)
20. [FAQ Data](#20-faq-data)
21. [Types Reference](#21-types-reference)
22. [API Quick Reference](#22-api-quick-reference)

---

## 1. System Overview

Bespoke is a fully custom tailoring service offered at the Deana Harlandé atelier in Jhamsikhel, Lalitpur. It is entirely separate from the regular e-commerce product ordering flow:

- No cart, no variants, no Stripe — payment is handled in-person at the atelier.
- Starting price: **Rs. 20,000**. Turnaround: **7–12 days** with one fitting.
- Garments: suits, longcoats, jackets, shirts, trousers.
- Remote/international commissions accepted.

There are **two entry points** into the system:

| Path | Who | What |
|---|---|---|
| `/bespoke` → public inquiry form | Any visitor | Sends a consultation request to admin. No account required. |
| `/admin/bespoke/create` | Admin only | Admin creates a formal bespoke order and tracks it through production. |

---

## 2. Two Distinct Workflows

### Workflow A — Public Inquiry

```
Visitor fills form on /bespoke
        │
        ▼
POST /api/bespoke
        │
        ├── Insert into bespoke_inquiries table
        └── Admin receives email notification
                │
                ▼
        Admin reviews at /admin/bespoke → Inquiries tab
                │
                ▼
        Admin calls or contacts customer
                │
                ▼
        (optional) Admin creates formal bespoke order
```

### Workflow B — Admin Bespoke Order

```
Admin opens /admin/bespoke/create
        │
        ▼
Customer lookup (existing) or account creation (new)
        │
        ▼
POST /api/admin/bespoke-orders
        │
        ├── Insert into bespoke_orders (status = 'processing')
        ├── Customer gets confirmation email
        └── Admin gets notification email
                │
                ▼
        Atelier crafts the garment
                │
                ▼
        Admin updates status → 'finished'
        │   └── Customer gets "ready for pickup" email
        │
        ▼
        Customer collects at atelier
                │
                ▼
        Admin updates status → 'received'
        │   └── Customer gets "thank you" email
        │
        ▼
        (Optional: admin sends custom direct email at any time)
```

---

## 3. Database Schema

### `bespoke_inquiries` table

**Migration:** `20260918050638_create_bespoke_inquiries_table.sql`

```sql
CREATE TABLE public.bespoke_inquiries (
  id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  name           text NOT NULL,
  phone          text NOT NULL,
  preferred_date date NOT NULL,
  purpose        text NOT NULL,
  created_at     timestamptz NOT NULL DEFAULT now()
);
```

Simple append-only table. No status, no updates — inquiries are just read-only records for the admin. There is no concept of "responding" or "closing" an inquiry in the system.

| Column | Notes |
|---|---|
| `name` | Customer full name |
| `phone` | Phone number for follow-up |
| `preferred_date` | Date the customer requested for their consultation |
| `purpose` | Free-text description of garment interest |

**Indexes:** `created_at DESC`, `preferred_date`

---

### `bespoke_orders` table

**Migration:** `20260926120000_create_bespoke_orders_table.sql`

```sql
CREATE TABLE public.bespoke_orders (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  order_number TEXT NOT NULL UNIQUE,
  user_id      UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
  email        TEXT NOT NULL,
  phone        TEXT,
  bespoke_name TEXT NOT NULL,
  details      TEXT,
  total_price  NUMERIC NOT NULL,
  advance_paid NUMERIC NOT NULL DEFAULT 0,
  time_frame   DATE NOT NULL,
  status       TEXT NOT NULL DEFAULT 'processing'
               CHECK (status IN ('processing','finished','received','cancelled')),
  admin_notes  TEXT,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

| Column | Notes |
|---|---|
| `order_number` | Format `BK-YYYY-NNNN`, unique. Generated by SQL function. |
| `user_id` | FK to `profiles`. Nullable — `ON DELETE SET NULL` preserves order if customer is deleted. |
| `email` | Stored directly for email dispatch (not dependent on `user_id`). |
| `phone` | Copied from profile at creation time, or null. |
| `bespoke_name` | Name of the garment (e.g. "Double-Breasted Cashmere Overcoat"). |
| `details` | Measurements, fabric selection, styling notes. Free text, may be multi-line. |
| `total_price` | Agreed full price in NPR. |
| `advance_paid` | Advance received at commission. `0` to `total_price`. |
| `time_frame` | Promised completion/pickup date (ISO date). |
| `status` | `processing` → `finished` → `received` (or `cancelled` at any point). |
| `admin_notes` | Internal atelier notes — not visible to customer. |

**Remaining balance** is always computed as `total_price - advance_paid`. It is never stored directly.

**Indexes:** `user_id`, `order_number`, `status`, `created_at DESC`

---

### Order Number Generator Function

```sql
CREATE OR REPLACE FUNCTION public.generate_bespoke_order_number()
RETURNS TEXT LANGUAGE plpgsql AS $$
DECLARE
  year  TEXT;
  count INTEGER;
BEGIN
  year := TO_CHAR(NOW(), 'YYYY');
  SELECT COUNT(*) + 1 INTO count
  FROM public.bespoke_orders
  WHERE EXTRACT(YEAR FROM created_at) = EXTRACT(YEAR FROM NOW());
  RETURN 'BK-' || year || '-' || LPAD(count::TEXT, 4, '0');
END; $$;
```

Examples: `BK-2026-0001`, `BK-2026-0042`. Resets counter each calendar year.

---

## 4. Public Bespoke Page (`/bespoke`)

**File:** `src/app/bespoke/page.tsx`

The page includes rich SEO metadata and two JSON-LD structured data blocks:

- **BreadcrumbList:** Home → Bespoke Tailoring
- **FAQPage:** All 6 FAQ entries mapped to `Question`/`Answer` schema (aids Google rich results)

**Page component order:**

```
NavbarClient
BespokeHero          ← parallax 3-image hero with scroll-width expansion
BespokeIntro         ← centered editorial text, starting price, CTA to contact
BespokeImageGrid     ← two full-height editorial images (Suit + Designer Bespoke)
BespokeTestimonials  ← video testimonials carousel (2 clients)
BespokeFAQ           ← accordion FAQ
BespokeContact       ← inquiry form (id="bespoke-contact")
Footer
```

The `BespokeCraftsmanship` section exists but is commented out in the page.

---

## 5. Public Inquiry Form — Customer Flow

**Component:** `src/components/bespoke/BespokeContact.tsx`

This form is accessible to **all visitors** — no account or login required. It sits at the bottom of the bespoke page under section `id="bespoke-contact"`. Both the hero "Book a consultation" button and the intro CTA scroll to this section.

### Fields

| Field | Type | Required | Notes |
|---|---|---|---|
| Full Name | Text | Yes | Trimmed, cannot be empty string |
| Phone Number | Tel | Yes | Trimmed, cannot be empty string |
| Preferred Consultation Date | Date | Yes | Min = today |
| Garment of Interest & Details | Textarea | Yes | Placeholder: "Suit, tailored longcoat, jacket, shirt, or pants..." |

### Submission

- Posts to `POST /api/bespoke`
- On success: shows a branded success box — *"Inquiry Received. Thank you for your consultation request. Our team will contact you shortly."*
- On error: shows the error message plus an Instagram DM fallback link `@deanaharlande`
- Submit button shows "Submitting..." during loading and "Inquiry Sent" (disabled) after success
- Instagram DM button appears alongside submit as an alternative contact method

---

## 6. Public Inquiry API — `POST /api/bespoke`

**File:** `src/app/api/bespoke/route.ts`

**Auth required:** None (public, no authentication check)

### Request body

```json
{
  "name": "Arman Shrestha",
  "phone": "+977 98XXXXXXXX",
  "date": "2026-02-15",
  "purpose": "Looking for a bespoke suit for my wedding. Interested in a classic single-breasted with peak lapels."
}
```

### Processing

1. Validate all four fields are present and non-empty after trim (400).
2. Insert into `bespoke_inquiries` via service role client (bypasses RLS).
3. Send admin notification email via `adminBespokeInquiryEmail()`.
4. Return success with the created inquiry row.

Email failures are caught and logged — they never fail the request.

### Response

```json
{
  "success": true,
  "message": "Inquiry submitted successfully",
  "inquiry": { "id": "...", "name": "...", "phone": "...", "preferred_date": "...", "purpose": "...", "created_at": "..." }
}
```

---

## 7. Admin Bespoke Panel (`/admin/bespoke`)

**File:** `src/app/admin/bespoke/page.tsx` (server component)  
**Client shell:** `src/components/admin/bespoke/BespokePageClient.tsx`  
**Sidebar:** Admin → Bespoke (Scissors icon)

The page is a two-tab interface controlled by the `?tab=` URL param:

| Tab | Content |
|---|---|
| **Sales & Orders** (default) | Active bespoke order production tracking |
| **Inquiries** | Public consultation form submissions |

### Server-side data fetched

- Inquiry stats: total count, upcoming count (`preferred_date >= today`), this-month count
- Paginated inquiry list (filtered by search and date)

### Client-side data fetched (React Query)

- Bespoke orders list from `GET /api/admin/bespoke-orders` — includes pagination, status filter, text search
- `staleTime: 30 seconds`

### Stats computed client-side from orders

- Total orders, in-crafting count, ready-for-pickup count
- Total revenue (sum of `total_price`), total outstanding balance (sum of `remaining`)

### "Create Bespoke Order" button

Top-right gold button linking to `/admin/bespoke/create`.

---

## 8. Admin Inquiry Tab

**Components:** `BespokeStats`, `BespokeFilters`, `BespokeInquiriesTable`, `BespokeDetailModal`

### Stats card (`BespokeStats`)

Three cards: Total Inquiries | Upcoming Dates | This Month

### Filters (`BespokeFilters`)

| Filter | Mechanism |
|---|---|
| Search (name/phone) | 300ms debounced, pushes `?search=` to URL |
| Preferred Date | Date picker, pushes `?date=` to URL |

Filters reset to page 1 on change. "Clear" button appears when any filter is active.

### Inquiries table (`BespokeInquiriesTable`)

**Desktop:** table with columns: Customer (name + phone clickable as `tel:` link), Preferred Date (amber badge), Purpose (italic quote), Submitted (date + time), View button.

**Mobile:** cards showing name, phone, preferred date badge, purpose quote, "View Full Inquiry" button.

Clicking any row opens `BespokeDetailModal`.

### Detail modal (`BespokeDetailModal`)

Dark-header modal showing:
- Customer name, phone (clickable), preferred date, submitted timestamp
- Full purpose text in a styled box

No edit/update actions — inquiries are read-only. Closing is the only action.

---

## 9. Admin Create Bespoke Order (`/admin/bespoke/create`)

**Files:** `src/app/admin/bespoke/create/page.tsx` + `src/components/admin/bespoke/CreateBespokeOrderForm.tsx`

A three-step form with a live summary sidebar.

### Step 1 — Client Identification

Admin enters client email and clicks "Check Client". The form calls `GET /api/admin/customers?email=…`.

**Existing customer:** Shows a card with name, tier badge, lifetime spend. No password needed.

**New customer:** Shows a "New Client" card. A random strong password is auto-generated (admin can change it). The password will be used to create a Supabase auth account. Customer receives login instructions in their confirmation email.

An inline email editor (pencil icon) lets admin fix a typo in the email without restarting the lookup.

### Step 2 — Garment Specifications

| Field | Required | Notes |
|---|---|---|
| Bespoke Item / Garment Title | Yes | The name shown on all emails and order tracking |
| Measurements, Fabric & Styling | No | Multi-line free text |
| Promised Completion Date | Yes | Min = today, customer notified around this date |

### Step 3 — Pricing

| Field | Required | Validation |
|---|---|---|
| Total Agreed Price (NPR) | Yes | Must be > 0 |
| Advance Payment Received (NPR) | No | 0–total_price |

**Live balance calculation:** `Remaining = Total − Advance` shown in the sticky sidebar.

### Validation (client-side, before submit)

- Customer must be selected
- New customer requires password
- Bespoke name required
- Total price > 0
- Advance ≥ 0 and ≤ total
- Promised date required

On success, the form redirects to `/admin/bespoke/[id]`.

---

## 10. Admin Create Order API — `POST /api/admin/bespoke-orders`

**File:** `src/app/api/admin/bespoke-orders/route.ts`

**Auth:** Session required + `profiles.role = 'admin'`

### Request schema (Zod validated)

```typescript
{
  email: string;                // customer email
  password?: string;            // required only for new customers
  bespoke_name: string;         // required, non-empty
  details?: string;             // measurements + specs
  total_price: number;          // positive
  advance_paid: number;         // 0 or more
  time_frame: string;           // ISO date
}
```

### Processing chain

1. Admin auth check
2. Zod validation
3. `advance_paid > total_price` → 400
4. Customer lookup by email (case-insensitive)
5. If not found: `createNewUser()` with `email_confirm: true`, `created_via: 'bespoke_order'`
6. Generate order number via `generate_bespoke_order_number()` RPC
7. Insert into `bespoke_orders` (service role, bypasses RLS)
8. Send **customer confirmation email** (non-blocking)
9. Send **admin notification email** (non-blocking)
10. Return `{ id, order_number, is_new_customer }`

**New customer creation** follows the same pattern as in-store orders: creates Supabase auth user, waits 500ms for profile trigger, verifies the profile row exists, rolls back (deletes auth user) on failure.

### Response

```json
{
  "success": true,
  "data": {
    "id": "<uuid>",
    "order_number": "BK-2026-0007",
    "is_new_customer": false
  }
}
```

---

## 11. Admin Order List API — `GET /api/admin/bespoke-orders`

**File:** `src/app/api/admin/bespoke-orders/route.ts`

### Query parameters

| Param | Default | Notes |
|---|---|---|
| `page` | 1 | Pagination |
| `limit` | 20 | Max 100 |
| `status` | none | Filter by status |
| `search` | none | `ilike` search across `order_number`, `email`, `bespoke_name` |

### Response shape

```json
{
  "success": true,
  "data": [{
    "id": "...",
    "order_number": "BK-2026-0007",
    "email": "client@example.com",
    "customer_name": "Arman Shrestha",
    "customer_tier": "loyal",
    "bespoke_name": "Double-Breasted Cashmere Overcoat",
    "details": "Chest 42, Shoulder 18...",
    "total_price": 95000,
    "advance_paid": 50000,
    "remaining": 45000,
    "time_frame": "2026-02-28",
    "status": "processing",
    "created_at": "2026-02-10T..."
  }],
  "pagination": { "page": 1, "limit": 20, "total": 42, "totalPages": 3 }
}
```

`remaining` is computed server-side as `total_price - advance_paid`.

---

## 12. Admin Order Detail Page (`/admin/bespoke/[id]`)

**Files:** `src/app/admin/bespoke/[id]/page.tsx` + `src/components/admin/bespoke/BespokeOrderDetailView.tsx`

The detail view is a full-featured atelier management interface.

### Left column (2/3 width)

**Garment Specifications card**
- Bespoke name as large serif heading
- Details/measurements in a styled monospaced box
- Empty state: "No additional custom details or measurements recorded."

**Financial Breakdown card**
- Three stat boxes: Total Agreed Price | Advance Received (green) | Remaining Balance (gold)
- Remaining balance labeled "Payable upon atelier pickup"

**Direct Email to Client card**
- Subject input + 4-row body textarea
- "Send Email to Client" button (disabled until both fields filled)
- Sends via `PATCH /api/admin/bespoke-orders/[id]` with `custom_email_subject` + `custom_email_body`

### Right column (1/3 width)

**Client Profile card**
- Customer name, tier badge, email, phone
- Lifetime spend
- "View CRM Profile →" link to `/admin/customers/[id]` (shown when `customer.id` exists)

**Internal Atelier Notes card**
- Textarea pre-filled with `admin_notes`
- "Save" button — saves via `PATCH` without sending any email

**Collection Atelier card**
- Static: "Deana Harlande Atelier, Jhamsikhel, Lalitpur, Nepal"

### Top header

- Status dropdown (processing → finished → received → cancelled) — changes fire immediately on selection
- Commissioned date + Promised Ready Date
- "Print Order Sheet" button (`window.print()`)

### Status change banner

When status is `'finished'`: a green "Garment Ready for Atelier Collection" banner appears with instructions.

---

## 13. Admin Order Detail & Update API — `/api/admin/bespoke-orders/[id]`

**File:** `src/app/api/admin/bespoke-orders/[id]/route.ts`

### GET `/api/admin/bespoke-orders/[id]`

Returns the full order with joined profile:

```json
{
  "success": true,
  "data": {
    "id": "...",
    "order_number": "BK-2026-0007",
    "email": "...",
    "phone": "...",
    "bespoke_name": "...",
    "details": "...",
    "total_price": 95000,
    "advance_paid": 50000,
    "remaining": 45000,
    "time_frame": "2026-02-28",
    "status": "processing",
    "admin_notes": "...",
    "created_at": "...",
    "updated_at": "...",
    "customer": {
      "id": "...",
      "name": "...",
      "email": "...",
      "phone": "...",
      "tier": "loyal",
      "lifetime_spend": 150000
    }
  }
}
```

### PATCH `/api/admin/bespoke-orders/[id]`

Accepts any combination of:

```json
{
  "status": "finished",
  "admin_notes": "Pattern adjusted for narrower shoulder",
  "custom_email_subject": "Fitting Reminder",
  "custom_email_body": "Your bespoke piece is nearing completion..."
}
```

**Rules:**
- `status` must be one of: `processing`, `finished`, `received`, `cancelled` (400 otherwise)
- At least one of `status`, `admin_notes`, `custom_email_subject`/`custom_email_body` must be provided
- `updated_at` is always refreshed

**Email side effects (non-blocking):**

| New status | Email sent |
|---|---|
| `finished` | `bespokeOrderFinishedEmail` → customer |
| `received` | `bespokeOrderReceivedEmail` → customer |
| Any `custom_email_subject` + `custom_email_body` | `bespokeCustomMessageEmail` → customer |
| `processing` or `cancelled` | No email sent |

---

## 14. Bespoke Order Status Lifecycle

```
                    ┌─────────────┐
                    │  processing │  (created by admin)
                    └──────┬──────┘
              garment done │
                           ▼
                    ┌─────────────┐
                    │  finished   │  (customer emailed — "ready for pickup")
                    └──────┬──────┘
          customer collects│
                           ▼
                    ┌─────────────┐
                    │  received   │  (customer emailed — "thank you")  ← terminal
                    └─────────────┘

               At any point → cancelled  (no automatic email)
```

There is **no enforced state machine** in the API — the status dropdown allows jumping to any value. The DB `CHECK` constraint only restricts values to the four valid options.

**Remaining balance** does not auto-update when status changes — it is a static figure set at order creation.

---

## 15. Customer Profile — `GET /api/profile/bespoke-orders`

**File:** `src/app/api/profile/bespoke-orders/route.ts`

Authenticated customers can view their own bespoke orders from their profile page.

Returns a simplified order list (no `admin_notes`, no customer join — RLS enforces `user_id = auth.uid()`):

```json
{
  "success": true,
  "data": [{
    "id": "...",
    "order_number": "BK-2026-0007",
    "bespoke_name": "Double-Breasted Cashmere Overcoat",
    "details": "...",
    "total_price": 95000,
    "advance_paid": 50000,
    "remaining": 45000,
    "time_frame": "2026-02-28",
    "status": "processing",
    "created_at": "..."
  }]
}
```

Ordered `created_at DESC`. Profile page links customers to track their order at `/profile#bespokes`.

---

## 16. Email Notifications — Full Reference

All bespoke emails are **fire-and-forget** — `.catch()` logs failures but never breaks the triggering request.

### Email 1 — Public Inquiry → Admin

**Template:** `adminBespokeInquiryEmail()`  
**File:** `src/lib/email/templates/admin-bespoke-inquiry.ts`  
**Trigger:** `POST /api/bespoke` on successful inquiry submission  
**To:** `ADMIN_EMAIL`  
**Subject:** `New Bespoke Consultation Request — {name}`

**Content:**
- Dark gradient header with "✂️ Bespoke Inquiry" badge
- Client name, phone (clickable `tel:` link), preferred date
- Full purpose/garment description in a gold left-border box
- "Review in Admin Dashboard →" button to `/admin/bespoke`

---

### Email 2 — Order Created → Customer

**Template:** `bespokeOrderConfirmationEmail()`  
**File:** `src/lib/email/templates/bespoke-order-confirmation.ts`  
**Trigger:** `POST /api/admin/bespoke-orders` on success  
**To:** Customer email  
**Subject:** `Bespoke Order Confirmed — {order_number}`

**Content:**
- "✂️ Bespoke Order" gold badge
- Order number + expected ready date
- For new customers: blue welcome box with login instructions
- Garment name + details
- Payment summary: total → advance paid → **remaining balance** (payable on collection)
- "What Happens Next" info box
- "Track Your Order" CTA → `/profile#bespokes`

---

### Email 3 — Order Created → Admin

**Template:** `adminBespokeNotificationEmail()`  
**File:** `src/lib/email/templates/admin-bespoke-notification.ts`  
**Trigger:** `POST /api/admin/bespoke-orders` on success  
**To:** `ADMIN_EMAIL`  
**Subject:** `New Bespoke Order — {order_number} | {bespoke_name}`

**Content:**
- Dark gradient header with "✂️ Atelier Commission" badge
- Order number + placed timestamp
- Blue banner if new customer was created
- Client name, email (mailto link), phone, tier badge
- Garment name (large serif), specifications box, target ready date
- 3-column financial grid: Total Value | Advance Paid (green) | Balance Due (gold)
- "View Order in Atelier Dashboard →" CTA to `/admin/bespoke/[id]`

---

### Email 4 — Status → `finished` → Customer

**Template:** `bespokeOrderFinishedEmail()`  
**File:** `src/lib/email/templates/bespoke-order-finished.ts`  
**Trigger:** `PATCH /api/admin/bespoke-orders/[id]` when new status = `finished`  
**Subject:** `Your Bespoke Order is Ready — {order_number}`

**Content:**
- "✅ Your Order is Ready" green badge
- Garment name, promised pickup date
- Order number reference
- **If remaining balance > 0:** Yellow warning box — "Remaining Balance Due on Collection" with amount
- **If fully paid:** Green "✅ Fully Paid" box
- Showroom address
- Invite to visit Jhamsikhel atelier

---

### Email 5 — Status → `received` → Customer

**Template:** `bespokeOrderReceivedEmail()`  
**File:** `src/lib/email/templates/bespoke-order-received.ts`  
**Trigger:** `PATCH /api/admin/bespoke-orders/[id]` when new status = `received`  
**Subject:** `Thank You for Collecting Your Order — {order_number}`

**Content:**
- Warm 🎉 thank-you email
- "It Was a Pleasure Crafting For You"
- Order reference card with garment name and total price
- Brand quote: *"Crafted with purpose. Worn with pride."*
- "Explore Collection" CTA to `deanaharlande.com`

---

### Email 6 — Custom Admin Message → Customer

**Template:** `bespokeCustomMessageEmail()`  
**File:** `src/lib/email/templates/bespoke-custom-message.ts`  
**Trigger:** `PATCH /api/admin/bespoke-orders/[id]` with `custom_email_subject` + `custom_email_body`  
**Subject:** Admin-defined subject

**Content:**
- "✂️ Bespoke Atelier Update" gold badge
- Subject as `<h2>` heading
- Dear {customer_name} salutation
- Gold left-border reference card: garment name + order number
- Custom message body in a styled box (`white-space: pre-wrap`)
- Sign-off: "With artisanal dedication, The Deana Harlande Atelier"
- Reply/assistance prompt with admin email
- "View Bespoke Order in Profile →" CTA

---

## 17. RLS Policies & Access Control

### `bespoke_inquiries`

| Operation | Who |
|---|---|
| INSERT | `anon` + `authenticated` — anyone can submit |
| SELECT | Admins only (`profiles.role = 'admin'`) |
| ALL | Service role (used by API for reads/writes) |

### `bespoke_orders`

| Operation | Who |
|---|---|
| ALL (read + write) | Admins (`profiles.role = 'admin'`) |
| SELECT | Authenticated users where `auth.uid() = user_id` |

Customers can only see their own orders. Admins can see and modify everything. The create/update API uses the **service role client** to bypass RLS for inserts (necessary because the RLS check for insert requires being an admin, but the API itself already verifies the admin session before calling).

---

## 18. Order Number Format

```
BK-{YEAR}-{SEQUENCE}

Examples:
  BK-2026-0001   first order of 2026
  BK-2026-0042   42nd order of 2026
  BK-2027-0001   first order of 2027 (counter resets)
```

Generated by `generate_bespoke_order_number()` SQL function. The counter is based on a `COUNT(*)` of existing orders for the current year — so it is not gap-free if orders are deleted, but it is always unique due to the `UNIQUE` constraint on `order_number`.

---

## 19. Frontend Components Reference

### Public page components (`src/components/bespoke/`)

| Component | Description |
|---|---|
| `BespokeHero` | Parallax 3-image hero. Width animates from 80% to 95% on scroll (desktop). Images fade in on initial load. CTA scrolls to `#bespoke-contact`. |
| `BespokeIntro` | Centered editorial section. Brand name, description of atelier (30+ years expertise), Rs. 20,000 starting price, 7–12 day turnaround. CTA scrolls to contact. |
| `BespokeImageGrid` | Two-column full-height image grid. Left: Suit Bespoke. Right: Designer Bespoke. Each has gradient overlay and descriptive text in bottom-left corner. Animated into view on scroll. |
| `BespokeCraftsmanship` | Full-screen background image section with right-aligned editorial text. Currently **commented out** in `page.tsx`. |
| `BespokeTestimonials` | Video testimonial carousel. 2 clients (Rueben Charles, Oxford; Mr. Karma, Washington). Reel 9:16 video format with mute toggle. Swipe on mobile. Animated with Framer Motion parallax. |
| `BespokeFAQ` | Accordion FAQ. First item open by default. Toggle open/close per item. Renders `BESPOKE_FAQS` data. |
| `BespokeContact` | Public inquiry form. Posts to `/api/bespoke`. Success/error state. Instagram DM fallback link. All form state local — resets on success. |

### Admin components (`src/components/admin/bespoke/`)

| Component | Description |
|---|---|
| `BespokePageClient` | Main admin page shell. Two-tab UI (Sales/Inquiries). React Query for order fetching. Tab state synced to URL. |
| `CreateBespokeOrderForm` | 3-step commission creation form with live sticky summary sidebar. Customer lookup, garment specs, pricing. |
| `BespokeOrderDetailView` | Full order management view. Status dropdown, notes editor, direct email, financial breakdown, client CRM link, print button. |
| `BespokeOrdersTable` | Desktop table + mobile cards for order list. Inline search + status filter. Links to detail page. |
| `BespokeOrdersStats` | 4 stat cards: total orders, in-crafting, ready for pickup, outstanding balance. |
| `BespokeInquiriesTable` | Desktop table + mobile cards for inquiry list. Opens detail modal. |
| `BespokeDetailModal` | Read-only modal for single inquiry detail. |
| `BespokeFilters` | Debounced search + date filter for inquiries. URL-driven. |
| `BespokeStats` | 3 stat cards for inquiry counts: total, upcoming, this month. |

---

## 20. FAQ Data

**File:** `src/data/bespokeFaqs.ts`

| # | Question | Key info |
|---|---|---|
| 1 | What garments are crafted? | Suits, longcoats, jackets, shirts, trousers |
| 2 | Starting price? | Rs. 20,000 |
| 3 | Turnaround time? | 7–12 days with one fitting |
| 4 | Remote commissions? | Yes — online measurements or virtual consultation |
| 5 | Showroom location? | Signature House, Jhamsikhel - Pulchowk Marg, Lalitpur 44700. Tue–Sun 12:00–19:30 |
| 6 | How to book? | Form on website, call +977 984-5386375, or Instagram DM @deanaharlande |

---

## 21. Types Reference

```typescript
// src/types/admin.ts

export interface AdminBespokeInquiry {
  id: string;
  name: string;
  phone: string;
  preferred_date: string;
  purpose: string;
  created_at: string;
}

export type BespokeOrderStatus = 'processing' | 'finished' | 'received' | 'cancelled';

export interface AdminBespokeOrder {
  id: string;
  order_number: string;
  email: string;
  customer_name: string | null;
  customer_tier: 'regular' | 'loyal' | 'premium' | 'vip';
  bespoke_name: string;
  details: string | null;
  total_price: number;
  advance_paid: number;
  remaining: number;           // computed: total_price - advance_paid
  time_frame: string;
  status: BespokeOrderStatus;
  created_at: string;
}

export interface AdminBespokeOrderDetail extends AdminBespokeOrder {
  phone: string | null;
  admin_notes: string | null;
  updated_at: string;
  customer: {
    id: string | null;
    name: string | null;
    email: string;
    phone: string | null;
    tier: string;
    lifetime_spend: number;
  };
}

export interface BespokeOrderListResponse {
  data: AdminBespokeOrder[];
  pagination: {
    page: number;
    limit: number;
    total: number;
    totalPages: number;
  };
}
```

---

## 22. API Quick Reference

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/bespoke` | None | Submit public inquiry form |
| `GET` | `/api/admin/bespoke-orders` | Admin | List orders (pagination, status filter, search) |
| `POST` | `/api/admin/bespoke-orders` | Admin | Create bespoke order + customer account if new |
| `GET` | `/api/admin/bespoke-orders/[id]` | Admin | Get single order detail with customer profile |
| `PATCH` | `/api/admin/bespoke-orders/[id]` | Admin | Update status and/or notes; trigger status emails |
| `GET` | `/api/profile/bespoke-orders` | Authenticated user | Get own bespoke orders (customer profile page) |

### Error codes

| Status | Trigger |
|---|---|
| `400` | Missing/invalid fields, advance > total, invalid status |
| `401` | Not authenticated |
| `403` | Not an admin |
| `404` | Order not found |
| `500` | DB error, order number generation failure, new user creation failure |
