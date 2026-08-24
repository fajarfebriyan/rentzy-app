# Penyewa & Kontrak (Tenants & Leases) — Design Spec

**Date:** 2026-08-24
**Status:** Approved for planning
**Feature area:** Penyewa & kontrak (design screens 08–10)
**Design source:** `Rentzy.dc.html` / `Rentzy Prototype.dc.html` (claude.ai/design project `f72a1b61…`)
**PRD:** `docs/superpowers/prd/2026-08-21-rentzy-design.md` §6.3 Tenants, §6.4 Leases

---

## 1. Overview

Add the **Penyewa (Tenants)** and **Kontrak (Leases)** experience: browse/search tenants, view a
tenant's contact + active lease, create a lease that binds a tenant to a vacant unit (which makes the
unit occupied and triggers automatic bill generation), and end a lease (which frees the unit).

The persistence layer already exists (`TenantEntity`, `LeaseEntity`, `TenantDao`, `LeaseDao`) and other
features already read tenants/leases. What's missing is the **feature module, UI, lease create/end
flows, and navigation wiring**. Two screens in the app are currently stubbed and get completed here:
Settings → "Semua penyewa" (`DisabledRow(comingSoon)`) and Unit Detail → "Akhiri sewa" (`enabled = false`).

### Goals
- Tenants list (search) + tenant detail matching design screens 08–09.
- Lease form ("Sewa baru", screen 10): assign a tenant to a vacant unit; on save the unit becomes
  `OCCUPIED` and bills auto-generate.
- End lease from Unit Detail: lease → `ENDED`, unit → `VACANT`.
- Tenant add/edit via bottom sheet (no dedicated screen exists in the design).
- Wire Settings → Tenants and Unit Detail → lease/tenant.
- Fully bilingual (EN/ID), zero hardcoded UI strings.

### Non-goals (out of scope)
- "Kelola tipe sewa" (manage rental types) management screen — stays stubbed.
- A standalone lease-detail screen — the design has none.
- Reminders/notifications for expiring leases.
- Editing an existing lease's terms (only create + end for this iteration).

---

## 2. Module structure

- **New `:features:tenants:tenants-impl`** — impl-only module (mirrors `bills-impl`/`finance-impl`).
  Holds tenants list/detail, tenant add/edit sheet, and a `lease/` subpackage for the lease form and
  end-lease. Package root `com.rentzy.tenants_impl`.
- **New `:features:bills:bills-api`** — holds the `BillRefresher` interface (and is the home for any
  future shared bill contracts). `bills-impl` implements it; `tenants-impl` depends on `bills-api`
  only. This keeps lease creation able to trigger bill generation **without an `-impl → -impl`
  dependency** (repo guardrail).
- Register `:features:tenants:tenants-impl`, `:features:bills:bills-api` in `settings.gradle.kts`.
- `tenants-impl` dependencies: `libraries/database` (shared DAOs), `libraries/design`,
  `libraries/baseclass`, `libraries/ktutil` (WhatsApp link), `libraries/localstorage` (currency/lang),
  `bills-api`, and `property-api` only if a domain model is reused. The app shell (`app/shared`) adds a
  dependency on `tenants-impl`.

### Cross-feature boundaries
- `tenants-impl` reads/writes `TenantDao`, `LeaseDao`, `UnitDao`, `BillDao` **directly** — same pattern
  as `bills-impl` (which already uses `LeaseDao`). It never depends on `property-impl`.
- Bill generation is invoked through `BillRefresher` (bills-api).

---

## 3. Data layer (in `tenants-impl`)

### Shared DAO additions (`libraries/database`)
- `UnitDao.observeVacant()` — units with `status = 'VACANT'`, and a joined `UnitOptionRow`
  (`unitId`, `label`, `propertyName`) for the lease-form picker. (A JOIN query to `properties`.)
- `TenantDao` tenant-list read: a new `TenantListRow` query joining tenant → active lease → unit →
  latest bill for that lease, producing: `tenantId`, `name`, `unitLabel` (nullable), `propertyName`
  (nullable), and the latest bill `status` (nullable). Payment status label/color is derived in the
  mapper (not stored).
- Confirm/keep existing `LeaseDao.getById`, `observeByTenant`, `activeLeases`. No unit-status setter
  exists; flipping status is done load-copy-`upsert` on `UnitEntity` (it has a `status` field).

