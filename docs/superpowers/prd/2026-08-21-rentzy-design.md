# Rentzy — Product Requirements Document (PRD)

**Version:** 0.1 (MVP)
**Date:** 2026-08-21
**Status:** Draft — approved for planning
**Platform:** Kotlin Multiplatform (Android + iOS), Compose Multiplatform shared UI
**Author:** Product brainstorming session

---

## 1. Overview

**Rentzy** is an **offline-first, cross-platform mobile app** that helps **rental property owners (landlords)** manage their rentals in one place: who occupies which unit, who has paid or is overdue, and how much money comes in and goes out.

The app requires **no login and no server**. All data lives locally on the device. It supports **multiple languages (English + Indonesian)** and **multiple currencies**, targeting a global audience of small-to-medium independent landlords.

### Problem

Independent landlords who rent out rooms, houses, or commercial spaces typically track everything in notebooks, spreadsheets, or memory. This leads to missed rent collection, forgotten contract renewals, and no clear picture of monthly income. Existing apps are often online-only, subscription-locked, or too complex.

### Solution

A simple, fast, offline tool built around three balanced pillars:

1. **Occupancy control** — which units are occupied/vacant, who the tenants are, when contracts expire.
2. **Billing & arrears** — who has paid, who is overdue, when payments are due, and one-tap reminders.
3. **Finance** — record income and expenses, see net profit, and export clean reports.

---

## 2. Goals & Non-Goals

### Goals (MVP)

- Let an owner set up their properties, units, and rental types offline in minutes.
- Track occupancy status and tenant/contract details.
- Generate rent bills on a **hybrid** basis (auto-recurring schedules + manual one-off entries), and record full/partial payments.
- Record expenses so the owner sees **net profit**, not just gross income.
- Send bills/reminders to tenants and share reports via the device's **native share sheet** (WhatsApp, files, etc.).
- Export reports as **.xlsx and PDF**.
- Send **local notifications** for upcoming due dates and expiring contracts.
- Fully bilingual (EN/ID) and multi-currency from day one.

### Non-Goals (Out of scope for MVP)

- User accounts, authentication, or cloud sync.
- Online rent payment / payment gateway integration.
- Tenant-facing app or tenant self-service.
- Automated background messaging (bills are shared via manual share sheet only).
- Receipt/proof photo attachments — **backlog**.
- Backup & restore to file — **backlog** (important, but not MVP).
- Additional languages beyond EN/ID — **backlog**.

---

## 3. Target Users

