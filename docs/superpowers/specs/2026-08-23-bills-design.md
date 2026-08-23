# Tagihan (Bills) Feature — Design Spec

**Date:** 2026-08-23
**Status:** Approved for planning
**Feature:** `features/bills` (new: `bills-api` + `bills-impl`)
**Design source:** Claude Design project `f72a1b61-f46c-40b7-9e27-9fb83078ee15` — `Rentzy.dc.html`
screens **11 / 12 / 13** (TAGIHAN section) + `Rentzy Prototype.dc.html` flow, `support.js`.
**PRD:** `docs/superpowers/prd/2026-08-21-rentzy-design.md` §6.5.

---

## 1. Goal

Build the **Tagihan (Bills & payments)** feature on the pink/coral design system: list bills, record
full/partial payments, create manual one-off bills, and **auto-generate recurring rent bills** from
active leases. Replaces the current `TAGIHAN` tab placeholder (`RentzyEmptyState`).

Follows the established feature template — `-api` (read-models) + `-impl` (data → domain → presentation),
Koin DI, in-code `BillsStrings` i18n (EN/ID), both targets compiling — mirroring the Property feature.

---

## 2. Scope

### In scope — three screens

| # | Screen | Content | Data |
|---|--------|---------|------|
| 11 | **Daftar tagihan** | header + "＋", filter chips (Semua / Belum bayar / Sebagian / Telat), bill cards (tenant, unit, amount, status chip, due/paid sub-line), inline actions **Catat bayar** + WhatsApp on actionable bills, bottom tab bar | real bills joined to tenant/unit via shared DAOs |
| 12 | **Catat pembayaran** | `ModalBottomSheet` over the list: amount-paid input, "sisa dari <total>", date + method, live "sisa setelah bayar", **Simpan pembayaran** | write (payment) + status recompute |
| 13 | **Buat tagihan manual** | full-screen form: unit/lease dropdown, deskripsi, nominal, jatuh tempo, periode, "sekali (manual)" toggle, **Simpan tagihan** | write (manual bill) |

### In scope — auto engine

Full auto-generation of recurring rent bills from **active leases** (chosen over manual-only), plus
overdue (`LATE`) recomputation. See §6.

### Deferred / out of scope

- Tenants / Leases / Finance / Reports / Settings features themselves. Bills reads lease/tenant/unit
  **entities** read-only through shared `libraries/database` DAOs (allowed — not a feature-`-impl`
  dependency).
- **CUSTOM** billing-period leases are **not** auto-generated (no derivable interval) — manual bills only.
  Documented limitation.
- Deleting/editing existing bills, late-fee automation, deposit handling, notifications.
- Any networking / auth / cloud sync (repo guardrail).

---

## 3. Navigation

`TAGIHAN` stays a top-level tab; its placeholder is replaced by `BillsListScreen`.

| Route | Args | Screen | Bottom bar |
|-------|------|--------|-----------|
| `TAGIHAN` (top-level) | — | 11 Daftar tagihan | shown |
| `billForm?leaseId={leaseId}` (pushed) | optional `leaseId: Long` (preselect lease) | 13 Buat tagihan manual | hidden |

- **Record payment (12)** is a `ModalBottomSheet` inside `BillsListScreen` driven by sheet state (a
  selected `billId`) — matches the design's sheet-over-list. No route.
- **Wiring:** Home `onNewBill` → `billForm`; Home `onRecordPayment` / `onOpenBills` → `TAGIHAN` tab
  (now the real list). Property **screen 07 "+ Tagihan"** (currently disabled) is enabled →
  `billForm?leaseId=<active lease>`; requires exposing the unit's active `leaseId` on the unit-detail
  state (small `property-impl` extension).
- Bottom bar hides on `billForm` via the existing top-level-route check in `RentzyApp`.

---

## 4. Architecture & modules

New feature split mirroring Property, registered in `settings.gradle.kts` + the app's Koin setup:

