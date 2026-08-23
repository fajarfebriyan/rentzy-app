# Claude Design Prompt — Rentzy UI/UX

> Paste this into Claude Design to generate the app's screens and design system.
> Companion document: `2026-08-21-rentzy-design.md` (full PRD).

---

## Brief

Design the mobile UI/UX for **Rentzy**, an **offline-first rental-management app for property owners (landlords)**. It runs on **Android and iOS** (built with Compose Multiplatform), works entirely offline with local data, needs **no login**, and supports **English and Indonesian** plus **multiple currencies**. The audience is **global, small-to-medium independent landlords** who are not tech-savvy — so the design must be **simple, friendly, fast, and confidence-inspiring**.

The app manages three balanced pillars: **occupancy** (units & tenants), **billing & arrears** (bills, payments, reminders), and **finance** (income, expenses, net profit, reports).

## Brand & Tone

- **Name:** Rentzy — playful, modern, approachable, trustworthy.
- **Personality:** friendly and light, but organized and reliable (it handles people's money).
- **Voice:** plain, encouraging, jargon-free.
- **Logo direction (suggest, don't require):** a simple, roundy wordmark on the pink gradient; optional soft rounded motif (petal/pin/"z"). *(Color inspiration only — do not copy any existing brand's mark.)*
- **Design system:** clean, spacious, mobile-first. Rounded cards, generous whitespace, clear typographic hierarchy, large tap targets. Support **light and dark themes**. Keep it accessible (WCAG AA contrast). Use the **Rentzy color palette** below.

## Color palette (Rentzy brand)

The brand is a **vibrant pink→coral gradient** (inspired by a warm, energetic pink logo). Use the gradient for hero/brand moments (splash, header, primary CTAs, active states); use the flat primary pink for buttons, links, selection, and the active nav item.

**Brand**
| Token | Hex | Use |
|---|---|---|
| `brand/primary` | `#FF3D6A` | Primary buttons, links, active nav, selection |
| `brand/primary-pressed` | `#E62E58` | Pressed/hover state |
| `brand/gradient-start` | `#FF2E6E` | Gradient top (magenta-pink) |
| `brand/gradient-end` | `#FF5A5C` | Gradient bottom (coral-red) |
| `brand/tint` | `#FFE4EC` | Light pink surfaces/badges (light theme) |
| `on-brand` | `#FFFFFF` | Text/icons on pink |

**Semantic — money states (kept distinct from the pink brand)**
> ⚠️ Never use the brand pink to signal a money state; overdue/expense red must read clearly different from the brand pink. Reserve pink for brand/actions only.

| Meaning | Light | Dark |
|---|---|---|
| Paid / Income (positive) | `#16A34A` | `#34D399` |
| Due soon / Partial (caution) | `#F59E0B` | `#FBBF24` |
| Overdue / Expense (negative) | `#DC2626` | `#F87171` |

**Neutrals**
| Token | Light | Dark |
|---|---|---|
| `background` | `#FFFFFF` | `#121216` |
| `surface` (cards) | `#FFFFFF` | `#1C1C22` |
| `surface-muted` | `#F7F7F9` | `#24242B` |
| `border` | `#ECECEF` | `#2E2E36` |
| `text-primary` | `#1A1A1F` | `#F5F5F7` |
| `text-secondary` | `#6B6B72` | `#A1A1AA` |

Charts and status chips draw from the semantic set; the brand pink is an accent, not a data color. Ensure all text/background pairings meet WCAG AA.

## Design constraints

- **Bilingual-ready:** all labels are placeholders for localized strings; design must tolerate longer Indonesian text without breaking layouts. Show at least one screen in both EN and ID if helpful.
- **Currency-aware:** amounts shown with a currency symbol/code; don't hardcode "$" or "Rp" in the design rationale — treat currency as configurable.
- **No login/onboarding-to-account:** first run goes straight to a lightweight local setup (add a property, define rental types), not a sign-up.
- **Offline:** no network/loading/sync states needed; no "connect account" flows.

## Information architecture (bottom navigation, ~4–5 tabs)

1. **Home / Dashboard**
2. **Properties** (→ Units → Unit detail)
3. **Bills** (billing & payments)
4. **Finance** (expenses + reports)
5. **More / Settings** (language, currency, rental types, reminders)
   *(Tenants are reachable from Properties/Units and from a Bill; a dedicated Tenants list can live under More or Properties.)*

## Screens to design

Design these screens with realistic sample content, empty states, and key interaction states.

### 1. First-run setup (lightweight, offline)
- Welcome → pick **language** and **currency** → **add first property** → **add units** (with rental type, rent, billing period). No account creation. Friendly, 3–4 short steps, skippable where sensible.

### 2. Dashboard / Home
Current-month snapshot as scannable cards/tiles:
- **Income this month**, **Outstanding/arrears**, **Occupancy** (occupied / total, e.g., a ring or bar).
- **Upcoming due bills** (list, with tenant, unit, amount, due date; color-coded).
- **Contracts expiring soon**.
- **Quick actions:** Record payment, Add expense, New bill.
- Design the **empty state** (no properties yet → prompt to set up).

### 3. Properties list & Property detail
- Properties as cards (name, address, units count, occupancy).
- Property detail → **units grid/list** with clear **Vacant vs Occupied** status chips and current tenant.
- Add/edit property and unit forms.

### 4. Unit detail
- Unit info, current lease/tenant, rent & billing period, bill history for this unit, status.
- Actions: create lease (if vacant), end lease (if occupied), add bill.

### 5. Tenants list & Tenant detail
- Searchable list.
- Detail: contact info, current & past leases, notes, and a prominent **WhatsApp** action button.

### 6. Lease / Contract form
- Assign tenant to a vacant unit; fields: tenant, rent amount, billing period, **due day**, deposit, start/end dates. Clear, guided form.

### 7. Bills list
- Filter chips: **Unpaid / Partial / Paid / Late**, plus property/date filters.
- Each bill row: tenant, unit, period, amount, due date, **status color chip**.
- Row actions: **Record payment**, **Send reminder via WhatsApp**.
- Design **Late** rows prominently. Include a **partial payment** example.

### 8. Record payment (sheet/dialog)
- Amount (default = remaining balance), date, method, note. Show remaining balance updating. Support **partial** payments.

### 9. Add / New bill (manual)
- For one-off charges alongside auto-generated ones. Select lease/unit, period, amount, due date.

### 10. Expenses
- Expense list and add-expense form: **category** (Electricity, Maintenance, Staff Salary, Tax, Other), amount, date, optional property, note.

### 11. Reports
- Date-range + optional property filter.
- **Summary:** total income, total expense, **net** (with clear positive/negative styling).
- Breakdown by category / property (simple chart + list).
- **Export actions:** export **.xlsx** and **PDF**; then **share** (native share sheet incl. WhatsApp) or **save to device**. Show what the exported report looks like conceptually.

### 12. Settings / More
- **Language** switch (EN / ID) with instant preview.
- **Currency** selection.
- **Reminder offsets** (e.g., bills D-3 & on due date; contracts D-30).
- **Manage rental types**.

### 13. Local notification examples
- Show notification designs for **bill due** and **contract expiring**.

## States & details to include

- **Empty states** for every list (no properties, no tenants, no bills, no expenses) — friendly and action-oriented.
- **Money color semantics** used consistently (paid/income green, due-soon/partial amber, overdue/expense red).
- **Long-text tolerance** for Indonesian labels.
- **Light and dark** variants of the core screens (at minimum Dashboard and Bills).

## Deliverables

- A cohesive **design system** (colors incl. semantic money colors, typography, spacing, components: cards, status chips, list rows, forms, bottom sheets, bottom nav, buttons, charts).
- High-fidelity mockups for the screens above.
- Show at least the Dashboard and Bills screens in **both light/dark** and, if useful, **EN/ID**.
