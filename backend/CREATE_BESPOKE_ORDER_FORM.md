# Create Bespoke Order Form — Complete UI & Code Documentation

Everything about the form that opens when you click **+ CREATE BESPOKE ORDER** in the admin panel. Every field, every state, every color, every validation rule, every API call — inch by inch.

---

## Table of Contents

1. [How to Access](#1-how-to-access)
2. [Page Layout Overview](#2-page-layout-overview)
3. [All State Variables](#3-all-state-variables)
4. [Derived / Computed Values](#4-derived--computed-values)
5. [Section: Breadcrumb & Page Header](#5-section-breadcrumb--page-header)
6. [Error Banner](#6-error-banner)
7. [Form Grid Layout](#7-form-grid-layout)
8. [Step 1 — Client Identification Card](#8-step-1--client-identification-card)
   - [Sub-State A: No customer yet (email search)](#sub-state-a-no-customer-yet-email-search)
   - [Sub-State B: Customer found (customer card)](#sub-state-b-customer-found-customer-card)
   - [Sub-State C: Email editing mode](#sub-state-c-email-editing-mode)
   - [Customer lookup API call](#customer-lookup-api-call)
   - [New customer password handling](#new-customer-password-handling)
9. [Step 2 — Garment Specifications Card](#9-step-2--garment-specifications-card)
10. [Step 3 — Pricing Card](#10-step-3--pricing-card)
11. [Right Column — Commission Summary Sidebar](#11-right-column--commission-summary-sidebar)
12. [Submit Button Logic](#12-submit-button-logic)
13. [Full Validation Rules](#13-full-validation-rules)
14. [API Payload Sent on Submit](#14-api-payload-sent-on-submit)
15. [After Submit — Success & Error](#15-after-submit--success--error)
16. [Color & Style Token Reference](#16-color--style-token-reference)
17. [Typography Reference](#17-typography-reference)
18. [Complete Code Reference](#18-complete-code-reference)

---

## 1. How to Access

**Route:** `/admin/bespoke/create`

**Entry point:** The gold `+ CREATE BESPOKE ORDER` button in the top-right of `/admin/bespoke`.

**Button code:**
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

**Server gate** (`src/app/admin/bespoke/create/page.tsx`):
1. Checks `supabase.auth.getSession()` → no session → `redirect('/admin-login')`
2. Checks `profiles.role` → not `'admin'` → `redirect('/')`
3. Renders `<CreateBespokeOrderForm />` with zero props

---

## 2. Page Layout Overview

```
┌─────────────────────────────────────────────────────────────────────────┐
│  ← Bespoke Services / Create Bespoke Order                              │  ← breadcrumb
│                                                                          │
│  Create Bespoke Commission         [✂ Atelier Commission]               │  ← h1 + badge
│  Create a custom bespoke order, track measurements...                   │  ← subtitle
│  ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━   │  ← divider
│                                                                          │
│  {error banner if any}                                                   │
│                                                                          │
│  ┌────────────────────────────────────────┐  ┌─────────────────────┐   │
│  │  STEP 1: Client Identification         │  │  Commission Summary  │   │
│  │  STEP 2: Garment Specifications        │  │  (sticky sidebar)    │   │
│  │  STEP 3: Pricing                       │  │                      │   │
│  └────────────────────────────────────────┘  └─────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────┘
```

**Outer container:** `max-w-7xl mx-auto space-y-8 pb-20`

**Form grid:** `grid grid-cols-1 lg:grid-cols-3 gap-8`

- Left (steps): `lg:col-span-2` = 2/3 width
- Right (summary sidebar): `lg:col-span-1` = 1/3 width, `sticky top-6`

---

## 3. All State Variables

```typescript
// ── Customer lookup ──
const [lookupEmail, setLookupEmail]                     = useState('')
const [isSearchingCustomer, setIsSearchingCustomer]     = useState(false)
const [customer, setCustomer]                           = useState<CustomerInfo | null>(null)
const [password, setPassword]                           = useState('')
const [lookupError, setLookupError]                     = useState('')

// ── Inline email editing (after customer found) ──
const [isEditingEmail, setIsEditingEmail]               = useState(false)
const [editedEmail, setEditedEmail]                     = useState('')
const [isCheckingEditedEmail, setIsCheckingEditedEmail] = useState(false)
const [editEmailError, setEditEmailError]               = useState('')

// ── Garment specs ──
const [bespokeName, setBespokeName]                     = useState('')
const [details, setDetails]                             = useState('')
const [timeFrame, setTimeFrame]                         = useState('')

// ── Pricing ──
const [totalPrice, setTotalPrice]                       = useState<string>('')
const [advancePaid, setAdvancePaid]                     = useState<string>('')

// ── Submission ──
const [isSubmitting, setIsSubmitting]                   = useState(false)
const [formError, setFormError]                         = useState('')
```

**CustomerInfo type:**
```typescript
interface CustomerInfo {
  id?:             string
  email:           string
  isNew:           boolean
  name?:           string
  phone?:          string
  tier?:           string
  lifetime_spend?: number
}
```

---

## 4. Derived / Computed Values

Computed every render from the string state — no extra `useState` needed:

```typescript
const numTotal          = parseFloat(totalPrice) || 0
const numAdvance        = parseFloat(advancePaid) || 0
const remainingBalance  = Math.max(0, numTotal - numAdvance)
```

The sidebar shows all three live as the admin types. `Math.max(0, ...)` ensures the remaining balance never shows negative even if someone types advance > total.

---

## 5. Section: Breadcrumb & Page Header

```
← Bespoke Services / Create Bespoke Order
──────────────────────────────────────────────────────────────
Create Bespoke Commission     [✂ Atelier Commission]
Create a custom bespoke order, track measurements, and
trigger automated store collection alerts.
```

**Breadcrumb:**
```tsx
<nav className="flex items-center text-sm text-gray-500">
  <Link href="/admin/bespoke" className="hover:text-[#9c7f43] transition-colors flex items-center gap-1">
    <ArrowLeft className="w-4 h-4" />
    Bespoke Services
  </Link>
  <span className="mx-2 text-gray-300">/</span>
  <span className="text-gray-900 font-medium">Create Bespoke Order</span>
</nav>
```

- Link text: `text-sm text-gray-500`, hover `text-[#9c7f43]`
- `ArrowLeft` icon: `w-4 h-4`
- Separator: `text-gray-300`
- Current page: `text-gray-900 font-medium`

**H1:**
```tsx
<h1 className="text-2xl sm:text-3xl lg:text-4xl font-serif text-[#252220]">
  Create Bespoke Commission
</h1>
```

**Badge beside H1:**
```tsx
<span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs
                 font-semibold bg-[#9c7f43]/15 text-[#9c7f43]
                 border border-[#9c7f43]/30 uppercase tracking-wider font-accent">
  <Scissors className="w-3.5 h-3.5" />
  Atelier Commission
</span>
```

- Background: `bg-[#9c7f43]/15` (15% opacity gold)
- Text: `text-[#9c7f43]`
- Border: `border-[#9c7f43]/30`
- Font: `font-accent` (Aboreto), `text-xs`, uppercase, `tracking-wider`

**Subtitle:** `text-sm text-gray-500`

**Divider:** `border-b border-[#e5e0d8]`

---

## 6. Error Banner

Appears at the top of the form when any validation fails on submit, or when the API returns an error.

```tsx
{formError && (
  <div className="p-4 bg-red-50 border border-red-200 rounded-xl
                  flex items-center gap-3 text-sm text-red-700">
    <AlertCircle className="w-5 h-5 shrink-0 text-red-500" />
    <span>{formError}</span>
  </div>
)}
```

- Background: `bg-red-50`
- Border: `border-red-200`
- Shape: `rounded-xl`
- Text: `text-sm text-red-700`
- Icon: `AlertCircle w-5 h-5 text-red-500`

---

## 7. Form Grid Layout

```tsx
<form onSubmit={handleSubmit} className="grid grid-cols-1 lg:grid-cols-3 gap-8">
  {/* Left: 3 step cards stacked vertically */}
  <div className="lg:col-span-2 space-y-6">
    {/* Step 1 card */}
    {/* Step 2 card */}
    {/* Step 3 card */}
  </div>

  {/* Right: sticky summary sidebar */}
  <div className="space-y-6">
    <div className="bg-white rounded-xl border border-[#e5e0d8] p-6 shadow-xs
                    space-y-6 sticky top-6">
      {/* Summary content */}
    </div>
  </div>
</form>
```

All step cards share the same card pattern:
```tsx
<div className="bg-white rounded-xl border border-[#e5e0d8] p-6 shadow-xs space-y-4">
  <h2 className="text-sm font-semibold uppercase tracking-wider text-gray-800
                 flex items-center gap-2 border-b border-[#f0ede8] pb-3">
    <span className="w-6 h-6 rounded-full bg-[#9c7f43]/15 text-[#9c7f43]
                     flex items-center justify-center text-xs font-bold">
      {stepNumber}
    </span>
    {stepTitle}
  </h2>
  {/* step content */}
</div>
```

**Step number circle:** `w-6 h-6 rounded-full bg-[#9c7f43]/15 text-[#9c7f43] text-xs font-bold`

---

## 8. Step 1 — Client Identification Card

**Step header:** `① Client Identification`

The card renders one of **three visual states** based on whether a customer has been looked up and whether the email is being edited.

---

### Sub-State A: No customer yet (email search)

```
┌──────────────────────────────────────────────────────────────┐
│  ① Client Identification                                     │
├──────────────────────────────────────────────────────────────┤
│  Client Email Address *                                      │
│  [client@example.com_____________________________] [Check]  │
│  {error message if any}                                      │
│  Enter client email to look up past order history...         │
└──────────────────────────────────────────────────────────────┘
```

**Email input:**
```tsx
<input
  type="email"
  value={lookupEmail}
  onChange={(e) => setLookupEmail(e.target.value)}
  onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); handleLookup(); } }}
  placeholder="client@example.com"
  className="flex-1 px-3.5 py-2.5 border border-gray-300 rounded-lg text-sm
             focus:outline-hidden focus:ring-1 focus:ring-[#9c7f43] focus:border-[#9c7f43]"
/>
```

- Press `Enter` triggers lookup (same as clicking the button)
- `focus:ring-[#9c7f43]` — gold focus ring

**"Check Client" button:**
```tsx
<button
  type="button"
  onClick={handleLookup}
  disabled={isSearchingCustomer || !lookupEmail}
  className="px-5 py-2.5 bg-[#252220] hover:bg-gray-800 text-white text-xs
             font-semibold uppercase tracking-wider rounded-lg transition-colors
             flex items-center gap-2 disabled:opacity-50"
>
  {isSearchingCustomer ? <Loader2 className="w-4 h-4 animate-spin" /> : <Search className="w-4 h-4" />}
  Check Client
</button>
```

- Background: `bg-[#252220]` (brand dark), hover `bg-gray-800`
- Shows spinner during lookup, search icon normally
- Disabled when empty input or already searching

**Helper text:** `text-xs text-gray-500`

**Error text:** `text-xs text-red-600`

---

### Sub-State B: Customer found (customer card)

Renders after `handleLookup()` completes. Two variants: **existing customer** and **new customer**.

```
┌────────────────────────────────────────────────────────────────────┐
│  ① Client Identification                        [↺ Change Client] │
├────────────────────────────────────────────────────────────────────┤
│  [🟢 icon]  Customer Name  [loyal tier] [✏]                        │
│             customer@email.com                                      │
│             Phone: +977...                     Lifetime: NPR 150k  │
└────────────────────────────────────────────────────────────────────┘
```

**Customer card container:** `bg-[#FAF8F5] rounded-xl border border-[#EFEAE2]`

**Avatar icon (left):**
- Existing: `bg-emerald-100 text-emerald-700` with `UserCheck w-5 h-5`
- New: `bg-blue-100 text-blue-700` with `UserPlus w-5 h-5`
- Size: `w-11 h-11 rounded-full`

**Customer name:** `font-serif font-bold text-gray-900 text-base`

**Tier badge (existing customer):**
```tsx
<span className="text-[10px] uppercase font-bold tracking-wider px-2 py-0.5
                 rounded-full border bg-[#9c7f43]/15 text-[#9c7f43] border-[#9c7f43]/30">
  {customer.tier} Tier
</span>
```

**New customer badge:**
```tsx
<span className="text-[10px] uppercase font-bold tracking-wider px-2 py-0.5
                 rounded-full border bg-blue-50 text-blue-700 border-blue-200">
  New Client
</span>
```

**Pencil edit button** (opens email editing mode):
```tsx
<button type="button"
  onClick={() => { setEditedEmail(customer.email); setIsEditingEmail(true); setEditEmailError(''); }}
  className="text-gray-400 hover:text-[#9c7f43] ml-1"
  title="Edit email">
  <Pencil className="w-3.5 h-3.5" />
</button>
```

**Email text:** `text-xs text-gray-500`

**Phone text (if available):** `text-xs text-gray-500 mt-0.5`

**Right side — existing customer:** Shows lifetime spend:
```tsx
<div className="text-right">
  <p className="text-[11px] uppercase tracking-wider text-gray-500">Lifetime Spend</p>
  <p className="text-sm font-serif font-bold text-[#9c7f43]">
    NPR {customer.lifetime_spend.toLocaleString('en-US')}
  </p>
</div>
```

**Right side — new customer:** Shows password input:
```tsx
<div className="sm:text-right bg-white p-3 rounded-lg border border-blue-100">
  <label className="block text-[11px] font-semibold text-gray-600 mb-1">
    Account Initial Password <span className="text-red-500">*</span>
  </label>
  <input
    type="text"
    required
    value={password}
    onChange={(e) => setPassword(e.target.value)}
    className="px-3 py-1.5 text-xs border border-gray-300 rounded-md
               font-mono w-40 focus:ring-1 focus:ring-[#9c7f43]"
    placeholder="Password"
  />
</div>
```

- Font: `font-mono` — monospaced for password display
- Width: `w-40` (160px)
- Input type: `text` (not password) so admin can see it

**"Change Client" button (top-right of card):**
```tsx
<button type="button" onClick={handleResetCustomer}
  className="text-xs text-[#9c7f43] hover:text-[#7a6333] font-medium
             flex items-center gap-1 transition-colors">
  <RotateCcw className="w-3.5 h-3.5" />
  Change Client
</button>
```

Clicking this calls `handleResetCustomer()` which resets: `customer → null`, `password → ''`, `lookupError → ''`, `isEditingEmail → false`.

---

### Sub-State C: Email editing mode

Shown when admin clicks the pencil icon on a found customer.

```
┌────────────────────────────────────────────────────────────────┐
│  Edit Client Email Address                                     │
│  [edited@email.com___________________] [✓ Save] [✗ Cancel]    │
│  {error message}                                               │
└────────────────────────────────────────────────────────────────┘
```

**Container:** `bg-gray-50 rounded-xl border border-[#9c7f43]/40`

**Save button:** `bg-[#9c7f43] hover:bg-[#856b35] text-white text-xs font-semibold rounded-lg`

Shows `Loader2 animate-spin` during the re-check API call.

**Cancel button:** `bg-gray-200 text-gray-700 text-xs font-medium rounded-lg` with `X w-3.5 h-3.5`

**After saving:** Re-queries `GET /api/admin/customers?email=...`. If the new email exists in the system → switches to existing customer mode. If not → keeps new customer mode with updated email.

---

### Customer lookup API call

```typescript
const handleLookup = async () => {
  const cleanEmail = lookupEmail.trim().toLowerCase()

  // Client-side validation
  if (!cleanEmail || !cleanEmail.includes('@')) {
    setLookupError('Please enter a valid email address.')
    return
  }

  setIsSearchingCustomer(true)
  setLookupError('')

  const res  = await fetch(`/api/admin/customers?email=${encodeURIComponent(cleanEmail)}`)
  const data = await res.json()

  const exists  = data.data && data.data.length > 0
  const profile = exists ? data.data[0] : null

  if (exists) {
    // Existing customer — populate card
    setCustomer({
      id:             profile.id,
      email:          cleanEmail,
      isNew:          false,
      name:           profile.full_name || undefined,
      phone:          profile.phone || undefined,
      tier:           profile.tier || 'regular',
      lifetime_spend: profile.lifetime_spend || 0,
    })
  } else {
    // New customer — auto-generate password
    setCustomer({ email: cleanEmail, isNew: true, tier: 'regular' })
    setPassword(Math.random().toString(36).slice(-8) + '!A1')
    // e.g. "xk7m9p2q!A1" — always ends with !A1 for complexity requirement
  }
}
```

**Auto-generated password formula:** `Math.random().toString(36).slice(-8) + '!A1'`
- Always 11 chars: 8 random alphanumeric + `!A1`
- Satisfies typical password complexity (special char + uppercase + number)
- Shown in plain text so admin can share it with the customer

---

### New customer password handling

When `customer.isNew === true`:
- Password field is shown and pre-filled with the auto-generated value
- Admin can change it
- Password is included in the POST payload: `payload.password = password`
- Backend creates a Supabase auth user: `email_confirm: true` (no verification email), `created_via: 'bespoke_order'`
- Customer receives login instructions in their order confirmation email

---

## 9. Step 2 — Garment Specifications Card

**Step header:** `② Garment Specifications & Atelier Notes`

```
┌──────────────────────────────────────────────────────────────────┐
│  ② Garment Specifications & Atelier Notes                       │
├──────────────────────────────────────────────────────────────────┤
│                                                                  │
│  Bespoke Item / Garment Title *                                  │
│  [e.g. Double-Breasted Cashmere Overcoat, Midnight Silk Tuxedo] │
│                                                                  │
│  Measurements, Fabric Code & Styling Specifications              │
│  [Enter client measurements (Chest, Shoulders, Waist, Sleeve,  ]│
│  [Inseam), selected Italian mill fabric, lining choice, lapel  ]│
│  [styling, button details, or custom embroidery.               ]│
│  [5 rows                                                        ]│
│                                                                  │
│  Promised Completion / Store Pickup Date *                       │
│  [date picker min=today]                                         │
│  📅 Client will receive automated updates inviting them...       │
└──────────────────────────────────────────────────────────────────┘
```

### Field 1 — Garment Title

```tsx
<input
  type="text"
  required
  value={bespokeName}
  onChange={(e) => setBespokeName(e.target.value)}
  placeholder="e.g. Double-Breasted Cashmere Overcoat, Midnight Silk Tuxedo"
  className="w-full px-3.5 py-2.5 border border-gray-300 rounded-lg text-sm
             focus:outline-hidden focus:ring-1 focus:ring-[#9c7f43] focus:border-[#9c7f43]"
/>
```

- Required field (`required` HTML attribute)
- Placeholder shows real garment name examples
- Focus: gold ring `ring-[#9c7f43]`

### Field 2 — Measurements & Specifications

```tsx
<textarea
  rows={5}
  value={details}
  onChange={(e) => setDetails(e.target.value)}
  placeholder="Enter client measurements (Chest, Shoulders, Waist, Sleeve, Inseam),
               selected Italian mill fabric, lining choice, lapel styling,
               button details, or custom embroidery."
  className="w-full px-3.5 py-2.5 border border-gray-300 rounded-lg text-sm
             focus:outline-hidden focus:ring-1 focus:ring-[#9c7f43]
             focus:border-[#9c7f43] resize-none"
/>
```

- **5 rows** tall
- `resize-none` — cannot be resized by user (keeps layout clean)
- **Not required** — measurements can be recorded later
- Stored as `TEXT` in DB, `whitespace-pre-wrap` on the detail view preserves line breaks

### Field 3 — Promised Completion Date

```tsx
<input
  type="date"
  required
  value={timeFrame}
  min={new Date().toISOString().split('T')[0]}  // today's date as YYYY-MM-DD
  onChange={(e) => setTimeFrame(e.target.value)}
  className="w-full px-3.5 py-2.5 border border-gray-300 rounded-lg text-sm
             focus:outline-hidden focus:ring-1 focus:ring-[#9c7f43]"
/>
```

- `min={today}` — past dates are disabled in the date picker
- Required
- Helper text below: `text-xs text-gray-500` with `Calendar w-3.5 h-3.5 text-[#9c7f43]`
  - "Client will receive automated updates inviting them to the atelier around this date."

---

## 10. Step 3 — Pricing Card

**Step header:** `③ Agreed Pricing & Advance Payment`

```
┌──────────────────────────────────────────────────────────────┐
│  ③ Agreed Pricing & Advance Payment                         │
├──────────────────────────────────────────────────────────────┤
│  Total Agreed Price (NPR) *    Advance Payment Received (NPR)│
│  NPR [95000_______________]    NPR [50000_______________]    │
└──────────────────────────────────────────────────────────────┘
```

**Grid:** `grid-cols-1 sm:grid-cols-2 gap-4`

Both inputs share the same prefix pattern:
```tsx
<div className="relative">
  <span className="absolute left-3 top-1/2 -translate-y-1/2
                   text-xs text-gray-400 font-semibold">
    NPR
  </span>
  <input
    type="number"
    className="w-full pl-12 pr-3.5 py-2.5 border border-gray-300 rounded-lg
               text-sm font-semibold text-gray-900
               focus:outline-hidden focus:ring-1 focus:ring-[#9c7f43]"
  />
</div>
```

- `pl-12` — 48px left padding to clear the "NPR" prefix
- `font-semibold text-gray-900` — price values are bold for clarity

### Total Price input

```tsx
<input
  type="number"
  min="1"
  step="any"
  required
  value={totalPrice}
  onChange={(e) => setTotalPrice(e.target.value)}
  placeholder="95000"
/>
```

- `min="1"` — must be positive
- `step="any"` — allows decimals
- Required

### Advance Payment input

```tsx
<input
  type="number"
  min="0"
  step="any"
  value={advancePaid}
  onChange={(e) => setAdvancePaid(e.target.value)}
  placeholder="50000"
/>
```

- `min="0"` — zero is allowed (no advance)
- **Not required** — defaults to 0 if left blank
- Max is validated on submit: `numAdvance > numTotal` → error

---

## 11. Right Column — Commission Summary Sidebar

```
┌────────────────────────────────────┐
│  Commission Summary                │  ← font-serif font-bold text-[#252220]
│  ─────────────────────────         │
│  CLIENT                            │  ← text-gray-500 uppercase tracking-wider
│  Customer Name / email             │
│  customer@email.com                │
│  ─────────────────────────         │
│  GARMENT                           │
│  Bespoke Item Name                 │  ← font-serif font-bold
│  📅 Promised Date: 2026-02-28      │  ← Calendar icon text-[#9c7f43]
│  ─────────────────────────         │
│  Total Amount:        NPR 95,000   │
│  Advance Paid:        NPR 50,000   │  ← text-emerald-700
│  ─────────────────────────         │
│  Balance Due at Pickup:            │
│  NPR 45,000                        │  ← text-[#9c7f43] text-lg font-serif
│  ─────────────────────────         │
│  🏪 Atelier Collection: Garment    │
│     will be prepared at Jhamsikhel │
│                                    │
│  [✂ Create Bespoke Order]          │  ← gold submit button
└────────────────────────────────────┘
```

**Container:** `bg-white rounded-xl border border-[#e5e0d8] p-6 shadow-xs sticky top-6`

The `sticky top-6` makes the sidebar stick while scrolling through the long form.

**Live updates:** Every section of the sidebar updates in real-time as the admin types. No submit needed to see the preview — it's all computed from local state.

**Sidebar sections:**

| Section | Font | Color |
|---|---|---|
| "Commission Summary" title | `font-serif font-bold` | `text-[#252220]` |
| Section labels (CLIENT, GARMENT) | `uppercase tracking-wider font-medium` | `text-gray-500` |
| Customer name | `font-semibold` | `text-gray-900` |
| Customer email | normal | `text-gray-500` |
| Garment name | `font-serif font-bold` | `text-gray-900` |
| Promised date | `flex items-center gap-1` | `text-gray-600` with `Calendar text-[#9c7f43]` |
| "Total Amount:" | normal | `text-gray-600` |
| Total value | `font-semibold` | `text-gray-900` |
| "Advance Paid:" | normal | `text-gray-600` |
| Advance value | `font-semibold` | `text-emerald-700` |
| "Balance Due at Pickup:" | `font-bold` | `text-gray-900` |
| Balance value | `font-bold font-serif text-lg` | `text-[#9c7f43]` |

**Atelier notice box:**
```tsx
<div className="p-3 bg-[#FAF8F5] border border-[#EFEAE2] rounded-lg
                text-xs text-gray-600 flex items-start gap-2">
  <Store className="w-4 h-4 text-[#9c7f43] shrink-0 mt-0.5" />
  <span>
    <strong>Atelier Collection:</strong> Garment will be prepared and
    fitted at the Jhamsikhel atelier.
  </span>
</div>
```

---

## 12. Submit Button Logic

```tsx
<button
  type="submit"
  disabled={isSubmitting || !customer}
  className="w-full py-3 bg-[#9c7f43] hover:bg-[#856b35] text-white text-xs
             font-semibold uppercase tracking-wider rounded-xl shadow-xs
             transition-colors flex items-center justify-center gap-2
             disabled:opacity-50"
>
  {isSubmitting ? (
    <>
      <Loader2 className="w-4 h-4 animate-spin" />
      Commissioning Order...
    </>
  ) : (
    <>
      <Scissors className="w-4 h-4" />
      Create Bespoke Order
    </>
  )}
</button>
```

**Disabled conditions:**
- `isSubmitting` — during the API call
- `!customer` — no customer selected yet

**States:**
- Normal: gold background `#9c7f43`, `Scissors` icon, "Create Bespoke Order"
- Loading: `Loader2 animate-spin`, "Commissioning Order..."
- Disabled: `opacity-50`

---

## 13. Full Validation Rules

All checked **in order** in `handleSubmit`. First failure sets `formError` and `return` — only one error shown at a time.

```typescript
// 1. Customer must be selected
if (!customer)
  → 'Please search and select a client first.'

// 2. New customer needs a password
if (customer.isNew && !password)
  → 'Please enter an initial password for the new customer.'

// 3. Garment name required
if (!bespokeName.trim())
  → 'Please provide a bespoke garment name.'

// 4. Total price must be > 0
if (numTotal <= 0)
  → 'Please provide a valid total price greater than 0.'

// 5. Advance must be non-negative
if (numAdvance < 0)
  → 'Advance payment cannot be negative.'

// 6. Advance cannot exceed total
if (numAdvance > numTotal)
  → 'Advance payment cannot exceed the total agreed price.'

// 7. Promised date required
if (!timeFrame)
  → 'Please select a promised completion date.'
```

---

## 14. API Payload Sent on Submit

```typescript
const payload: any = {
  email:        customer.email,
  bespoke_name: bespokeName.trim(),
  details:      details.trim() || undefined,  // omitted if empty
  total_price:  numTotal,
  advance_paid: numAdvance,
  time_frame:   timeFrame,                    // ISO date string "YYYY-MM-DD"
}

// Only for new customers:
if (customer.isNew) payload.password = password

// API call:
const res = await fetch('/api/admin/bespoke-orders', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(payload),
})
```

**What the backend does with this:**
1. Validates with Zod schema
2. Checks `advance_paid > total_price` → 400
3. Looks up email in `profiles` table
4. If new: creates Supabase auth account + profile row
5. Generates `BK-YYYY-NNNN` order number via RPC
6. Inserts into `bespoke_orders` with `status = 'processing'`
7. Sends confirmation email to customer
8. Sends notification email to admin
9. Returns `{ id, order_number, is_new_customer }`

---

## 15. After Submit — Success & Error

**On success:**
```typescript
router.push(`/admin/bespoke/${json.data.id}`)
```
Admin is immediately taken to the detail page of the newly created order. No success toast — the navigation itself is the confirmation.

**On API error:**
```typescript
setFormError(json.error || json.message || 'Failed to create order')
setIsSubmitting(false)
// User stays on the form, error banner appears at top
```

---

## 16. Color & Style Token Reference

| Element | Color | Tailwind |
|---|---|---|
| Primary accent | `#9c7f43` | `text-[#9c7f43]`, `bg-[#9c7f43]` |
| Primary accent hover | `#856b35` | `hover:bg-[#856b35]` |
| Primary accent muted bg | `#9c7f43` 15% | `bg-[#9c7f43]/15` |
| Primary accent muted border | `#9c7f43` 30% | `border-[#9c7f43]/30` |
| Brand dark | `#252220` | `text-[#252220]`, `bg-[#252220]` |
| Warm card border | `#e5e0d8` | `border-[#e5e0d8]` |
| Warm inner divider | `#f0ede8` | `border-[#f0ede8]` |
| Warm white bg | `#FAF8F5` | `bg-[#FAF8F5]` |
| Warm white border | `#EFEAE2` | `border-[#EFEAE2]` |
| All cards | white | `bg-white` |
| Card radius | 12px | `rounded-xl` |
| Card shadow | xs | `shadow-xs` |
| Focus ring | gold | `focus:ring-[#9c7f43]` |
| New customer badge bg | blue-50 | `bg-blue-50` |
| Existing customer badge bg | gold 15% | `bg-[#9c7f43]/15` |
| Advance paid amount | emerald-700 | `text-emerald-700` |
| Error banner bg | red-50 | `bg-red-50` |
| Error banner border | red-200 | `border-red-200` |

---

## 17. Typography Reference

| Element | Font | Size | Weight | Class |
|---|---|---|---|---|
| Page H1 | Source Serif 4 | `text-2xl` → `text-4xl` | 400 | `font-serif` |
| "Atelier Commission" badge | Aboreto | `text-xs` | 600 | `font-accent text-xs font-semibold` |
| Step titles | sans | `text-sm` | 600 | `text-sm font-semibold uppercase tracking-wider` |
| Step number circles | sans | `text-xs` | 700 | `text-xs font-bold` |
| Input labels | sans | `text-xs` | 500 | `text-xs font-medium` |
| Input values | sans | `text-sm` | 400–600 | `text-sm font-semibold` (prices) |
| Sidebar title | Source Serif 4 | `text-base` | 700 | `font-serif font-bold` |
| Sidebar garment name | Source Serif 4 | `text-sm` | 700 | `font-serif font-bold` |
| Balance due value | Source Serif 4 | `text-lg` | 700 | `font-serif font-bold text-lg` |
| Sidebar section labels | sans | `text-xs` | 500 | `uppercase tracking-wider font-medium` |
| Submit button text | sans | `text-xs` | 600 | `text-xs font-semibold uppercase tracking-wider` |
| Breadcrumb | sans | `text-sm` | 400 | `text-sm text-gray-500` |
| Helper text | sans | `text-xs` | 400 | `text-xs text-gray-500` |
| Error text | sans | `text-xs` | 400 | `text-xs text-red-600` |
| Password input | monospace | `text-xs` | 400 | `font-mono text-xs` |

---

## 18. Complete Code Reference

**Files involved:**

| File | Role |
|---|---|
| `src/app/admin/bespoke/create/page.tsx` | Server gate: auth check, renders form |
| `src/components/admin/bespoke/CreateBespokeOrderForm.tsx` | The entire form UI and logic |
| `src/app/api/admin/bespoke-orders/route.ts` | `POST` handler: creates the order |
| `src/app/api/admin/customers/route.ts` | `GET ?email=` handler: customer lookup |
| `src/types/admin.ts` | `AdminBespokeOrder`, `BespokeOrderStatus` types |

**Icons used (lucide-react):**

| Icon | Where |
|---|---|
| `ArrowLeft` | Breadcrumb back link |
| `Scissors` | H1 badge, submit button |
| `AlertCircle` | Error banner |
| `Search` | "Check Client" button |
| `Loader2` | All loading spinners |
| `UserCheck` | Existing customer avatar |
| `UserPlus` | New customer avatar |
| `Pencil` | Email edit trigger |
| `RotateCcw` | "Change Client" button |
| `Check` | Save edited email |
| `X` | Cancel email editing |
| `Calendar` | Date field helper text, sidebar date |
| `Store` | Atelier notice in sidebar |

**Complete state flow diagram:**

```
Admin arrives at /admin/bespoke/create
         │
         ▼
[lookupEmail input] → [Check Client]
         │
    API: GET /api/admin/customers?email=...
         │
    ┌────┴────────────┐
    │ exists?         │ not found?
    ▼                 ▼
customer.isNew=false  customer.isNew=true
show profile card     show new card + auto-password
         │                    │
         └──────────┬──────────┘
                    │
         Fill bespokeName, details, timeFrame
         Fill totalPrice, advancePaid
         (sidebar updates live)
                    │
         [Create Bespoke Order] ← validation runs
                    │
         POST /api/admin/bespoke-orders
                    │
         success → router.push(/admin/bespoke/[id])
         error   → formError banner shown
```