```
features/bills/bills-api        com.rentzy.bills_api
  model/   BillListItem, PaymentTarget, LeaseOption, BillFilter, PaymentMethod   (§7)
features/bills/bills-impl       com.rentzy.bills_impl
  data/        BillRepository, BillMapper
  domain/      ObserveBillsUseCase, RecordPaymentUseCase, CreateManualBillUseCase,
               GetPaymentTargetUseCase, ObserveLeaseOptionsUseCase, RefreshBillsUseCase,
               BillScheduleGenerator (pure)
  presentation/ BillsListScreen/State/ViewModel        (11)
               RecordPaymentSheet/State/ViewModel       (12)
               NewBillScreen/State/ViewModel            (13)
               BillsStrings                             (EN/ID)
  di/          billsModule
```

Each screen: `BaseViewModel<State>` + `Resource<T>` for async lists (mirrors Home/Property). One clear
responsibility per ViewModel; no ViewModel reaches into another feature's `-impl`.

---

## 5. Data layer

### DAOs (shared `libraries/database`)

`BillRepository` injects `BillDao`, `PaymentDao`, and read-only `LeaseDao`, `TenantDao`, `UnitDao`.
Add missing query methods:

- `BillDao`: a bill-list-with-tenant-unit query (join, filterable by status — generalize the existing
  `upcomingWithTenantUnit`); `suspend fun existsForLeasePeriod(leaseId, periodStart): Boolean` (or fetch
  bills-for-lease) for idempotent generation; `suspend fun forStatuses(...)` as needed.
- `LeaseDao`: `suspend fun activeLeases(): List<LeaseEntity>` for generation + the manual-bill dropdown.
- `PaymentDao`: `totalPaidForBill` already exists (used by status recompute).

### Schema change

Add nullable `description: String?` to `BillEntity`. Bump `RentzyDatabase` to **`version = 2`** and add
`.fallbackToDestructiveMigration(dropAllTables = true)` in `buildRentzyDatabase` (safe: pre-release, no
real user data, seeder wipes+reseeds). Manual bills persist their label; auto rent bills leave it null.
Update `exportSchema` output.

### Mapper

`BillMapper` (pure, unit-testable) builds `BillListItem` from `BillEntity` + joined tenant/unit +
`totalPaidForBill`: status chip colors, `periodLabel` (locale month/year), `remaining`, `actionable`
(status ≠ `PAID`), tenant phone for WhatsApp.

---

## 6. Auto engine

`BillScheduleGenerator` (pure) + `RefreshBillsUseCase` (idempotent):

- **Generate:** for each **ACTIVE** lease, walk billing periods from `startDate` forward
  (`MONTHLY` = +1 month, `YEARLY` = +1 year) up to and including the current period. For each period with
  **no existing bill** for `(leaseId, periodStart)`, insert an `UNPAID` / `AUTO` bill: `amount =
  lease.rentAmount`, `periodStart`/`periodEnd` = the period bounds, `dueDate` = `dueDayOfPeriod` clamped
  into the period. **CUSTOM** leases are skipped.
- **Recompute LATE:** `UNPAID` / `PARTIAL` bills with `dueDate < today` → `LATE`.
- **Idempotency:** existence check per `(leaseId, periodStart)` guarantees safe repeat runs.
- **Trigger:** run once at app root (`LaunchedEffect` in `RentzyRoot`, off the main dispatcher, injected
  via Koin — mirrors how `SampleDataSeeder` is injected) **and** on Bills/Home screen load. Note: the
  seeder is invoked manually from *More*, not at startup, so with no seeded data the engine is a safe
  no-op.

`RecordPaymentUseCase(billId, amount, date, method, note?)`: inserts a `PaymentEntity`, then recomputes
the bill status from **total paid vs. `amount`** — `paid == 0` → `UNPAID` (or `LATE` if past due),
`0 < paid < amount` → `PARTIAL`, `paid ≥ amount` → `PAID`. Each payment is an income record consumed by
Finance later.

`CreateManualBillUseCase(leaseId, description, amount, dueDate, period)`: inserts an `UNPAID` / `MANUAL`
bill with the chosen period bounds and description.