**Primary persona — "The Independent Landlord"**
Owns anywhere from a few to a few dozen rental units. Mixed property types (boarding rooms/*kos*, rented houses/*kontrakan*, shops/*ruko*). Not tech-savvy; wants speed and clarity over features. Often shares reports or bills over WhatsApp. Values that data stays private on their own phone.

---

## 4. Scope of Rental Types

The app is **rental-type agnostic**. The owner defines rental types during setup (e.g., Boarding Room, House, Shop, or custom). Each unit references a rental type and carries its own rent amount and billing period, so monthly *kos* and yearly *kontrakan* coexist naturally.

---

## 5. Data Model

```
Property (a building / location)
  ├─ id, name, address, notes
  └─ Unit (a rentable space: room / house / shop)
        ├─ id, propertyId, label, rentalTypeId
        ├─ baseRentAmount, billingPeriod (MONTHLY | YEARLY | CUSTOM)
        ├─ status (VACANT | OCCUPIED), notes
        └─ Lease (a contract binding a Tenant to a Unit)
              ├─ id, unitId, tenantId
              ├─ startDate, endDate, rentAmount
              ├─ billingPeriod, dueDayOfPeriod, depositAmount
              ├─ status (ACTIVE | ENDED)
              └─ Bill (an invoice for one billing period)
                    ├─ id, leaseId, periodStart, periodEnd, dueDate
                    ├─ amount, status (UNPAID | PARTIAL | PAID | LATE)
                    ├─ source (AUTO | MANUAL)
                    └─ Payment (settles a bill, full or partial)
                          └─ id, billId, leaseId, date, amount, method, note

Tenant
  └─ id, name, phone, emergencyContact?, idNumber?, notes

Expense (standalone financial outflow)
  └─ id, propertyId?, category, amount, date, note

RentalType
  └─ id, name (localizable label), defaultBillingPeriod

Settings
  └─ language (EN | ID), currencyCode, reminderOffsets, ...
```

**Finance definition:** `Net = Σ Payments (income) − Σ Expenses`, filterable by date range and property.

**Data integrity notes:**
- Ending a lease sets its unit back to `VACANT` and marks the lease `ENDED`.
- A payment always references a lease; it optionally settles a specific bill. Partial payments move a bill to `PARTIAL`; cumulative payments equal to the bill amount move it to `PAID`.
- A bill past `dueDate` with a remaining balance is surfaced as `LATE`.

---

## 6. Features & Requirements (MVP)

### 6.1 Dashboard (Home)
The landing screen. Shows current-month snapshot:
- Total income (this month)
- Total outstanding / arrears
- Occupancy ratio (occupied / total units)
- Upcoming due bills (next N days)
- Contracts expiring soon (next N days)
- Quick actions: record payment, add expense, add bill.

### 6.2 Properties & Units
- List properties; drill into a property to see its units.
- Add/edit property (name, address).
- Add/edit unit (label, rental type, base rent, billing period).
- Unit shows occupancy status and current tenant (if any).

### 6.3 Tenants
- List and search tenants.
- Tenant detail: contact info, current & past leases.
- **WhatsApp button** — opens WA to the tenant's number with a prefilled message (via share intent / `wa.me`).

### 6.4 Leases / Contracts
- Create a lease: assign a tenant to a vacant unit; set rent amount, billing period, due day, deposit, start/end dates.
- End a lease (frees the unit).
- Auto-recurring schedule is derived from the lease (period + due day) for bill generation.

### 6.5 Bills
- List bills filtered by status (Unpaid / Partial / Paid / Late) and by property/date.
- **Hybrid generation:** app auto-creates bills per the lease schedule; owner can also add manual/one-off bills.
- Record a payment (full or partial) against a bill; each payment becomes an income entry.
- **Send reminder via WhatsApp** — prefilled bill/reminder text to the tenant.

### 6.6 Expenses
- Record an expense with category (e.g., Electricity, Maintenance, Staff Salary, Tax, Other), amount, date, optional property, note.

### 6.7 Reports
- Choose a date range and optional property filter.
- Summary: total income, total expense, net.
- Breakdown by category / by property.
- **Export as .xlsx** (editable, neat table) and **PDF** (fixed-layout, clean for viewing/WhatsApp).
- Share exported file via native share sheet; save to device folder.

### 6.8 Reminders (Local Notifications)
- Offline local notifications for: bills approaching/at due date, and contracts approaching expiry (configurable offset, e.g., D-3 / D-30).
- Android: `WorkManager` + `NotificationManager`. iOS: `UNUserNotificationCenter`.

### 6.9 Settings
- Language switch (EN / ID) with immediate UI update.
- Currency selection (currency code + locale-aware number formatting).
- Reminder offset configuration.
- Manage rental types.

---

## 7. Non-Functional Requirements

- **Offline-first:** no network dependency; all features work without connectivity.
- **Privacy:** all data stored locally; nothing leaves the device except via explicit user-initiated share.
- **Internationalization:** **zero hardcoded UI strings** — everything through string resources (EN + ID provided). Number, currency, and date formatting are locale-aware.
- **Performance:** instant startup and navigation; smooth with dozens of units and hundreds of bills.
- **Consistency:** shared UI and behavior across Android and iOS.

---

## 8. Technical Architecture

- **UI:** Compose Multiplatform, shared in `commonMain`.
- **Data:** Room KMP (local SQLite), Repository pattern, Use-Case (domain) layer, MVVM/MVI.
- **DI:** Koin. **Concurrency:** kotlinx-coroutines + Flow. **Dates:** kotlinx-datetime.
- **Platform bridges (`expect`/`actual`):**
  - **Export:** .xlsx (OOXML = zip of XML; zip step per platform) and PDF (Android `PdfDocument` / iOS `PDFKit`), behind a common `ReportExporter` interface.
  - **Share:** native share sheet (Android `Intent.ACTION_SEND` / iOS `UIActivityViewController`) — used for WhatsApp bills and file sharing.
  - **Notifications:** local notification scheduling per platform.
- **i18n:** Compose Multiplatform resources with EN/ID string tables.
- **No auth, no networking layer.**

---

## 9. Success Criteria (MVP)

- An owner can set up a property with units, add a tenant, create a lease, and see the unit become occupied — in one sitting, offline.
- Bills auto-appear on schedule; a partial payment correctly shows the bill as `PARTIAL` and the remainder as outstanding.
- The dashboard's income, arrears, and occupancy numbers reconcile with the underlying records.
- A monthly report exports to both .xlsx and PDF and shares to WhatsApp.
- A due-date reminder fires locally with the app closed and offline.
- Switching language to Indonesian re-labels the entire UI with no leftover English.

---

## 10. Backlog (Post-MVP)

- Receipt / proof-of-payment photo attachments.
- Backup & restore to a portable file (high priority post-MVP — data safety without login).
- Additional languages.
- Optional cloud sync / multi-device (far future; would break the no-server principle, so deferred).
- Deposit tracking & refund flow, late fees, tenant documents.

---

## 11. Open Questions

- Final trademark / app-store availability check for the name **"Rentzy"**.
- Exact default reminder offsets (proposed: bills D-3 and on due date; contracts D-30).
- Whether the .xlsx export needs multiple sheets (e.g., summary + line items) or a single sheet for MVP.
