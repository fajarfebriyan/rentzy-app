# Property Feature — Design Spec

**Date:** 2026-08-23
**Status:** Approved for planning
**Feature:** `features/property` (rebuild + extend)
**Design source:** Claude Design project `f72a1b61-f46c-40b7-9e27-9fb83078ee15` — `Rentzy.dc.html` (screens 05/06/07) + `Rentzy Prototype.dc.html` (flow), `support.js`.
**PRD:** `docs/superpowers/prd/2026-08-21-rentzy-design.md` §6.2.

---

## 1. Goal

Replace the current bare Material3 Property scaffold (plain `LazyColumn` of `Card`s + `AlertDialog`)
with the full Property experience on the pink/coral design system (brand `#FF3D6A`, Plus Jakarta Sans,
`RentzyTokens`), matching the imported design. This is the reference feature for the app; other
features (tenants, leases, bills, expenses, reports, settings) follow later.

Follows the established feature template: `-api` (models/read-models) + `-impl`
(data → domain → presentation), Koin DI, in-code `*Strings` i18n, both targets compiling.

---

## 2. Scope

### In scope — five screens

| # | Screen | Content | Data |
|---|--------|---------|------|
| 05 | **Properti list** | search field, property cards (icon, name, address, unit count, occupancy text + progress bar), header "+" to add | real: properties + per-property unit counts / occupancy |
| 06 | **Detail properti (units)** | back header w/ name + address + edit pencil, 3 stat tiles (Total unit / Terisi / Kosong), filter chips (Semua / Terisi / Kosong), unit rows (short badge, label, tenant, status chip), "+ Tambah unit" | real: units + active-lease tenant per unit |
| 07 | **Detail unit** | rent card w/ status chip, current-tenant card w/ WhatsApp button, lease-terms card (period + due day, start, deposit), bill-history list; bottom actions "Akhiri sewa" / "+ Tagihan" | **real cross-feature reads** (Lease/Tenant/Bill via shared DAOs) |
| — | **Property form** | full-screen add/edit: name, address | write |
| — | **Unit form** | full-screen add/edit: label, rental type, base rent, billing period | write |

### Deferred (rendered, not wired)

Screen 07's write actions — **"Akhiri sewa"** (end lease) and **"+ Tagihan"** (create bill) — render in
the design's style but are **disabled / "coming soon"**. Ending leases and creating bills belong to the
Leases and Bills features, which are not built yet. The tenant card's **WhatsApp** button *is* wired
(read-only, opens `wa.me`).

All 07 content shows real data because the existing **sample-data seeder** populates tenants, leases,
and bills.

### Out of scope

- Tenants / Leases / Bills / Expenses / Reports / Settings features themselves.
- Full rental-type management (lives in Settings later). Only inline rental-type creation from the unit
  form is included (§6).
- Any networking, auth, or cloud sync (repo guardrail).

---

## 3. Navigation

The app shell (`app/shared/.../RentzyApp.kt`) uses Navigation Compose with a bottom bar over five
top-level destinations. `PropertyListScreen` stays wired as the `PROPERTI` tab.

Add pushed (non-top-level) routes to the same `NavHost`:

| Route | Args | Screen |
|-------|------|--------|
| `propertyDetail/{propertyId}` | `propertyId: Long` | 06 Detail properti |
| `unitDetail/{unitId}` | `unitId: Long` | 07 Detail unit |
| `propertyForm?propertyId={propertyId}` | optional `propertyId` (edit) | Property form |
| `unitForm/{propertyId}?unitId={unitId}` | `propertyId` + optional `unitId` (edit) | Unit form |

**Flow** (confirmed against the prototype): Properti list → tap card → `propertyDetail` → tap unit row →
`unitDetail`. "+" on list → `propertyForm`. Edit pencil on 06 → `propertyForm?propertyId=`.
"+ Tambah unit" on 06 → `unitForm/{propertyId}`. Tapping a unit's edit → `unitForm/{propertyId}?unitId=`.

**Bottom bar** hides on non-top-level routes — detail/form screens are full-screen with their own back
header and bottom action button, per the design (no `RentzyTab` on screens 06/07/forms). Implement by
checking whether `currentRoute` is one of the top-level destinations before rendering `RentzyBottomBar`,
and dropping the bottom-inset padding accordingly on pushed routes.

---

## 4. Architecture & modules

Reuse the existing `property-api` / `property-impl` split.

```
property-api
  model/            Property, RentalUnit, RentalType           (exist)
  model/            + occupancy read-models (§5)
property-impl
  data/   PropertyRepository, PropertyMapper                   (extend)
  domain/ use cases                                            (extend)
  presentation/
    PropertyListScreen / State / ViewModel                    (rebuild)
    PropertyDetailScreen / State / ViewModel                  (new)
    UnitDetailScreen / State / ViewModel                      (new)
    PropertyFormScreen / State / ViewModel                    (new)
    UnitFormScreen / State / ViewModel                        (new)
    PropertyStrings                                            (new, EN/ID)
  di/     propertyModule                                       (extend)
```

Each screen: `BaseViewModel<State>` + `Resource<T>` for async lists (mirrors Home/PropertyList).
One clear responsibility per ViewModel; no ViewModel reaches into another feature's `-impl`.

---

## 5. Data layer

### DAOs

`PropertyRepository` already injects `PropertyDao`, `UnitDao`, `RentalTypeDao`. Add **read-only** access
to `LeaseDao`, `TenantDao`, `BillDao`. These are shared `libraries/database` DAOs — using them is **not** a
feature-`-impl`-on-feature-`-impl` dependency, so it respects the guardrail. Add DAO query methods where
missing (e.g. active lease for a unit, tenant by id, bills for a lease, unit counts by property/status).