### `TenantRepository`
- `observeTenantList(query: String): Flow<List<TenantListItem>>` — search + status-derived rows.
- `getTenant(id): Tenant?`, `saveTenant(Tenant): Long`, `deleteTenant(Tenant)`.
- `observeLeasesForTenant(id)` → active lease card on the detail screen.

### `LeaseRepository`
- `observeVacantUnits(): Flow<List<UnitOption>>` — for the form's unit picker.
- `createLease(input): Long` — insert `LeaseEntity(status = ACTIVE)`, flip its unit to `OCCUPIED`
  (load `UnitEntity`, copy status, upsert), then `billRefresher.refresh()`. All in one repository call.
- `endLease(leaseId)` — set lease `status = ENDED`, flip its unit to `VACANT`.
- (Read of active lease for a tenant/unit reuses `LeaseDao`.)

### Domain models (feature-local, in `tenants_impl.domain` or a small `model` package)
- `TenantListItem(tenantId, name, initials, avatarColorKey, unitLabel?, paymentStatus?)`
- `PaymentStatus` derivation → maps latest-bill `BillStatus` to the design's four labels
  (`Lunas`/`Telat`/`Belum bayar`/`Sebagian`) + dot color token.
- `Tenant(id, name, phone, emergencyContact?, idNumber?, notes?)` domain form model.
- `UnitOption(unitId, label, propertyName)`.
- `NewLeaseInput(unitId, tenantId, rentAmount, billingPeriod, dueDayOfPeriod, depositAmount, startDate, endDate?)`.
- Mappers entity↔domain follow the `DataMapper` convention (see `ai/code-patterns.md`).

