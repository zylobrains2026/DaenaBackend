# Bespoke Admin Dashboard — Complete UI & Code Documentation

Every pixel, every color, every piece of state, every API call, and every logic decision in the admin bespoke interface — documented inch by inch.

---

## Table of Contents

1. [Design System Used in the Admin Bespoke UI](#1-design-system-used-in-the-admin-bespoke-ui)
2. [Route & File Map](#2-route--file-map)
3. [Page 1 — `/admin/bespoke` (Main Dashboard)](#3-page-1--adminbespoke-main-dashboard)
   - [Server Component: `page.tsx`](#server-component-pagetsx)
   - [Client Shell: `BespokePageClient.tsx`](#client-shell-bespokepageclienttsx)
   - [Header Section](#header-section)
   - [Tab Navigation Bar](#tab-navigation-bar)
   - [Tab 1 — Sales & Orders](#tab-1--sales--orders)
   - [Tab 2 — Inquiries](#tab-2--inquiries)
4. [Stats Cards — `BespokeOrdersStats.tsx`](#4-stats-cards--bespokeordersstatstsx)
5. [Stats Cards — `BespokeStats.tsx` (Inquiries)](#5-stats-cards--bespokestatstsx-inquiries)
6. [Orders Table — `BespokeOrdersTable.tsx`](#6-orders-table--bespokeorderstabletsx)
7. [Inquiries Table — `BespokeInquiriesTable.tsx`](#7-inquiries-table--bespokeinquiriestabletsx)
8. [Inquiry Filters — `BespokeFilters.tsx`](#8-inquiry-filters--bespokefiltersstsx)
9. [Inquiry Detail Modal — `BespokeDetailModal.tsx`](#9-inquiry-detail-modal--bespokedetailmodaltsx)
10. [Page 2 — `/admin/bespoke/create` (Create Order)](#10-page-2--adminbespokecreate-create-order)
    - [Server Gate: `create/page.tsx`](#server-gate-createpagetsx)
    - [Form Component: `CreateBespokeOrderForm.tsx`](#form-component-createbespokeorderformtsx)
    - [Section 1 — Header & Breadcrumb](#section-1--header--breadcrumb)
    - [Section 2 — Step 1: Client Identification](#section-2--step-1-client-identification)
    - [Section 3 — Step 2: Garment Specifications](#section-3--step-2-garment-specifications)
    - [Section 4 — Step 3: Pricing](#section-4--step-3-pricing)
    - [Section 5 — Sticky Summary Sidebar](#section-5--sticky-summary-sidebar)
    - [Form Validation Logic](#form-validation-logic)
    - [Form Submit Logic](#form-submit-logic)
11. [Page 3 — `/admin/bespoke/[id]` (Order Detail)](#11-page-3--adminbespokeid-order-detail)
    - [Server Gate: `[id]/page.tsx`](#server-gate-idpagetsx)
    - [Detail View: `BespokeOrderDetailView.tsx`](#detail-view-bespokeorderdetailviewtsx)
    - [All useState — Full List](#all-usestate--full-list)
    - [Section 1 — Breadcrumb & Header](#section-1--breadcrumb--header)
    - [Section 2 — Status Dropdown (inline in header)](#section-2--status-dropdown-inline-in-header)
    - [Section 3 — Alert Banners](#section-3--alert-banners)
    - [Section 4 — Garment Specifications Card](#section-4--garment-specifications-card)
    - [Section 5 — Financial Breakdown Card](#section-5--financial-breakdown-card)
    - [Section 6 — Direct Email Card](#section-6--direct-email-card)
    - [Section 7 — Client Profile Card (right column)](#section-7--client-profile-card-right-column)
    - [Section 8 — Internal Notes Card (right column)](#section-8--internal-notes-card-right-column)
    - [Section 9 — Collection Atelier Card (right column)](#section-9--collection-atelier-card-right-column)
12. [Color Token Reference](#12-color-token-reference)
13. [Typography Reference](#13-typography-reference)
14. [Icon Reference (Lucide)](#14-icon-reference-lucide)
15. [State Management Architecture](#15-state-management-architecture)

---

## 1. Design System Used in the Admin Bespoke UI

The admin bespoke UI uses **Tailwind CSS** exclusively. There are no CSS modules, no styled-components, and no external UI library like shadcn or MUI. All styling is inline Tailwind utility classes.

### Brand color tokens used

| Token | Hex | Usage |
|---|---|---|
| Accent gold | `#9c7f43` | Buttons, active borders, icons, tier badges, focus rings |
| Accent gold dark | `#856b35` | Button hover state |
| Accent gold darker | `#7a6333` | Secondary text link hover |
| Brand dark | `#252220` | Headings, dark buttons, breadcrumb nav |
| Brand dark hover | `#383431` | Dark button hover |
| Border warm | `#e5e0d8` | Card borders throughout detail pages |
| Border warm light | `#f0ede8` | Card internal dividers |
| Background warm | `#FAF8F5` | Warm white backgrounds in spec boxes |
| Background warm border | `#EFEAE2` | Border for warm background boxes |

### Status badge color system

| Status | Background | Text | Border | Icon |
|---|---|---|---|---|
| `processing` | `amber-50` | `amber-800` | `amber-200` | `Clock` amber-600 |
| `finished` | `emerald-50` | `emerald-800` | `emerald-200` | `CheckCircle2` emerald-600 |
| `received` | `blue-50` | `blue-800` | `blue-200` | `CheckCircle2` blue-600 |
| `cancelled` | `red-50` | `red-800` | `red-200` | `XCircle` red-600 |

### Tier badge color system

| Tier | Classes |
|---|---|
| `vip` | `bg-[#9c7f43]/15 text-[#9c7f43] border-[#9c7f43]/30` |
| `premium` | `bg-amber-50 text-amber-800 border-amber-200` |
| `loyal` | `bg-blue-50 text-blue-700 border-blue-200` |
| `regular` | `bg-gray-100 text-gray-600 border-gray-200` |

### Card container pattern (used everywhere)

```tsx
<div className="bg-white rounded-xl border border-[#e5e0d8] p-6 shadow-xs space-y-4">
  <div className="flex items-center gap-2 border-b border-[#f0ede8] pb-3">
    {/* Card header */}
  </div>
  {/* Card content */}
</div>
```

---

## 2. Route & File Map

```
/admin/bespoke
  ├── src/app/admin/bespoke/page.tsx               ← Server component (data fetching)
  ├── src/components/admin/bespoke/
  │   ├── BespokePageClient.tsx                    ← Client shell (tabs, React Query)
  │   ├── BespokeOrdersStats.tsx                   ← 4-card stats row (Sales tab)
  │   ├── BespokeOrdersTable.tsx                   ← Order list table/cards
  │   ├── BespokeStats.tsx                         ← 3-card stats row (Inquiries tab)
  │   ├── BespokeFilters.tsx                       ← Inquiry search + date filter
  │   ├── BespokeInquiriesTable.tsx                ← Inquiry list table/cards
  │   └── BespokeDetailModal.tsx                   ← Inquiry detail modal

/admin/bespoke/create
  ├── src/app/admin/bespoke/create/page.tsx        ← Server gate (auth check)
  └── src/components/admin/bespoke/
      └── CreateBespokeOrderForm.tsx               ← Full create form

/admin/bespoke/[id]
  ├── src/app/admin/bespoke/[id]/page.tsx          ← Server gate + data fetch
  └── src/components/admin/bespoke/
      └── BespokeOrderDetailView.tsx               ← Full detail + management UI
```

---

## 3. Page 1 — `/admin/bespoke` (Main Dashboard)

### Server Component: `page.tsx`

**File:** `src/app/admin/bespoke/page.tsx`

This is a Next.js **server component**. It runs on the server per request and passes data as props to the client component.

**What it does:**
1. Creates a server-side Supabase client
2. Parses URL `searchParams`: `page`, `limit` (1–100), `search`, `date`, `tab`
3. Runs **3 parallel count queries** for inquiry stats:
   ```typescript
   // All three run simultaneously via Promise.all
   supabase.from('bespoke_inquiries').select('*', { count: 'exact', head: true })                         // total
   supabase.from('bespoke_inquiries')...gte('preferred_date', todayStr)                                   // upcoming
   supabase.from('bespoke_inquiries')...gte('created_at', firstDayOfMonth)                                // this month
   ```
4. Runs a paginated inquiry query with optional `ilike` search and date filter
5. Passes everything to `<BespokePageClient>` as props

**No auth check here** — the admin layout wrapper handles that upstream.

**Props passed to client:**
```typescript
inquiries: AdminBespokeInquiry[]
inquiriesStats: { total, upcoming, thisMonth }
inquiriesPagination: { currentPage, totalItems, limit }
initialTab: 'sales' | 'inquiries'
```

---

### Client Shell: `BespokePageClient.tsx`

**File:** `src/components/admin/bespoke/BespokePageClient.tsx`

The root client component for `/admin/bespoke`. Marked `'use client'`.

#### All state

```typescript
const [activeTab, setActiveTab] = useState<'sales' | 'inquiries'>(tabParam)
const [ordersSearch, setOrdersSearch] = useState('')
const [ordersStatusFilter, setOrdersStatusFilter] = useState('')
const [ordersPage, setOrdersPage] = useState(1)
```

#### React Query setup (for orders)

```typescript
const { data, isLoading, isError, error, refetch } = useQuery({
  queryKey: ['admin-bespoke-orders', ordersSearch, ordersStatusFilter, ordersPage],
  queryFn: async () => {
    const params = new URLSearchParams();
    params.set('page', String(ordersPage));
    params.set('limit', '50');
    if (ordersSearch) params.set('search', ordersSearch);
    if (ordersStatusFilter) params.set('status', ordersStatusFilter);
    const res = await fetch(`/api/admin/bespoke-orders?${params.toString()}`);
    const json = await res.json();
    if (!res.ok) throw new Error(json.error || 'Failed to load bespoke orders');
    return json;
  },
  staleTime: 30 * 1000,  // data considered fresh for 30 seconds
});
```

Orders data is fetched client-side (not server-side) so search/filter changes don't require a page reload. Inquiries are server-side because they use URL params for pagination.

#### Stats computed from orders array (client-side, no extra API call)

```typescript
const stats = orders.reduce((acc, order) => {
  acc.total += 1;
  acc.totalRevenue += order.total_price;
  acc.totalRemaining += order.remaining;
  if (order.status === 'processing') acc.processing += 1;
  if (order.status === 'finished')   acc.finished += 1;
  if (order.status === 'received')   acc.received += 1;
  return acc;
}, { total: 0, processing: 0, finished: 0, received: 0, totalRevenue: 0, totalRemaining: 0 });
```

This means stats always reflect the **current filtered list**, not the entire database.

#### Tab switching logic

```typescript
const handleTabChange = (newTab: 'sales' | 'inquiries') => {
  setActiveTab(newTab);
  const params = new URLSearchParams(searchParams.toString());
  params.set('tab', newTab);
  router.replace(`/admin/bespoke?${params.toString()}`, { scroll: false });
};
```

`router.replace` (not `push`) so the back button doesn't create a tab-switching history entry.

---

### Header Section

```
┌─────────────────────────────────────────────────────────────────────────┐
│  Bespoke Services                              [+ Create Bespoke Order]  │
│  Manage bespoke tailoring sales, orders,                                 │
│  atelier fittings, and client inquiries                                  │
└─────────────────────────────────────────────────────────────────────────┘
```

**Title:** `text-2xl font-bold leading-7 text-gray-900 sm:text-3xl font-serif`

**Subtitle:** `mt-1 text-sm text-gray-500`

**"+ Create Bespoke Order" button:**
```tsx
<Link href="/admin/bespoke/create"
  className="inline-flex items-center justify-center gap-2 px-5 py-2.5
             bg-[#9c7f43] hover:bg-[#856b35] text-white text-xs
             uppercase tracking-wider font-semibold rounded-xl shadow-xs
             transition-colors duration-200">
  <Plus className="w-4 h-4" />
  Create Bespoke Order
</Link>
```
- Background: `#9c7f43` (brand gold), hover `#856b35`
- Text: white, `text-xs`, uppercase, `tracking-wider`, `font-semibold`
- Shape: `rounded-xl` (12px radius)
- Icon: `Plus` 16px

---

### Tab Navigation Bar

```
┌─────────────────────────────────────────────────────┐
│  ✂ Sales & Orders [42]  |  📋 Inquiries [7]         │
│  ━━━━━━━━━━━━━━━━━━━━━━━                             │
└─────────────────────────────────────────────────────┘
```

The tab bar sits on a `border-b border-gray-200` bottom border. Each tab is a `<button>` (not a link) since switching tabs does not navigate to a new URL page.

**Active tab styles:**
```
border-b-2 border-[#9c7f43] text-[#9c7f43]
```

**Inactive tab styles:**
```
border-b-2 border-transparent text-gray-500
hover:text-gray-700 hover:border-gray-300
```

**Count badge on active tab:**
```
bg-[#9c7f43]/15 text-[#9c7f43]
```

**Count badge on inactive tab:**
```
bg-gray-100 text-gray-600
```

Both tabs show the count badge only when count > 0. The Sales tab badge shows `orders.length` (the React Query result). The Inquiries tab badge shows `inquiriesPagination.totalItems` (from server props).

---

### Tab 1 — Sales & Orders

Renders:
1. `<BespokeOrdersStats>` — 4 stat cards
2. Loading spinner OR error box OR `<BespokeOrdersTable>`

**Loading state:**
```tsx
<div className="p-16 text-center bg-white rounded-xl border border-gray-200 shadow-xs">
  <Loader2 className="w-8 h-8 animate-spin text-[#9c7f43] mx-auto" />
  <p className="mt-3 text-sm text-gray-500">Loading bespoke orders...</p>
</div>
```

**Error state:**
```tsx
<div className="p-10 text-center bg-white rounded-xl border border-red-200 text-red-600 space-y-3">
  <AlertCircle className="w-8 h-8 mx-auto" />
  <p className="text-sm font-medium">{error message}</p>
  <button onClick={() => refetchOrders()} className="px-4 py-2 bg-gray-100 text-xs font-semibold rounded hover:bg-gray-200">
    Retry
  </button>
</div>
```

**`onOrderUpdated` callback** passed to the table triggers `queryClient.invalidateQueries({ queryKey: ['admin-bespoke-orders'] })` to refetch fresh data after any external update.

---

### Tab 2 — Inquiries

Renders:
1. `<BespokeStats>` — 3 stat cards
2. `<BespokeFilters>` — search + date
3. `<BespokeInquiriesTable>` — the list
4. `<Pagination>` — from admin UI shared component

---

## 4. Stats Cards — `BespokeOrdersStats.tsx`

**File:** `src/components/admin/bespoke/BespokeOrdersStats.tsx`

Grid: `grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4`

Each card: `overflow-hidden rounded-xl bg-white p-5 border border-gray-100 shadow-xs flex items-center justify-between`

The 4 cards:

| Card | Value | Subtext | Icon | Value color | Icon bg |
|---|---|---|---|---|---|
| Total Bespoke Orders | `total` (number) | `NPR X total value` | `Scissors` | `text-[#252220]` | `bg-[#9c7f43]/10 text-[#9c7f43]` |
| In Crafting (Processing) | `processing` | "Active tailoring" | `Clock` | `text-amber-800` | `bg-amber-50 text-amber-600` |
| Ready for Store Collection | `finished` | "Client notified" | `CheckCircle2` | `text-emerald-800` | `bg-emerald-50 text-emerald-600` |
| Outstanding Balance Due | `NPR X` (string) | "To collect upon pickup" | `DollarSign` | `text-[#9c7f43]` | `bg-[#9c7f43]/15 text-[#9c7f43]` |

**Card anatomy (each card):**
```
LEFT                        RIGHT
Label (11px uppercase)      Icon in colored rounded-xl box
Value (2xl bold)            w-5 h-5 icon
Subtext (11px gray-400)
```

**Value font:** `text-2xl font-bold tracking-tight`

**Label font:** `text-[11px] font-medium text-gray-500 uppercase tracking-wider`

**Subtext font:** `text-[11px] text-gray-400`

**Icon box:** `p-3 rounded-xl shrink-0`

---

## 5. Stats Cards — `BespokeStats.tsx` (Inquiries)

**File:** `src/components/admin/bespoke/BespokeStats.tsx`

Grid: `grid-cols-1 sm:grid-cols-3 gap-4`

Each card: `overflow-hidden rounded-lg bg-white p-5 border border-gray-100 shadow-sm flex items-center justify-between`

Note: `rounded-lg` (not `rounded-xl` like orders stats) and `shadow-sm` (not `shadow-xs`). Minor visual difference.

The 3 cards:

| Card | Icon | Icon bg |
|---|---|---|
| Total Inquiries | `Scissors` | `bg-[#9c7f43]/10 text-[#9c7f43]` |
| Upcoming Dates | `Calendar` | `bg-amber-50 text-amber-600` |
| This Month | `Clock` | `bg-emerald-50 text-emerald-600` |

All value colors: `text-[#252220]`

**Value font:** `text-2xl sm:text-3xl font-semibold tracking-tight`

**Label font:** `text-xs font-medium text-gray-500 uppercase tracking-wider`

**Icon box:** `p-3 rounded-lg`

---

## 6. Orders Table — `BespokeOrdersTable.tsx`

**File:** `src/components/admin/bespoke/BespokeOrdersTable.tsx`

The table receives these props from `BespokePageClient`:
```typescript
orders: AdminBespokeOrder[]
onOrderUpdated: () => void
statusFilter: string              // controlled by parent state
onStatusFilterChange: (s) => void
searchQuery: string               // controlled by parent state
onSearchChange: (s) => void
```

No internal state — it is entirely controlled by the parent (`BespokePageClient`).

### Search + Filter Bar

```
┌────────────────────────────────────────────────────────────┐
│  🔍 [Search order #, client, or item...]  🔽 Status: [▾]  │
└────────────────────────────────────────────────────────────┘
```

Container: `bg-white p-4 rounded-xl border border-gray-200 shadow-xs flex flex-col sm:flex-row gap-3 items-center justify-between`

Search input: `w-full sm:w-72`, left-padded for the icon (`pl-9`), `text-xs`, `rounded-lg`, focus ring `ring-[#9c7f43]`

Status dropdown: `text-xs border border-gray-200 rounded-lg px-2.5 py-1.5 bg-white text-gray-700`

Options:
- All Statuses (empty string)
- Processing (Crafting)
- Finished (Ready for Pickup)
- Received (Collected)
- Cancelled

### Empty State

```
┌────────────────────────────────────────┐
│          ✂ (scissors icon)             │
│     No bespoke orders found            │
│  [contextual message based on filters] │
└────────────────────────────────────────┘
```

Icon circle: `w-12 h-12 rounded-full bg-[#9c7f43]/10` with `Scissors h-6 w-6 text-[#9c7f43]`

Message changes: if `searchQuery || statusFilter` → "No orders match the current search filters." else → "Create a new bespoke order to start tracking atelier tailoring."

### Desktop Table (≥ `lg` / 1024px)

Shown at `lg:block`, hidden on smaller screens.

Container: `overflow-hidden shadow-xs ring-1 ring-gray-200 rounded-xl bg-white`

Table: `min-w-full divide-y divide-gray-200`

**Header row:** `bg-gray-50`, headers are `text-xs font-semibold text-gray-600 uppercase tracking-wider`

**Columns:**

| Column | Key data | Styling detail |
|---|---|---|
| Order # | `order.order_number` | `font-mono font-bold text-gray-900 text-xs` |
| Client | name + email + tier badge | Name: `font-medium text-gray-900`; Email: `text-gray-500 text-[11px]`; badge below |
| Bespoke Garment | name + truncated details | Name: `font-semibold text-gray-900 font-serif`; Details: `text-gray-500 text-[11px] truncate max-w-xs` |
| Financials | total / advance / remaining | Total: `font-semibold text-gray-900`; Advance: `text-emerald-700 text-[11px]`; Remaining: `text-[#9c7f43] font-bold text-[11px]` or `text-emerald-600 font-bold text-[10px] uppercase` "Fully Paid" |
| Promised Date | `order.time_frame` | `Calendar w-3.5 h-3.5 text-[#9c7f43]` icon + date text, `font-medium` |
| Status | status badge | see badge system above |
| Actions | "Manage" button | Link to `/admin/bespoke/[id]`; default: `border border-gray-300 text-gray-700`; hover: `bg-[#252220] text-white` |

Row hover: `hover:bg-gray-50/70 transition-colors`

### Mobile/Tablet Cards (< `lg`)

Grid: `grid-cols-1 md:grid-cols-2 gap-4 lg:hidden`

Each card: `bg-white rounded-xl p-5 border border-gray-200 shadow-xs space-y-3`

Card header row: order number in `font-mono text-xs font-bold text-[#9c7f43]` + status badge

Card body: bespoke name in `font-serif font-bold text-base text-gray-900` + truncated details

Info box (`bg-gray-50 rounded-lg p-3 text-xs`): Client name, Promised Date, Remaining Balance in `text-[#9c7f43] font-bold`

Action button: full-width, `bg-[#252220] hover:bg-[#383431] text-white text-xs font-medium rounded-lg`

---

## 7. Inquiries Table — `BespokeInquiriesTable.tsx`

**File:** `src/components/admin/bespoke/BespokeInquiriesTable.tsx`

**Internal state:**
```typescript
const [selectedInquiry, setSelectedInquiry] = useState<AdminBespokeInquiry | null>(null)
const [isModalOpen, setIsModalOpen] = useState(false)
```

Clicking any row or card sets `selectedInquiry` and `isModalOpen = true`. Closing modal sets both back.

### Empty State

Same pattern as orders empty state: gold scissors circle icon with message "New requests submitted through the bespoke consultation form will appear here."

### Desktop Table (≥ `md` / 768px)

Shown with `hidden md:flow-root`. Uses negative margin pattern for full-bleed table: `-mx-4 -my-2 overflow-x-auto sm:-mx-6 lg:-mx-8`.

Container: `overflow-hidden shadow-sm ring-1 ring-gray-200 sm:rounded-lg bg-white`

**Columns:**

| Column | Styling detail |
|---|---|
| Customer | Name in `font-semibold text-gray-900`; Phone as `<a href="tel:...">` with `hover:text-[#9c7f43]` |
| Preferred Date | Amber pill: `bg-amber-50 text-amber-900 text-xs font-medium border border-amber-200/60` with `Calendar h-3.5 w-3.5 text-amber-700` |
| Purpose / Details | `line-clamp-2 italic text-xs text-gray-700 bg-gray-50/80 p-2 rounded border border-gray-100` with quotes |
| Submitted | `Clock w-3 h-3 text-gray-400` + date |
| View | "Details" button: `bg-gray-50 hover:bg-gray-100 px-3 py-1.5 rounded-md text-xs border border-gray-200 shadow-2xs` |

Row hover: `hover:bg-gray-50/80 transition-colors`

### Mobile Cards (< `md`)

`md:hidden flex flex-col gap-4`

Each card: `bg-white p-4 rounded-lg shadow-sm border border-gray-200`

Header: name (`font-semibold text-gray-900 text-base`) + phone link (`text-[#9c7f43]` icon) + submitted time (top-right, `text-[11px] text-gray-400`)

Preferred date: amber inline pill

Purpose: left-border style `border-l-2 border-[#9c7f43]/40 bg-[#fbfaf8] p-2.5 rounded-r text-xs italic`

Action button: full-width `bg-gray-50 hover:bg-gray-100 py-2 rounded-md text-xs`

---

## 8. Inquiry Filters — `BespokeFilters.tsx`

**File:** `src/components/admin/bespoke/BespokeFilters.tsx`

**Internal state:**
```typescript
const [searchTerm, setSearchTerm]             = useState(searchParams.get('search') || '')
const [debouncedSearchTerm, setDebouncedSearchTerm] = useState(searchTerm)
const [dateFilter, setDateFilter]             = useState(searchParams.get('date') || '')
```

**How URL sync works:**
- State initializes from URL params (bookmarkable, server-renderable)
- Search input changes `searchTerm` immediately (for responsive UI)
- A `useEffect` with 300ms `setTimeout` debounce copies to `debouncedSearchTerm`
- A second `useEffect` watches `debouncedSearchTerm` and fires `router.push(?)` only if it differs from current URL param (prevents firing on initial render)
- Date changes fire `router.push(?)` immediately (no debounce needed)

```typescript
// Debounce effect
useEffect(() => {
  const timer = setTimeout(() => {
    setDebouncedSearchTerm(searchTerm);
  }, 300);
  return () => clearTimeout(timer);  // cleanup on every keystroke
}, [searchTerm]);

// URL push effect
useEffect(() => {
  const currentSearch = searchParams.get('search') || '';
  if (debouncedSearchTerm !== currentSearch) {
    router.push(`?${createQueryString({ search: debouncedSearchTerm || null })}`);
  }
}, [debouncedSearchTerm, ...]);
```

`createQueryString` merges new params into existing ones and always resets `page` to 1.

**Clear button:** Appears only when `Boolean(searchTerm || dateFilter)`. Resets all state and calls `router.push('/admin/bespoke')` (clears all params).

**Container:** `bg-white p-4 rounded-lg shadow-sm border border-gray-100 flex flex-col md:flex-row gap-4 items-stretch md:items-end justify-between`

**Search input:** `w-full sm:w-72`, `bg-gray-50`, `pl-9` for icon, focus ring `ring-[#9c7f43]`

**Date input:** `w-full sm:w-48`, `bg-gray-50`, same focus ring

---

## 9. Inquiry Detail Modal — `BespokeDetailModal.tsx`

**File:** `src/components/admin/bespoke/BespokeDetailModal.tsx`

No internal state — it is entirely controlled by the parent via `isOpen` prop.

**Early return guard:** `if (!isOpen || !inquiry) return null`

### Animation

Uses `AnimatePresence` + Framer Motion:

**Backdrop:**
```tsx
<motion.div
  initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
  onClick={onClose}
  className="fixed inset-0 bg-black/60 backdrop-blur-xs"
/>
```

**Modal panel:**
```tsx
<motion.div
  initial={{ opacity: 0, scale: 0.95, y: 10 }}
  animate={{ opacity: 1, scale: 1, y: 0 }}
  exit={{ opacity: 0, scale: 0.95, y: 10 }}
  transition={{ duration: 0.2 }}
  className="relative ... rounded-xl bg-white shadow-2xl sm:w-full sm:max-w-lg border border-[#9c7f43]/20"
>
```

Max width: `sm:max-w-lg` (512px). Gold border: `border-[#9c7f43]/20` (20% opacity).

### Modal Header

Background: `bg-[#252220]` (brand dark), `px-6 py-5`

Overline: `text-[10px] font-accent uppercase tracking-[0.25em] text-[#9c7f43]` → "Bespoke Inquiry"

Title: `text-lg font-serif font-semibold text-white tracking-wide` → customer name

Close button: `text-gray-400 hover:text-white`, rounded hover: `hover:bg-white/10`

### Modal Body

4 info tiles in a `grid-cols-1 sm:grid-cols-2 gap-4`:

Each tile: `p-3.5 bg-gray-50 rounded-lg border border-gray-100`

Tile header: icon (`w-3.5 h-3.5 text-[#9c7f43]`) + label (`text-[11px] uppercase tracking-wider font-medium`)

Tile value: `text-sm font-semibold text-gray-900`

Phone tile value: `<a href="tel:...">` with `text-[#9c7f43] hover:underline`

**Purpose box:**
```tsx
<div className="p-4 bg-gray-50 rounded-lg border border-gray-200">
  <p className="text-sm text-gray-800 whitespace-pre-wrap leading-relaxed">
    {inquiry.purpose}
  </p>
</div>
```

`whitespace-pre-wrap` preserves any line breaks in the purpose text.

### Modal Footer

Background: `bg-gray-50 px-6 py-4`, `border-t border-gray-100`

Only action: "Close" button — `px-4 py-2 text-sm font-medium text-gray-700 bg-white border border-gray-300 rounded-md hover:bg-gray-50 shadow-2xs`

No edit, approve, or reject actions — inquiries are read-only records.

---

## 10. Page 2 — `/admin/bespoke/create` (Create Order)

### Server Gate: `create/page.tsx`

**File:** `src/app/admin/bespoke/create/page.tsx`

Does two things:
1. Checks session — no session → `redirect('/admin-login')`
2. Checks admin role — not admin → `redirect('/')`

If both pass, renders `<CreateBespokeOrderForm />` with no props (the form manages all its own state).

---

### Form Component: `CreateBespokeOrderForm.tsx`

**File:** `src/components/admin/bespoke/CreateBespokeOrderForm.tsx`

**All state variables:**

```typescript
// Customer lookup
const [lookupEmail, setLookupEmail]               = useState('')
const [isSearchingCustomer, setIsSearchingCustomer] = useState(false)
const [customer, setCustomer]                     = useState<CustomerInfo | null>(null)
const [password, setPassword]                     = useState('')
const [lookupError, setLookupError]               = useState('')

// Inline email editing
const [isEditingEmail, setIsEditingEmail]         = useState(false)
const [editedEmail, setEditedEmail]               = useState('')
const [isCheckingEditedEmail, setIsCheckingEditedEmail] = useState(false)
const [editEmailError, setEditEmailError]         = useState('')

// Garment specs
const [bespokeName, setBespokeName]               = useState('')
const [details, setDetails]                       = useState('')
const [totalPrice, setTotalPrice]                 = useState<string>('')
const [advancePaid, setAdvancePaid]               = useState<string>('')
const [timeFrame, setTimeFrame]                   = useState('')

// Submission
const [isSubmitting, setIsSubmitting]             = useState(false)
const [formError, setFormError]                   = useState('')
```

**Derived values (computed every render, no state):**
```typescript
const numTotal = parseFloat(totalPrice) || 0
const numAdvance = parseFloat(advancePaid) || 0
const remainingBalance = Math.max(0, numTotal - numAdvance)
```

The `remainingBalance` shown in the sidebar updates live as the admin types in the price fields.

---

### Section 1 — Header & Breadcrumb

```
← Bespoke Services / Create Bespoke Order
─────────────────────────────────────────────────────
Create Bespoke Commission     [✂ Atelier Commission]
Create a custom bespoke order, track measurements...
```

**Breadcrumb:** `text-sm text-gray-500`, link `hover:text-[#9c7f43]`

**H1:** `text-2xl sm:text-3xl lg:text-4xl font-serif text-[#252220]`

**Badge:** `px-3 py-1 rounded-full text-xs font-semibold bg-[#9c7f43]/15 text-[#9c7f43] border border-[#9c7f43]/30 uppercase tracking-wider font-accent` with `Scissors w-3.5 h-3.5`

**Divider:** `border-b border-[#e5e0d8]`

---

### Section 2 — Step 1: Client Identification

This card has three visual states:

**State A — No customer selected (search form):**

```
┌──────────────────────────────────────────────────────┐
│  ① Client Identification                             │
├──────────────────────────────────────────────────────┤
│  Client Email Address *                              │
│  [client@example.com_____________] [Check Client]    │
│  {error message if any}                              │
│  Enter client email to look up past order history... │
└──────────────────────────────────────────────────────┘
```

Step number circle: `w-6 h-6 rounded-full bg-[#9c7f43]/15 text-[#9c7f43] text-xs font-bold`

Email input: `flex-1 px-3.5 py-2.5 border border-gray-300 rounded-lg text-sm focus:ring-1 focus:ring-[#9c7f43]`

"Check Client" button: `bg-[#252220] hover:bg-gray-800 text-white text-xs font-semibold uppercase tracking-wider rounded-lg`

Enter key on the email input also fires `handleLookup()`.

**State B — Customer found (customer card):**

```
┌──────────────────────────────────────────────────────┐
│  ① Client Identification               [↺ Change]   │
├──────────────────────────────────────────────────────┤
│  [🟢 icon]  Customer Name  [loyal tier] [✏️]         │
│             customer@email.com                       │
│             Phone: +977...            Lifetime:      │
│                                       NPR 150,000    │
└──────────────────────────────────────────────────────┘
```

Customer card: `bg-[#FAF8F5] rounded-xl border border-[#EFEAE2]`

Icon for existing customer: `bg-emerald-100 text-emerald-700` with `UserCheck w-5 h-5`

Icon for new customer: `bg-blue-100 text-blue-700` with `UserPlus w-5 h-5`

New customer tag: `bg-blue-50 text-blue-700 border-blue-200`

Existing customer tag: `bg-[#9c7f43]/15 text-[#9c7f43] border-[#9c7f43]/30`

Pencil edit button (small): `text-gray-400 hover:text-[#9c7f43]`

For new customers, right side shows password input: `font-mono w-40 border border-gray-300 rounded-md focus:ring-[#9c7f43]`

For existing customers, right side shows lifetime spend in `text-[#9c7f43] font-serif font-bold`

"Change Client" button (top-right of card): `text-xs text-[#9c7f43] hover:text-[#7a6333]` with `RotateCcw w-3.5 h-3.5`

**State C — Email editing mode:**

```
┌──────────────────────────────────────────────────────┐
│  Edit Client Email Address                           │
│  [edited@email.com________] [✓ Save] [✗]            │
│  {error message}                                     │
└──────────────────────────────────────────────────────┘
```

Container: `bg-gray-50 rounded-xl border border-[#9c7f43]/40`

Save button: `bg-[#9c7f43] hover:bg-[#856b35] text-white text-xs font-semibold rounded-lg`

Cancel button: `bg-gray-200 text-gray-700 text-xs font-medium rounded-lg`

After saving, re-queries `GET /api/admin/customers?email=...` to check if the new email already exists. If it does, switches to existing customer mode; if not, keeps new customer mode with updated email.

---

### Section 3 — Step 2: Garment Specifications

```
┌──────────────────────────────────────────────────────┐
│  ② Garment Specifications & Atelier Notes           │
├──────────────────────────────────────────────────────┤
│  Bespoke Item / Garment Title *                      │
│  [e.g. Double-Breasted Cashmere Overcoat___________] │
│                                                      │
│  Measurements, Fabric Code & Styling Specifications  │
│  [Enter client measurements (Chest, Shoulders...    ]│
│  [                                                  ]│
│  [5 rows textarea                                   ]│
│                                                      │
│  Promised Completion / Store Pickup Date *           │
│  [date picker___]                                    │
│  📅 Client will receive automated updates...         │
└──────────────────────────────────────────────────────┘
```

All inputs: `border border-gray-300 rounded-lg focus:ring-1 focus:ring-[#9c7f43] focus:border-[#9c7f43]`

Garment title: `px-3.5 py-2.5 text-sm`

Measurements textarea: `px-3.5 py-2.5 text-sm resize-none` (5 rows, no resize)

Date picker: `min={today ISO date}` to prevent past dates

Date helper text: `text-xs text-gray-500` with `Calendar w-3.5 h-3.5 text-[#9c7f43]`

---

### Section 4 — Step 3: Pricing

```
┌──────────────────────────────────────────────────────┐
│  ③ Agreed Pricing & Advance Payment                 │
├──────────────────────────────────────────────────────┤
│  Total Agreed Price (NPR) *    Advance Payment (NPR) │
│  NPR [95000___________]        NPR [50000___________]│
└──────────────────────────────────────────────────────┘
```

Grid: `grid-cols-1 sm:grid-cols-2 gap-4`

Both inputs have `NPR` prefix: `absolute left-3 top-1/2 -translate-y-1/2 text-xs text-gray-400 font-semibold` + `pl-12` padding on the input.

Input type: `number`, `text-sm font-semibold text-gray-900`

Total: `min="1" step="any" required`

Advance: `min="0" step="any"` (not required — defaults to 0)

---

### Section 5 — Sticky Summary Sidebar

Right column (`lg:col-span-1`), 1/3 of the grid width.

```
┌────────────────────────────────┐
│  Commission Summary            │  ← font-serif font-bold text-[#252220]
│  ─────────────────────────     │
│  CLIENT                        │  ← text-gray-500 uppercase
│  Customer Name / email         │
│                                │
│  GARMENT                       │
│  Bespoke Item Name             │
│  📅 Promised Date: 2026-02-28  │
│  ─────────────────────────     │
│  Total Amount:    NPR 95,000   │
│  Advance Paid:    NPR 50,000   │  ← text-emerald-700
│  ─────────────────────────     │
│  Balance Due at Pickup:        │
│  NPR 45,000                    │  ← text-[#9c7f43] text-lg font-serif
│  ─────────────────────────     │
│  🏪 Atelier Collection: ...    │
│                                │
│  [✂ Create Bespoke Order]      │  ← gold button
└────────────────────────────────┘
```

Container: `bg-white rounded-xl border border-[#e5e0d8] p-6 shadow-xs sticky top-6`

The `sticky top-6` makes the sidebar stick to viewport top + 24px as the admin scrolls through the long form.

Atelier notice box: `bg-[#FAF8F5] border border-[#EFEAE2] rounded-lg text-xs text-gray-600` with `Store w-4 h-4 text-[#9c7f43]`

**Submit button:** `w-full py-3 bg-[#9c7f43] hover:bg-[#856b35] text-white text-xs font-semibold uppercase tracking-wider rounded-xl shadow-xs`

Disabled when `isSubmitting || !customer`. Shows `Loader2 animate-spin` + "Commissioning Order..." during submission.

---

### Form Validation Logic

All validation runs in `handleSubmit` before the API call. Any failure sets `formError` and returns early.

```typescript
if (!customer)                      → 'Please search and select a client first.'
if (customer.isNew && !password)    → 'Please enter an initial password for the new customer.'
if (!bespokeName.trim())            → 'Please provide a bespoke garment name.'
if (numTotal <= 0)                  → 'Please provide a valid total price greater than 0.'
if (numAdvance < 0)                 → 'Advance payment cannot be negative.'
if (numAdvance > numTotal)          → 'Advance payment cannot exceed the total agreed price.'
if (!timeFrame)                     → 'Please select a promised completion date.'
```

Error is shown in a red banner: `bg-red-50 border border-red-200 rounded-xl flex items-center gap-3 text-sm text-red-700` with `AlertCircle w-5 h-5 text-red-500`

---

### Form Submit Logic

```typescript
const payload: any = {
  email: customer.email,
  bespoke_name: bespokeName.trim(),
  details: details.trim() || undefined,
  total_price: numTotal,
  advance_paid: numAdvance,
  time_frame: timeFrame,
};
if (customer.isNew) payload.password = password;

const res = await fetch('/api/admin/bespoke-orders', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(payload),
});
```

On success: `router.push(`/admin/bespoke/${json.data.id}`)` — navigates directly to the new order's detail page.

On failure: sets `formError` from `json.error || json.message || 'Failed to create order'`.

---

## 11. Page 3 — `/admin/bespoke/[id]` (Order Detail)

### Server Gate: `[id]/page.tsx`

**File:** `src/app/admin/bespoke/[id]/page.tsx`

1. Auth check → redirect to `/admin-login` if no session
2. Role check → redirect to `/` if not admin
3. Fetches bespoke order with joined profile:
   ```sql
   SELECT *, profiles!bespoke_orders_user_id_fkey (
     id, full_name, email, phone, tier, lifetime_spend, created_at
   )
   FROM bespoke_orders WHERE id = $1
   ```
4. If not found → `notFound()` (renders Next.js 404)
5. Passes the full `order` object (with nested `profiles`) to `<BespokeOrderDetailView order={order} />`

---

### Detail View: `BespokeOrderDetailView.tsx`

**File:** `src/components/admin/bespoke/BespokeOrderDetailView.tsx`

This is the most complex component in the bespoke admin section.

---

### All useState — Full List

```typescript
// The entire order object (updated optimistically on status change, notes save)
const [order, setOrder]                     = useState(initialOrder)

// Status management
const [selectedStatus, setSelectedStatus]   = useState<BespokeOrderStatus>(order.status)
const [isUpdatingStatus, setIsUpdatingStatus] = useState(false)
const [statusSuccess, setStatusSuccess]     = useState('')
const [statusError, setStatusError]         = useState('')

// Notes management
const [adminNotes, setAdminNotes]           = useState(order.admin_notes || '')
const [isSavingNotes, setIsSavingNotes]     = useState(false)
const [notesSuccess, setNotesSuccess]       = useState('')

// Custom email
const [customSubject, setCustomSubject]     = useState('')
const [customBody, setCustomBody]           = useState('')
const [isSendingEmail, setIsSendingEmail]   = useState(false)
const [emailSuccess, setEmailSuccess]       = useState('')
const [emailError, setEmailError]           = useState('')
```

**Derived value:**
```typescript
const remaining = Number(order.total_price) - Number(order.advance_paid)
const customer  = order.profiles  // the joined profile from the server
```

---

### Section 1 — Breadcrumb & Header

```
← Bespoke Services / Order #BK-2026-0007
─────────────────────────────────────────────
Order #BK-2026-0007  [Processing ▾] [Loader]
📅 Commissioned on February 10, 2026
⏰ Promised Ready Date: 2026-02-28

                                [🖨 Print Order Sheet]
```

**H1:** `text-2xl sm:text-3xl lg:text-4xl font-serif text-[#252220]`

**Divider:** `border-b border-[#e5e0d8]`

Both date/time metadata lines use `Calendar w-4 h-4 text-[#9c7f43]` and `Clock w-4 h-4 text-[#9c7f43]` icons.

The entire header section has `print:hidden` — it disappears when the page is printed.

**Print button:** `bg-white border border-[#e5e0d8] rounded-lg text-xs font-medium text-gray-700 hover:bg-gray-50 shadow-xs` with `Printer w-4 h-4`

Calls `window.print()`.

---

### Section 2 — Status Dropdown (inline in header)

```tsx
<select
  value={selectedStatus}
  onChange={(e) => handleStatusChange(e.target.value as BespokeOrderStatus)}
  disabled={isUpdatingStatus}
  className="px-3.5 py-1.5 text-xs font-semibold uppercase tracking-wider
             rounded-full border border-gray-300 bg-white text-gray-800
             shadow-xs focus:ring-1 focus:ring-[#9c7f43] disabled:opacity-50"
>
```

Shape: `rounded-full` — pill shape.

Font: `text-xs font-semibold uppercase tracking-wider`

While updating: `Loader2 w-3.5 h-3.5 animate-spin text-[#9c7f43]` appears inline right after the dropdown.

**`handleStatusChange` logic:**

```typescript
const handleStatusChange = async (newStatus: BespokeOrderStatus) => {
  if (newStatus === order.status) return;  // no-op if same status selected

  setSelectedStatus(newStatus);           // optimistic UI update
  setIsUpdatingStatus(true);
  setStatusSuccess('');
  setStatusError('');

  try {
    const res = await fetch(`/api/admin/bespoke-orders/${order.id}`, {
      method: 'PATCH',
      body: JSON.stringify({ status: newStatus }),
    });
    if (!res.ok) throw new Error(json.error);

    setOrder((prev) => ({ ...prev, status: newStatus }));  // commit to state
    setStatusSuccess(`Status successfully updated to ${newStatus}. Relevant notification emails were dispatched.`);
  } catch (err) {
    setStatusError(err.message);
    setSelectedStatus(order.status);  // revert on failure
  } finally {
    setIsUpdatingStatus(false);
  }
};
```

The optimistic update changes the dropdown value immediately (feels instant). If the API fails, it reverts back to the previous status.

---

### Section 3 — Alert Banners

Three conditional banners, all `print:hidden`:

**Success banner** (shows after status update):
```
✅ Status successfully updated to finished. Relevant notification emails were dispatched.
```
Style: `bg-emerald-50 border border-emerald-200 rounded-xl flex items-center gap-3 text-xs text-emerald-800`

**Error banner** (shows on status update failure):
```
⚠️ {error message}
```
Style: `bg-red-50 border border-red-200 rounded-xl flex items-center gap-3 text-xs text-red-800`

**"Finished" status banner** (shows only when `order.status === 'finished'`):
```
✨ Garment Ready for Atelier Collection
   This bespoke garment is finished and pressed. The customer was
   notified via email with instructions to visit the Jhamsikhel
   atelier for their final fitting and pickup.
```
Style: `bg-gradient-to-r from-[#FAF8F5] via-emerald-50/50 to-white rounded-xl border border-emerald-200 p-5 shadow-xs`
Icon circle: `w-10 h-10 rounded-full bg-emerald-100 text-emerald-700` with `Sparkles w-5 h-5`

---

### Section 4 — Garment Specifications Card

**Left column, 2/3 width** (`lg:col-span-2`).

```
┌────────────────────────────────────────────────────────────────┐
│  ✂ Garment Specifications & Atelier Measurements               │
├────────────────────────────────────────────────────────────────┤
│  Double-Breasted Cashmere Overcoat                             │  ← text-2xl font-serif font-bold
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ Chest: 42, Shoulder: 18, Waist: 36                       │  │
│  │ Fabric: Loro Piana LX-284                                │  │
│  │ Lining: Burgundy silk                                    │  │
│  └──────────────────────────────────────────────────────────┘  │
└────────────────────────────────────────────────────────────────┘
```

Card: `bg-white rounded-xl border border-[#e5e0d8] p-6 shadow-xs`

Header divider: `border-b border-[#f0ede8] pb-3`

Header label: `text-xs font-semibold text-gray-500 uppercase tracking-wider` with `Scissors w-4 h-4 text-[#9c7f43]`

Garment name: `text-2xl font-serif font-bold text-gray-900`

Details box: `mt-3 p-4 bg-[#FAF8F5] rounded-xl border border-[#EFEAE2] text-xs text-gray-700 whitespace-pre-wrap leading-relaxed`

The `whitespace-pre-wrap` preserves newlines in measurements/notes. If no details → "No additional custom details or measurements recorded." shown as the placeholder text.

---

### Section 5 — Financial Breakdown Card

```
┌────────────────────────────────────────────────────────────────┐
│  💰 Financial Breakdown & Balance                              │
├────────────────────────────────────────────────────────────────┤
│  ┌────────────────┐  ┌────────────────┐  ┌────────────────┐   │
│  │ Total Agreed   │  │ Advance        │  │ Remaining      │   │
│  │ Price          │  │ Received       │  │ Balance        │   │
│  │ NPR 95,000     │  │ NPR 50,000     │  │ NPR 45,000     │   │
│  │ (gray bg)      │  │ (emerald bg)   │  │ (amber bg)     │   │
│  └────────────────┘  └────────────────┘  └────────────────┘   │
└────────────────────────────────────────────────────────────────┘
```

Grid: `grid-cols-1 sm:grid-cols-3 gap-4`

**Total Price box:** `bg-gray-50 rounded-xl border border-gray-100`
- Label: `text-xs uppercase tracking-wider text-gray-500`
- Value: `text-xl font-serif font-bold text-gray-900`

**Advance Received box:** `bg-emerald-50/60 rounded-xl border border-emerald-100`
- Label: `text-xs uppercase tracking-wider text-emerald-700`
- Value: `text-xl font-serif font-bold text-emerald-800`

**Remaining Balance box:** `bg-amber-50/60 rounded-xl border border-amber-200`
- Label: `text-xs uppercase tracking-wider text-amber-800`
- Value: `text-xl font-serif font-bold text-[#9c7f43]`
- Subtext: `text-[10px] text-gray-500` → "Payable upon atelier pickup"

---

### Section 6 — Direct Email Card

```
┌────────────────────────────────────────────────────────────────┐
│  📧 Send Direct Email Update to Client                        │
├────────────────────────────────────────────────────────────────┤
│  [Subject: Fitting Update for Your Bespoke Commission_______] │
│                                                                │
│  [Write your email message to the client here...             ]│
│  [4 rows                                                      ]│
│                                                                │
│  {success message in emerald-700}                             │
│  {error message in red-600}                                   │
│                                                        [→ Send]│
└────────────────────────────────────────────────────────────────┘
```

Both inputs: `text-xs border border-gray-300 rounded-lg focus:ring-1 focus:ring-[#9c7f43]`

Textarea: 4 rows, `resize-none`

**Send button:** `bg-[#252220] hover:bg-gray-800 text-white text-xs font-semibold uppercase tracking-wider rounded-lg`

Disabled when: `isSendingEmail || !customSubject.trim() || !customBody.trim()`

Shows `Loader2 animate-spin` + "Sending..." during send, or `Send w-4 h-4` + "Send Email to Client" normally.

**`handleSendCustomEmail` logic:**
```typescript
const res = await fetch(`/api/admin/bespoke-orders/${order.id}`, {
  method: 'PATCH',
  body: JSON.stringify({
    custom_email_subject: customSubject.trim(),
    custom_email_body: customBody.trim(),
  }),
});
```
On success: clears both inputs and shows success message. Never triggers status email — only the custom template.

---

### Section 7 — Client Profile Card (right column)

**Right column, 1/3 width.**

```
┌──────────────────────────────────┐
│  👤 Client Profile  View CRM →   │
├──────────────────────────────────┤
│  Customer Name       [loyal tier]│
│  📧 customer@email.com           │
│  📞 +977 98XXXXXXXX              │
│  ─────────────────────────────── │
│  Lifetime Client Spend: NPR 150k │
└──────────────────────────────────┘
```

**"View CRM Profile →" link:** `text-xs text-[#9c7f43] hover:underline font-medium` — only shown when `customer?.id` exists. Links to `/admin/customers/[customer.id]`.

**Customer name:** `font-serif font-bold text-base text-gray-900` — falls back to "Walk-in Client"

**Tier badge:** `px-2 py-0.5 rounded-full text-[10px] uppercase font-bold tracking-wider bg-[#9c7f43]/15 text-[#9c7f43] border border-[#9c7f43]/30`

**Email:** `Mail w-3.5 h-3.5 text-gray-400` + span in `text-gray-600`

**Phone:** Only rendered if `customer?.phone || order.phone` is truthy. `Phone w-3.5 h-3.5 text-gray-400`

**Lifetime spend:** `border-t border-gray-100 pt-3 flex items-center justify-between`. Value in `font-semibold text-gray-900 font-serif`

---

### Section 8 — Internal Notes Card (right column)

```
┌──────────────────────────────────────────────┐
│  Internal Atelier Notes              [💾 Save]│
├──────────────────────────────────────────────┤
│  [Internal logs for master tailors...        ]│
│  [4 rows textarea                            ]│
│  {success message in emerald-600}            │
└──────────────────────────────────────────────┘
```

**Save button (inline header-right):** `text-xs text-[#9c7f43] hover:text-[#856b35] font-semibold` with `Save w-3.5 h-3.5` or `Loader2 w-3 h-3 animate-spin`. Disabled with `opacity-50` during save.

Textarea: 4 rows, `text-xs p-3 border border-gray-300 rounded-lg focus:ring-1 focus:ring-[#9c7f43] resize-none`

**`handleSaveNotes` logic:**
```typescript
const res = await fetch(`/api/admin/bespoke-orders/${order.id}`, {
  method: 'PATCH',
  body: JSON.stringify({ admin_notes: adminNotes }),
});
// On success:
setOrder((prev) => ({ ...prev, admin_notes: adminNotes }));
setNotesSuccess('Internal notes successfully saved.');
```

The order state is updated so a page refresh isn't needed to see the saved notes.

---

### Section 9 — Collection Atelier Card (right column)

```
┌──────────────────────────────────┐
│  Collection Atelier              │
├──────────────────────────────────┤
│  📍 Deana Harlande Atelier       │
│     Jhamsikhel, Lalitpur, Nepal  │
└──────────────────────────────────┘
```

Static display only. `MapPin w-4 h-4 text-[#9c7f43] shrink-0 mt-0.5`

Atelier name: `font-semibold text-gray-900`

Address: `text-gray-500 text-[11px] mt-0.5`

---

## 12. Color Token Reference

| Where used | Color | Tailwind class |
|---|---|---|
| Primary accent | `#9c7f43` | `text-[#9c7f43]`, `bg-[#9c7f43]`, `border-[#9c7f43]` |
| Primary accent hover | `#856b35` | `hover:bg-[#856b35]`, `hover:text-[#856b35]` |
| Primary accent muted bg | `#9c7f43` at 10% | `bg-[#9c7f43]/10` |
| Primary accent muted bg | `#9c7f43` at 15% | `bg-[#9c7f43]/15` |
| Primary accent muted border | `#9c7f43` at 30% | `border-[#9c7f43]/30` |
| Brand dark | `#252220` | `text-[#252220]`, `bg-[#252220]` |
| Brand dark hover | `#383431` | `hover:bg-[#383431]` |
| Brand warm border | `#e5e0d8` | `border-[#e5e0d8]` |
| Brand warm inner divider | `#f0ede8` | `border-[#f0ede8]` |
| Warm white bg | `#FAF8F5` | `bg-[#FAF8F5]` |
| Warm white border | `#EFEAE2` | `border-[#EFEAE2]` |
| Modal inquiry bg | `#fbfaf8` | `bg-[#fbfaf8]` |
| Processing badge bg | amber-50 | `bg-amber-50` |
| Processing badge text | amber-800 | `text-amber-800` |
| Finished badge bg | emerald-50 | `bg-emerald-50` |
| Received badge bg | blue-50 | `bg-blue-50` |
| Cancelled badge bg | red-50 | `bg-red-50` |

---

## 13. Typography Reference

| Element | Font | Size | Weight | Class |
|---|---|---|---|---|
| Page headings | `font-serif` (Source Serif 4) | `text-2xl` to `text-4xl` | bold | `font-serif font-bold` |
| Card section titles | `font-serif` | `text-base` | bold | `font-serif font-bold` |
| Garment name in table | `font-serif` | `text-base` | bold | `font-serif font-bold` |
| Garment name in detail | `font-serif` | `text-2xl` | bold | `text-2xl font-serif font-bold` |
| Order number | monospace | `text-xs` | bold | `font-mono font-bold` |
| Card header labels | `font-sans` | `text-xs` | semibold | `text-xs font-semibold uppercase tracking-wider` |
| Table header cells | `font-sans` | `text-xs` | semibold | `text-xs font-semibold text-gray-600 uppercase tracking-wider` |
| Table body text | `font-sans` | `text-xs` to `text-sm` | varies | |
| Badges/pills | `font-sans` | `text-[10px]` | bold | `text-[10px] uppercase font-bold tracking-wider` |
| Button text | `font-sans` | `text-xs` | semibold | `text-xs font-semibold uppercase tracking-wider` |
| "Atelier Commission" badge | `font-accent` (Aboreto) | `text-xs` | semibold | `font-accent text-xs` |
| Modal overline | `font-accent` | `text-[10px]` | — | `font-accent uppercase tracking-[0.25em]` |
| Input text | `font-sans` | `text-xs` to `text-sm` | varies | |

---

## 14. Icon Reference (Lucide)

All icons from `lucide-react`.

| Icon | Where used | Size | Color |
|---|---|---|---|
| `Scissors` | Main header, stats, empty states, badges | `w-4 h-4`, `w-5 h-5`, `w-6 h-6` | `text-[#9c7f43]` |
| `Plus` | "Create Bespoke Order" button | `w-4 h-4` | white |
| `ClipboardList` | Inquiries tab | `w-4 h-4` | tab color |
| `Clock` | Processing badge, stats, header metadata | `w-3 h-3`, `w-4 h-4`, `w-5 h-5` | `text-amber-600`, `text-[#9c7f43]` |
| `CheckCircle2` | Finished badge, Received badge, success banner | `w-3 h-3`, `w-4 h-4` | emerald or blue |
| `XCircle` | Cancelled badge | `w-3 h-3` | red-600 |
| `Eye` | "Manage" / "Details" buttons | `w-3.5 h-3.5` | inherited |
| `Search` | Search inputs | `w-4 h-4` | `text-gray-400` |
| `Filter` | Orders filter bar | `w-3.5 h-3.5` | `text-gray-400` |
| `Calendar` | Promised date, date filter, metadata | `w-3.5 h-3.5`, `w-4 h-4` | `text-[#9c7f43]` |
| `Phone` | Customer phone in table/modal | `w-3 h-3`, `w-3.5 h-3.5` | `text-gray-400`, `text-[#9c7f43]` |
| `User` | Client profile card header | `w-4 h-4` | `text-[#9c7f43]` |
| `Mail` | Email card header, customer email | `w-4 h-4`, `w-3.5 h-3.5` | `text-[#9c7f43]`, `text-gray-400` |
| `Send` | Send email button | `w-4 h-4` | white |
| `Save` | Save notes button | `w-3.5 h-3.5` | `text-[#9c7f43]` |
| `MapPin` | Collection atelier card | `w-4 h-4` | `text-[#9c7f43]` |
| `Printer` | Print button | `w-4 h-4` | `text-gray-700` |
| `ArrowLeft` | Breadcrumb back | `w-4 h-4` | inherited |
| `Loader2` | All loading spinners | `w-3 to w-8 h-3 to h-8` | `text-[#9c7f43]` or white |
| `AlertCircle` | Error banners | `w-4 h-4`, `w-5 h-5` | red |
| `Sparkles` | "Finished" status banner | `w-5 h-5` | `text-emerald-700` |
| `DollarSign` | Financial breakdown header | `w-4 h-4` | `text-[#9c7f43]` |
| `Store` | Atelier notice in create form | `w-4 h-4` | `text-[#9c7f43]` |
| `UserCheck` | Existing customer indicator | `w-5 h-5` | `text-emerald-700` |
| `UserPlus` | New customer indicator | `w-5 h-5` | `text-blue-700` |
| `RotateCcw` | "Change Client" button | `w-3.5 h-3.5` | inherited |
| `Pencil` | Email edit button | `w-3.5 h-3.5` | `text-gray-400` |
| `Check` | Save edited email | `w-3.5 h-3.5` | white |
| `X` | Cancel email edit, modal close | `w-3.5 h-3.5`, `w-5 h-5` | inherited |
| `FileText` | Inquiry purpose header in modal | `w-4 h-4` | `text-[#9c7f43]` |

---

## 15. State Management Architecture

```
/admin/bespoke
│
├── SERVER (page.tsx)
│   ├── Fetches: inquiry counts (3 parallel), paginated inquiries
│   └── Passes as props → BespokePageClient
│
└── CLIENT (BespokePageClient)
    ├── LOCAL STATE: activeTab, ordersSearch, ordersStatusFilter, ordersPage
    ├── REACT QUERY: ['admin-bespoke-orders', search, status, page]
    │   └── Fetches from: GET /api/admin/bespoke-orders
    ├── COMPUTED: stats object from orders.reduce()
    │
    ├── Tab 1 (Sales) renders:
    │   ├── BespokeOrdersStats  ← pure display, all data from parent
    │   └── BespokeOrdersTable  ← controlled (search/filter state in parent)
    │       └── links to /admin/bespoke/[id]
    │
    └── Tab 2 (Inquiries) renders:
        ├── BespokeStats        ← pure display, props from server
        ├── BespokeFilters      ← own state + URL sync (independent)
        ├── BespokeInquiriesTable
        │   ├── LOCAL STATE: selectedInquiry, isModalOpen
        │   └── BespokeDetailModal (read-only, no API calls)
        └── Pagination          ← server-driven via URL params

/admin/bespoke/create
│
└── CLIENT (CreateBespokeOrderForm)
    ├── LOCAL STATE: all form fields, customer lookup, submission
    ├── API calls: GET /api/admin/customers (lookup), POST /api/admin/bespoke-orders (submit)
    └── On success → router.push to /admin/bespoke/[new_id]

/admin/bespoke/[id]
│
├── SERVER ([id]/page.tsx)
│   ├── Fetches: single bespoke order + joined profile
│   └── Passes full order object → BespokeOrderDetailView
│
└── CLIENT (BespokeOrderDetailView)
    ├── LOCAL STATE: order (full), selectedStatus, adminNotes, email fields
    ├── 3 independent PATCH operations (status, notes, custom email)
    │   └── All call: PATCH /api/admin/bespoke-orders/[id]
    ├── Optimistic updates on status change (reverts on error)
    ├── Order state updated after save (no page refresh needed)
    └── print:hidden on all action sections (clean print layout)
```