### Occupancy — source of truth

- **Status chip & stat-tile counts** derive from `UnitEntity.status` (`VACANT` / `OCCUPIED`) — the PRD's
  maintained field ("ending a lease sets its unit back to VACANT").
- **Tenant name** on a unit derives from the unit's **active lease → tenant**.
- If a unit is `OCCUPIED` but has no active lease (inconsistent/seed edge), show the status chip and a
  "no tenant" placeholder; do not crash.
- Per-property occupancy on screen 05 = `occupied / total` unit counts.

### Read-models (in `property-api`)

Because `tenant-api` / `lease-api` / `bill-api` do not exist yet, screen 07's cross-feature reads use
lightweight read-models defined in `property-api`:

- `UnitDetail` — unit + property name + rental-type name + status.
- `TenantContact` — tenant name, phone (for WhatsApp).
- `LeaseSummary` — billing period + due day, start date, deposit amount.
- `BillHistoryItem` — period label, due/paid date, status (UNPAID/PARTIAL/PAID/LATE).

When Tenants/Leases/Bills features are built, these migrate to their own `-api` modules and Property reads
through those instead. Note this as a known follow-up.

### Mapper

`PropertyMapper` extends to build the read-models from entities (pure functions, unit-testable).

---

## 6. Rental types (unit form)

The unit form's **rental type** field is a dropdown of existing `RentalType`s plus an inline
"**+ Add new type**" action (name + default billing period), persisted via the existing `RentalTypeDao`.
If no rental types exist, seed a small set of sensible defaults (e.g. Kamar kos / Rumah / Ruko) so the
dropdown is never empty. Full rental-type management remains a Settings concern (out of scope).

Unit form fields: **label** (e.g. "Kamar A3"), **rental type** (dropdown + inline add), **base rent**
(currency input, locale-aware), **billing period** (MONTHLY / YEARLY / CUSTOM dropdown). Save via
`SaveUnitUseCase`; new units default to `VACANT`.

---

## 7. Design-system components (`libraries/design`)

Add reusable, feature-agnostic components (colors/spacing from `RentzyTokens`, icons from `RentzyIcons`,
no material-icons dependency):

- `RentzySearchField` — rounded grey search input (05).
- `RentzyFilterChips` — segmented pill row, one active (06 / reusable for Bills later).
- `RentzyFormScaffold` — full-screen form shell: back/close header + title, scrollable body slot,
  pinned bottom brand-button. Used by both forms (matches SETUP-2 / LEASE-FORM pattern).
- `RentzyFieldLabel` — uppercase 12px grey label above an input row.
- `RentzyStatusChip` — pill with configurable bg/fg (occupied green, vacant grey; reusable for bill
  statuses later).
- `RentzyWhatsAppButton` — green rounded WhatsApp glyph button.
- Small stat-tile and list-row primitives as needed (or keep local to the feature if not reused).

**WhatsApp / share bridge:** opening `wa.me/<phone>?text=` uses a platform bridge. Reuse the repo's
existing share/intent `expect`/`actual` if present; otherwise add a minimal `expect fun openWhatsApp(...)`
with Android (`Intent`) / iOS (`UIApplication.openURL`) actuals. Keep it in a shared/platform module, not
in a feature `-impl`, if it will be reused by Tenants/Bills.

---

## 8. Cross-cutting requirements

- **i18n:** `PropertyStrings(language)` with `when(AppLanguage)` EN/ID, read via `SettingsStore.language`
  (koinInject + collectAsState). **No composeResources** for strings (packaging limitation — see project
  memory / `ai/`). Zero hardcoded user-facing strings.
- **Currency:** amounts formatted with the existing locale-aware `Rp`/currency formatter used by Home.
- **Both targets compile:** every change works on `androidMain` + `iosMain`; platform code via
  `expect`/`actual`. Verify with `:app:androidApp:assembleDebug` and
  `:app:shared:compileKotlinIosSimulatorArm64`.
- **Tests** (`:module:testAndroidHostTest`, JVM host, fake DAOs — mirrors Home):
  - Mapper: entity → read-model correctness (occupancy, tenant resolution, bill-history mapping).
  - Repository: occupancy counts, active-lease/tenant resolution, empty/edge cases.
  - ViewModels: list/detail/form state transitions (loading → success/empty/error; save; validation).

---

## 9. Definition of done

- Screens 05, 06, 07 + property form + unit form implemented on the design system and navigable per §3.
- 05/06 show real properties, units, occupancy, and active-lease tenants from Room (seeded data).
- 07 shows real rent, tenant (+ working WhatsApp), lease terms, and bill history; "Akhiri sewa" and
  "+ Tagihan" are visibly disabled / coming-soon.
- Add/edit property and add/edit unit persist correctly; new units default to `VACANT`; rental type is
  selectable with inline create.
- Fully EN/ID with no hardcoded strings; currency locale-aware.
- Both targets compile; the above tests pass.

---

## 10. Known follow-ups (not this feature)

- Migrate `UnitDetail` / `TenantContact` / `LeaseSummary` / `BillHistoryItem` read-models to
  `tenant-api` / `lease-api` / `bill-api` when those features exist, and read through them.
- Wire 07's "Akhiri sewa" and "+ Tagihan" once Leases and Bills features land.
- Full rental-type management screen in Settings.