### Avatar color
- Deterministic from the tenant name/id (stable palette of the design's avatar bg/fg pairs), so a
  tenant keeps the same color across list and detail. Pure function in the mapper/util.

---

## 4. Screens & flows

All screens use `koinViewModel()` + `collectAsStateWithLifecycle`, the `Resource<T>` state pattern,
and design-system components (`ai/compose-conventions.md`). Currency via existing formatter, dates via
existing short-date helper.

### 4.1 TenantsListScreen (design 08)
- Top: title "Penyewa" + pink `+` button → `leaseForm` (new lease). Search field ("Cari nama atau nomor…").
- List of tenant cards: colored-initials avatar, name, current unit (`"Kamar A3 · Kos Melati"` or a
  vacant/no-lease fallback), status dot + label on the right.
- Row tap → `tenantDetail/{id}`.
- Empty state when no tenants (follows existing empty-state patterns).
- Reached from Settings "Semua penyewa"; keeps the `lainnya` bottom tab visually active per design.

### 4.2 TenantDetailScreen (design 09)
- Back + edit (pencil) top bar. Pencil → `TenantFormSheet` in edit mode.
- Centered avatar, name, unit subtitle.
- Green "Chat via WhatsApp" button — reuse `RentzyWhatsAppButton` + `WhatsAppLink.build(phone, …)`.
- Contact card: phone, emergency contact, **masked** ID number (show partial, e.g. `3273••••••••0004`).
- "SEWA AKTIF" card: active lease (unit · rent/period, start–now). Absent when no active lease.
- "CATATAN" notes card (hidden when empty).

### 4.3 TenantFormSheet (add / edit)
- Bottom sheet (pattern from `RecordPaymentSheet` / settings profile dialog). Fields: name (required),
  phone, emergency contact, ID number, notes. Save → `TenantRepository.saveTenant`.
- Two entry points: the lease form's "PENYEWA → + Baru" (returns the new tenant id into the form) and
  the Tenant Detail pencil (edit existing).

### 4.4 LeaseFormScreen — "Sewa baru" (design 10)
- Close (X) + title "Sewa baru".
- **UNIT** picker — vacant units (`observeVacantUnits`), preselectable via `unitId` nav arg (from Unit
  Detail). Selecting a unit prefills `rentAmount`/`billingPeriod` from the unit's base values.
- **PENYEWA** picker — existing tenants + "+ Baru" (opens `TenantFormSheet`).
- **NILAI SEWA** (rent), **PERIODE** (billing period), **HARI JATUH TEMPO** (due day), **DEPOSIT**,
  **MULAI** (start), **BERAKHIR** (end, optional).
- Info banner: bills auto-generate per period & due day.
- "Buat kontrak" → validate → `LeaseRepository.createLease` → pop back. Disabled until unit + tenant +
  required amounts are set.

### 4.5 End lease
- Unit Detail "Akhiri sewa" (currently disabled) → confirmation dialog → `LeaseRepository.endLease` →
  refresh detail (now vacant). New-bill button remains gated on an active lease.

---

## 5. Wiring & i18n

### Navigation (`app/shared` `RentzyApp.kt`)
- `composable("tenants")` → `TenantsListScreen(onBack, onOpenTenant = { id -> nav("tenantDetail/$id") }, onNewLease = { nav("leaseForm?unitId=0") })`.
- `composable("tenantDetail/{tenantId}")` (`LongType`) → `TenantDetailScreen(...)`.
- `composable("leaseForm?unitId={unitId}")` (`LongType`, default `0`) → `LeaseFormScreen(unitId, onBack, onSaved)`.
- All pushed (no bottom bar), consistent with property/bill forms.

### Settings (`settings-impl`)
- Replace `DisabledRow(s.allTenants, s.comingSoon)` with a `NavRow(s.allTenants) { onOpenTenants() }`;
  thread an `onOpenTenants` callback from `SettingsScreen` up to `RentzyApp`, which navigates to
  `tenants`. ("Kelola tipe sewa" stays a `DisabledRow`.)

### Unit Detail (`property-impl`)
`property-impl` must not depend on `tenants-impl`, so both lease actions are surfaced as callbacks that
the app shell wires up:
- **New lease (vacant unit):** the CTA calls `onNewLease(unitId)`, which `RentzyApp` routes to
  `leaseForm?unitId={id}`.
- **End lease (occupied unit):** enable "Akhiri sewa" behind a confirmation dialog rendered inside Unit
  Detail; on confirm it calls `onEndLease(leaseId)`. `RentzyApp` injects `tenants-impl`'s end-lease use
  case via Koin, runs it, and Unit Detail reloads (its existing `getUnitDetail` flow now returns the
  unit as vacant). This keeps `property-impl` free of any tenants dependency.
- **Occupied tenant card:** calls `onOpenTenant(tenantId)` → `RentzyApp` navigates to `tenantDetail/{id}`.

### Koin
- `TenantsModule`: `TenantRepository`, `LeaseRepository`, use cases, `TenantsList`/`TenantDetail`/
  `LeaseForm`/`TenantForm` view models. Register the module in the app's Koin startup list.
- `BillsModule`: bind `BillRefresher` → an impl wrapping `RefreshBillsUseCase`.

### i18n
- New `TenantsStrings` with the `t(en, id)` helper (like `BillsStrings`). Every label routed through it.
  Indonesian is the design's source language; provide faithful EN counterparts.

---

## 6. Testing (`commonTest`, fakes over mocks)

- **`LeaseRepositoryTest`**: `createLease` inserts an ACTIVE lease, flips the unit to `OCCUPIED`, and
  calls `BillRefresher` (fake records the call); `endLease` sets `ENDED` and flips the unit to `VACANT`.
- **`TenantRepositoryTest`**: search filters by name; tenant-list status derivation produces each of
  `Lunas` / `Telat` / `Belum bayar` / `Sebagian` from the matching latest-bill `BillStatus`, and a
  no-lease tenant yields the vacant/no-status fallback.
- **ViewModel tests**: `TenantsListViewModel` (search), `TenantDetailViewModel` (masking, active-lease
  presence/absence), `LeaseFormViewModel` (validation, unit preselect prefills rent/period, save),
  `TenantFormViewModel` (required name).
- **`TenantsStringsTest`**: EN/ID key parity (mirrors `PropertyStringsTest`).
- Use fake DAOs following the existing `FakeDaos.kt` patterns per feature.

---

## 7. Definition of done

- Both targets compile (`androidMain` + `iosMain`); no new Gradle plugins or version bumps.
- No hardcoded user-facing strings; EN/ID parity verified.
- No `-impl → -impl` feature dependency (bill refresh via `bills-api`).
- Settings "Semua penyewa" opens the tenants list; Unit Detail "Akhiri sewa" ends the lease and frees
  the unit; creating a lease occupies the unit and bills appear after refresh.
- Tests above pass.
