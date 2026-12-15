# VIP (Gold) Appointments — Complete Documentation

This document covers the private shopping appointment system end-to-end: who can book, the customer booking flow, the database schema, RLS policies, the admin management panel, emails, and every API endpoint.

---

## Table of Contents

1. [Overview](#1-overview)
2. [Who Can Book (VIP-Only Access)](#2-who-can-book-vip-only-access)
3. [Database Schema — `vip_appointments`](#3-database-schema--vip_appointments)
4. [Row Level Security](#4-row-level-security)
5. [Customer Booking Flow](#5-customer-booking-flow)
6. [Booking Trigger Points (Where the UI Lives)](#6-booking-trigger-points-where-the-ui-lives)
7. [The Booking Drawer — Fields & Validation](#7-the-booking-drawer--fields--validation)
8. [Customer API — `/api/appointments`](#8-customer-api--apiappointments)
9. [Admin Management Page](#9-admin-management-page)
10. [Admin API — `/api/admin/appointments`](#10-admin-api--apiadminappointments)
11. [Admin Action Modal](#11-admin-action-modal)
12. [Status Lifecycle](#12-status-lifecycle)
13. [Email Notifications](#13-email-notifications)
14. [Time Slots & Store Location](#14-time-slots--store-location)
15. [API Reference Summary](#15-api-reference-summary)
16. [Migrations History](#16-migrations-history)

---

## 1. Overview

The appointment system provides **Gold (VIP) tier members** with private shopping sessions at the physical store. It is a request-and-confirm workflow:

```
VIP customer submits booking request (status = 'pending')
        │
        ▼
Admin gets email notification instantly
        │
        ▼
Admin opens /admin/appointments → reviews request
        │
        ├── Confirm  → status = 'confirmed' → customer gets confirmation email
        ├── Complete → status = 'completed'  (after the session happens)
        └── Cancel   → status = 'cancelled'  → customer gets cancellation email
```

Key characteristics:
- Only `tier = 'vip'` users can create appointments (enforced at API level AND at database RLS level).
- Appointments never touch stock, orders, or payments — they are a standalone scheduling system.
- Two emails: one to the admin on new booking, one to the customer on confirm/cancel.
- Store location is fixed: Jhamsikhel, Lalitpur (Nepal).

---

## 2. Who Can Book (VIP-Only Access)

Three independent layers enforce VIP-only booking:

**1. Frontend** — The booking drawer is only offered to authenticated VIP users (the "Book Appointment" button appears in the account drawer for VIP-tier profiles).

**2. API level** (`POST /api/appointments`):
```typescript
if (profile.tier !== 'vip') {
  return NextResponse.json(
    { error: 'VIP appointments are only available for VIP members' },
    { status: 403 }
  );
}
```

**3. Database RLS** (INSERT policy):
```sql
CREATE POLICY "VIP users can create appointments"
ON vip_appointments FOR INSERT
WITH CHECK (
  auth.uid() = user_id 
  AND EXISTS (
    SELECT 1 FROM profiles 
    WHERE id = auth.uid() 
    AND tier = 'vip'
  )
);
```

Even if the API check were bypassed, the DB would reject the insert for non-VIP users.

---

## 3. Database Schema — `vip_appointments`

```sql
CREATE TABLE vip_appointments (
  id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id           UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
  appointment_date  DATE NOT NULL,
  time_slot         VARCHAR(20) NOT NULL,
  store_location    VARCHAR(100) DEFAULT 'Jhamsikhel',
  purpose           VARCHAR(50) CHECK (purpose IN ('shopping_assistance', 'styling', 'custom_order')),
  special_requests  TEXT,
  status            VARCHAR(20) DEFAULT 'pending' CHECK (status IN ('pending', 'confirmed', 'completed', 'cancelled')),
  admin_notes       TEXT,
  customer_name     VARCHAR(255) NOT NULL,
  customer_phone     VARCHAR(50) NOT NULL,
  created_at        TIMESTAMPTZ DEFAULT NOW(),
  updated_at        TIMESTAMPTZ DEFAULT NOW()
);
```

### Column reference

| Column | Type | Notes |
|---|---|---|
| `user_id` | UUID | FK to `profiles`. CASCADE delete — deleting a user removes their appointments. |
| `appointment_date` | DATE | The requested date (customer picks, cannot be in the past). |
| `time_slot` | VARCHAR(20) | One of 7 fixed hourly slots, e.g. `"10:00 AM"`. |
| `store_location` | VARCHAR(100) | Defaults to `'Jhamsikhel'`. |
| `purpose` | VARCHAR(50) | `shopping_assistance`, `styling`, `custom_order`, or null. |
| `special_requests` | TEXT | Free text from customer (optional). |
| `status` | VARCHAR(20) | `pending` (default), `confirmed`, `completed`, `cancelled`. |
| `admin_notes` | TEXT | Internal notes, admin-only, max 1000 chars (API-enforced). |
| `customer_name` | VARCHAR(255) | **NOT NULL** — required at booking time. |
| `customer_phone` | VARCHAR(50) | **NOT NULL** — required at booking time. |

Note: `customer_name` and `customer_phone` are denormalized onto the appointment row (added in a later migration) so the store always has the contact info even if the profile is later modified. The email address is NOT stored on the row — it is joined from `profiles` at read time.

### Indexes

```sql
CREATE INDEX idx_appointments_user_date ON vip_appointments(user_id, appointment_date);
CREATE INDEX idx_appointments_status ON vip_appointments(status);
CREATE INDEX idx_appointments_date ON vip_appointments(appointment_date) 
  WHERE status IN ('pending', 'confirmed');  -- partial index: only active appointments
```

The partial index keeps the "upcoming appointments" lookup fast without indexing historical completed/cancelled rows.

### updated_at trigger

```sql
CREATE TRIGGER trigger_update_vip_appointments_updated_at
  BEFORE UPDATE ON vip_appointments
  FOR EACH ROW
  EXECUTE FUNCTION update_vip_appointments_updated_at();
```

Every update automatically refreshes `updated_at`.

---

## 4. Row Level Security

| Operation | Who | Policy |
|---|---|---|
| SELECT | Owner | `auth.uid() = user_id` — users see only their own appointments |
| SELECT | Admin | Any admin (added in a later migration) |
| INSERT | VIP user | `auth.uid() = user_id` AND `profiles.tier = 'vip'` |
| UPDATE | Owner | `auth.uid() = user_id AND status = 'pending'` — users can only modify their PENDING appointments (for self-cancellation) |
| UPDATE | Admin | Any admin — can update status and notes on all appointments |

Two important consequences:
- A customer **cannot** modify a confirmed/completed/cancelled appointment — only their pending one.
- Admins can manage everything, but always through the API (which additionally checks the admin role via `profiles.role`), not by raw DB access.

---

## 5. Customer Booking Flow

1. VIP customer clicks **"Book Appointment"** (see trigger points below).
2. The `AppointmentDrawer` slides in from the right.
3. Customer fills: date (today or later), name, phone, time slot, optional purpose, optional special requests.
4. Submit calls `POST /api/appointments`.
5. Server verifies auth + VIP tier, validates fields, inserts row with `status = 'pending'`.
6. Admin notification email fires asynchronously (never blocks the response).
7. Drawer closes, button label changes to "Appointment Requested", and the message "We'll contact you shortly to confirm" appears.
8. Admin later confirms or cancels — customer receives the corresponding email.

---

## 6. Booking Trigger Points (Where the UI Lives)

The appointment booking UI appears in two places:

### A. Account drawer (AuthDrawerSimple)

Inside the "My Account" drawer, a signed-in VIP user sees a **"Book Appointment"** button. Clicking it closes the account drawer and opens the `AppointmentDrawer`. On success, an `appointmentSuccess` state shows a confirmation.

### B. AppointmentSection component

A standalone dark-themed card (`AppointmentSection`) marketed as "Gold Private Appointment" that lists the benefits:
- Private shopping experience
- Personal style consultation
- Exclusive product access
- Complimentary refreshments

It has a "Book Appointment" CTA that opens the same drawer. After booking, the CTA becomes disabled, reads "Appointment Requested", and shows "We'll contact you shortly to confirm".

Both entry points funnel into the same `AppointmentDrawer` and the same API endpoint.

---

## 7. The Booking Drawer — Fields & Validation

**Component:** `src/components/appointments/AppointmentDrawer.tsx`

A right-side sliding drawer (520px on desktop, full-width on mobile) with the Deana Harlandé styling.

| Field | Input | Required | Validation |
|---|---|---|---|
| Preferred Date | Date picker | Yes | `min` = today (no past dates) |
| Full Name | Text | Yes | Non-empty after trim |
| Phone Number | Tel | Yes | Non-empty after trim |
| Time Slot | Button grid (7 slots) | Yes | One of the fixed slots |
| Purpose | Dropdown | No | `shopping_assistance` / `styling` / `custom_order` |
| Special Requests | Textarea (4 rows) | No | Free text |

Client-side form validity check:
```typescript
const isFormValid =
  appointment.appointment_date &&
  appointment.time_slot &&
  appointment.customer_name.trim() &&
  appointment.customer_phone.trim();
```

The Book button stays disabled until valid. The drawer also includes a Google Maps link to the Deana Harlandé Signature House (Jhamsikhel, Lalitpur 30802).

### Purpose options

| Value | Label shown to customer | Icon (in admin email) |
|---|---|---|
| `shopping_assistance` | Personal Shopping | 🛍️ |
| `styling` | Styling Consultation | ✨ |
| `custom_order` | Custom Order | ✂️ |

---

## 8. Customer API — `/api/appointments`

**File:** `src/app/api/appointments/route.ts`

### GET /api/appointments

Fetches all appointments for the authenticated user, ordered by date ascending.

- **Auth required:** Yes (401 if not logged in)
- **Response:**
```json
{
  "success": true,
  "data": [ /* appointment rows */ ],
  "count": 2
}
```

RLS ensures the user only ever sees their own rows.

### POST /api/appointments

Creates a new appointment request.

**Processing chain:**
1. Auth check (401)
2. Fetch profile → tier check → must be `vip` (403)
3. Validate required fields: `appointment_date`, `time_slot`, `customer_name`, `customer_phone` (400)
4. Validate name/phone are not empty strings (400)
5. Validate `purpose` is one of the three valid values if provided (400)
6. Insert row with `status = 'pending'`
7. Fetch user email for the notification
8. Fire `sendAppointmentAdminNotification()` asynchronously (failure logged, never blocks)
9. Return the created appointment

**Request body:**
```json
{
  "appointment_date": "2026-01-15",
  "time_slot": "2:00 PM",
  "customer_name": "Arman Shrestha",
  "customer_phone": "+977 98XXXXXXXX",
  "purpose": "styling",
  "special_requests": "Looking for a wedding outfit"
}
```

**Response:**
```json
{
  "success": true,
  "data": { /* created appointment row */ },
  "message": "Appointment request submitted successfully"
}
```

---

## 9. Admin Management Page

**Route:** `/admin/appointments`  
**File:** `src/app/admin/appointments/page.tsx` (server component)  
**Sidebar:** Admin → Appointments (Calendar icon)

### Page structure

1. **Header** — "Appointments / Manage Gold private shopping appointments"
2. **Stats** — four counts fetched server-side: total, pending, confirmed, completed
3. **Filters** (`AppointmentFilters` component)
4. **Table** (`AppointmentsTable`) — desktop table + mobile cards
5. **Pagination** — server-driven via URL search params

### Filters

| Filter | Param | Behavior |
|---|---|---|
| Status | `status` | pending / confirmed / completed / cancelled / all |
| From Date | `date_from` | `appointment_date >= date_from` |
| To Date | `date_to` | `appointment_date <= date_to` |

Changing any filter resets to page 1. Filters are URL-driven (shareable/bookmarkable). A "Clear" button appears when filters are active.

### Sorting

Always `appointment_date ASC`, then `time_slot ASC` — upcoming appointments first.

### Data fetching

The page queries `vip_appointments` joined with `profiles` (via the `user_id` FK) to get `full_name`, `email`, and `tier` for each appointment. It uses the server-side Supabase client, so the admin RLS policies apply.

---

## 10. Admin API — `/api/admin/appointments`

### GET /api/admin/appointments

Lists appointments with pagination and filters.

**Auth:** session required + `profiles.role = 'admin'` (401/403)

**Query params:**
| Param | Default | Constraint |
|---|---|---|
| `page` | 1 | min 1 |
| `limit` | 20 | 1–100 |
| `status` | none | must be one of the 4 valid statuses |
| `date_from` | none | ISO date |
| `date_to` | none | ISO date |

**Response format** — each appointment is flattened for the table:
```json
{
  "data": [{
    "id": "<uuid>",
    "customer_name": "Arman Shrestha",
    "customer_phone": "+977 98XXXXXXXX",
    "customer_email": "arman@example.com",   // from joined profile
    "customer_tier": "vip",
    "appointment_date": "2026-01-15",
    "time_slot": "2:00 PM",
    "store_location": "Jhamsikhel",
    "purpose": "styling",
    "special_requests": "Looking for a wedding outfit",
    "status": "pending",
    "admin_notes": null,
    "created_at": "2026-01-10T09:30:00Z"
  }],
  "total": 42,
  "page": 1,
  "limit": 20
}
```

### PATCH /api/admin/appointments/[id]

Updates status and/or admin notes on a single appointment.

**Request body:**
```json
{
  "status": "confirmed",
  "admin_notes": "Stylist Rina assigned"
}
```

**Validation:**
- `status` must be one of the 4 valid values (400)
- `admin_notes` max 1000 characters (400)
- At least one of `status` / `admin_notes` must be provided (400)
- Appointment must exist (404 on `PGRST116`)

**Side effect — customer email:** If `status` is set to `confirmed` or `cancelled`, the server sends the customer confirmation email asynchronously (never blocks the response). The email includes the appointment details and, for cancellations, the admin note explaining why.

**Response:**
```json
{
  "data": {
    "id": "<uuid>",
    "status": "confirmed",
    "admin_notes": "Stylist Rina assigned",
    "updated_at": "2026-01-10T10:15:00Z"
  }
}
```

---

## 11. Admin Action Modal

**Component:** `src/components/admin/appointments/AppointmentActionModal.tsx`

Opened by clicking **"Manage"** on any row in the appointments table.

**Contents:**
- Read-only customer block: name, phone, email, date & time, purpose, special requests
- **Status selector** — dropdown with all four statuses
- **Admin notes textarea** — 4 rows, placeholder "Add internal notes about this appointment...". Helper text: "These notes are only visible to admins."

**Save behavior:**
- Uses React Query `useMutation` with `retry: 3` — automatically retries failed PATCH calls up to 3 times.
- On success: `router.refresh()` (server component re-fetches with fresh data) and modal closes.
- On failure: browser alert with the error message.

The status badge component (`AppointmentStatusBadge`) renders a colored badge per status, and rows with `admin_notes` show a "📝 Has notes" indicator.

---

## 12. Status Lifecycle

```
                    ┌────────────┐
                    │   pending  │  (created by customer)
                    └─────┬──────┘
              admin confirms │ admin cancels
              ┌──────────────┴──────────────┐
              ▼                             ▼
        ┌───────────┐               ┌───────────┐
        │ confirmed │               │ cancelled │  (terminal)
        └─────┬─────┘               └───────────┘
      session │
      happens │
              ▼
        ┌───────────┐
        │ completed │  (terminal)
        └───────────┘
```

| Status | Set by | Meaning |
|---|---|---|
| `pending` | Customer (at creation) | Awaiting admin review |
| `confirmed` | Admin | Store confirmed the slot; customer emailed |
| `completed` | Admin | The session took place |
| `cancelled` | Admin (or customer while pending, via RLS) | Cancelled; customer emailed (admin path only) |

There is no enforced state machine in the API — the admin may set any of the four statuses from any current status. The DB CHECK only restricts values to the valid set.

**Customer-side cancellation:** RLS allows a user to UPDATE their own appointment only while `status = 'pending'`, so a customer can cancel (or theoretically edit) a request that the store has not yet acted on. Once confirmed, only an admin can change it.

---

## 13. Email Notifications

**Module:** `src/lib/email/send-appointment-emails.ts`  
**Templates:** `src/lib/email/templates/vip-appointment-admin.ts` and `vip-appointment-customer.ts`

All appointment emails are **fire-and-forget**: errors are logged and swallowed so a failed email never breaks a booking or an admin update.

### Email 1 — Admin notification (new booking)

**Sent when:** A VIP customer creates an appointment.  
**To:** `ADMIN_EMAIL`  
**Subject:** `🔔 New Gold Appointment Request - {customer_name}`

**Contents:**
- Dark gold-bordered header with 👑 and "New VIP Appointment Request"
- "VIP MEMBER" gold badge
- Customer name, email, phone in a dark card
- Appointment details table: date (full weekday format), time, location, purpose with icon
- Yellow special-requests box (if any)
- Blue "⚡ Action Required" box instructing review
- Gold "Manage Appointment" CTA → `{SITE_URL}/admin/appointments`

### Email 2 — Customer confirmation

**Sent when:** Admin sets status to `confirmed`.  
**To:** the customer's email  
**Subject:** `Your Gold Appointment is Confirmed - Deana Harlande`

**Contents:**
- Gold ✓ circle, "VIP EXCLUSIVE" badge
- "Your Private Appointment is Confirmed"
- Details card: date, time, location, purpose
- Yellow box echoing the customer's special requests
- "What to Expect" list: private store access, personal stylist, complimentary refreshments, on-site tailoring
- Store address block

### Email 3 — Customer cancellation

**Sent when:** Admin sets status to `cancelled`.  
**To:** the customer's email  
**Subject:** `Gold Appointment Update - Deana Harlande`

**Contents:**
- Gray ✕ circle, apologetic message
- Same details card
- Red box with the admin note (if any) as "Note from Our Team"
- "Book Another Appointment" CTA → `/profile?tab=appointments`

---

## 14. Time Slots & Store Location

### Fixed time slots (defined in AppointmentDrawer)

```
10:00 AM   11:00 AM   12:00 PM
 2:00 PM    3:00 PM    4:00 PM    5:00 PM
```

Seven one-hour slots, no lunch break between 12 PM and 2 PM is reserved (12 PM slot exists, 1 PM does not). Slots are stored as display strings (`VARCHAR(20)`), not times.

### Store location

| Field | Value |
|---|---|
| Name | Deana Harlandé Signature House |
| Address | Jhamsikhel, Lalitpur 30802, Nepal |
| DB default | `'Jhamsikhel'` |
| Maps link | Google Maps directions URL embedded in the drawer |

`store_location` is per-row with a default, so a future second store location could be supported without schema changes.

---

## 15. API Reference Summary

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `GET` | `/api/appointments` | User | List own appointments (RLS-scoped) |
| `POST` | `/api/appointments` | VIP user | Create appointment request (status=pending) + admin email |
| `GET` | `/api/admin/appointments` | Admin | Paginated, filterable list (status, date range) |
| `PATCH` | `/api/admin/appointments/[id]` | Admin | Update status and/or admin notes; customer email on confirmed/cancelled |

### Error reference

| Endpoint | Status | Error |
|---|---|---|
| POST /api/appointments | 401 | `Unauthorized` — not logged in |
| POST /api/appointments | 403 | `VIP appointments are only available for VIP members` |
| POST /api/appointments | 400 | Missing date/time/name/phone |
| POST /api/appointments | 400 | Name/phone empty strings |
| POST /api/appointments | 400 | `Invalid appointment purpose` |
| Admin endpoints | 401/403 | Unauthorized / not admin |
| Admin GET | 400 | Invalid status filter |
| Admin PATCH | 400 | Invalid status / notes >1000 chars / no fields provided |
| Admin PATCH | 404 | `Appointment not found` |

---

## 16. Migrations History

| Migration | What it did |
|---|---|
| `20251231000005_create_vip_appointments_table.sql` | Created the `vip_appointments` table, indexes, `updated_at` trigger, and the three base RLS policies (owner SELECT, VIP INSERT, pending-only UPDATE). |
| `20260108000001_add_admin_policies_for_appointments.sql` | Added admin RLS policies — admins can SELECT and UPDATE all appointments. |
| `20260109000003_add_name_phone_to_vip_appointments.sql` | Added `customer_name` and `customer_phone` as compulsory (NOT NULL) columns; backfilled existing rows with 'Unknown' before applying the constraint. |

The three migrations together show the system's evolution: initially the appointment relied solely on the `user_id` → profile join for contact info; name and phone were later denormalized onto the row because the store needs them even if the profile changes.