---

## 7. bills-api read-models

```kotlin
enum class BillFilter { ALL, UNPAID, PARTIAL, LATE }       // chip row (Semua / Belum bayar / Sebagian / Telat)
enum class PaymentMethod { CASH, TRANSFER, OTHER }         // stable keys; localized label via BillsStrings

data class BillListItem(
    val id: Long, val tenant: String, val unit: String,
    val amount: Double, val status: BillStatus, val dueDate: LocalDate,
    val periodLabel: String, val description: String?,
    val remaining: Double, val actionable: Boolean, val phone: String,
)
data class PaymentTarget(                                   // drives screen 12
    val billId: Long, val tenant: String, val unit: String, val periodLabel: String,
    val amount: Double, val alreadyPaid: Double,           // remaining = amount - alreadyPaid
)
data class LeaseOption(val leaseId: Long, val label: String)  // "tenant · unit" for screen 13 dropdown
```

---

## 8. Design-system reuse

Reuse existing components — no material-icons: `RentzyBillRow` (list rows), `RentzyFilterChips`
(status chips), `RentzyStatusChip` (bill status pills), `RentzyFormScaffold` + `RentzyFieldLabel`
(screen 13), `formatCurrency` (`ktutil`), `LocalUriHandler` for WhatsApp. Add small local primitives
only if not reusable.

**Shared refactor:** move `WhatsAppLink` from `property-impl/util` → `libraries/ktutil` (pure string
util) so Bills and Property share one copy; update Property's import + its test's package.

---

## 9. Cross-cutting requirements

- **i18n:** `BillsStrings(language)` `when(AppLanguage)` EN/ID, read via `SettingsStore.language`
  (`koinInject` + `collectAsState`). No composeResources for strings (packaging limitation). Zero
  hardcoded user-facing strings, including status labels, filter labels, and payment-method labels.
- **Currency:** amounts via `formatCurrency(amount, currencyCode)`; currency code from settings.
- **Both targets compile:** every change works on `androidMain` + `iosMain`; platform code via
  `expect`/`actual` (none new expected). Verify with `:app:androidApp:assembleDebug` and
  `:app:shared:compileKotlinIosSimulatorArm64`.
- **Tests** (`:module:testAndroidHostTest`, JVM host, fake DAOs — mirrors Home/Property):
  - `BillScheduleGenerator`: period walk (monthly/yearly), CUSTOM skip, idempotency (no duplicates),
    due-day clamping.
  - `RefreshBillsUseCase`: LATE recompute; no-op with no active leases.
  - `RecordPaymentUseCase`: partial → `PARTIAL`, cumulative full → `PAID`, past-due empty → `LATE`.
  - `BillMapper`: entity → `BillListItem` (status, remaining, actionable, period label).
  - ViewModels: list (loading → success/empty/error; filter switching), record-payment (remaining math,
    save), new-bill (validation, save).

---

## 10. Definition of done

- Screens 11, 12, 13 implemented on the design system and navigable per §3.
- 11 shows real bills (tenant/unit/amount/status) with working status filters; actionable bills expose
  **Catat bayar** + WhatsApp (wired, opens `wa.me`).
- Recording a full/partial payment updates the bill status correctly and the list reflects it.
- Manual bills persist (with description) and appear in the list.
- Auto engine generates missing recurring bills from active leases on startup + screen load, idempotently,
  and marks overdue bills `LATE`; CUSTOM leases skipped.
- Home quick actions and property screen 07 "+ Tagihan" navigate into the feature.
- Fully EN/ID, no hardcoded strings; currency locale-aware.
- Both targets compile; the §9 tests pass.

---

## 11. Known follow-ups (not this feature)

- Migrate lease/tenant reads to `lease-api` / `tenant-api` when those features exist.
- Migrate Property's `BillHistoryItem` reads to `bills-api` once stable.
- Editing/deleting bills; late-fee automation; deposit refund flow.
- Local notifications for due bills (PRD §6.8).
- CUSTOM-period auto-scheduling once a period length is modeled on the lease.
