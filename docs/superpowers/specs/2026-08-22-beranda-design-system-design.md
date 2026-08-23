# Beranda + Design System — Design Spec

**Date:** 2026-08-22
**Status:** Approved (design), pending implementation plan
**Scope:** First real feature slice — rebuild the Home/Beranda screen to match the imported
Claude Design prototype, and establish the Rentzy design system in `libraries/design` that
Beranda (and every later screen) consumes.

## Source

- Imported prototype: `Rentzy Prototype.dc.html` (Claude Design project
  `f72a1b61-f46c-40b7-9e27-9fb83078ee15`, "Rentzy rental management app"). 16 linked screens;
  this slice implements the **Beranda** screen + shared app shell.
- Product/data model source of truth: PRD at
  `/Users/fajar.febriyan/OtherSide/Landlord/docs/superpowers/specs/2026-08-21-rentzy-design.md`.
- Repo conventions: `ai/architecture.md`, `ai/compose-conventions.md`, `ai/code-patterns.md`,
  `ai/naming-conventions.md`, `ai/testing-conventions.md`. The `property` feature is the
  reference pattern.

## Goals

1. Establish a reusable design system (theme tokens + core components) in `libraries/design`
   matching the prototype's visual language.
2. Rebuild the Beranda screen faithfully, backed by **real Room data** end-to-end.
3. Restyle + restructure the app shell (bottom nav + edge-to-edge) so Beranda looks complete
   in-app.

## Non-goals

- Building the Tagihan, Keuangan, Penyewa, Lease, or Notification screens (placeholder
  "Coming soon" screens remain until each is built as its own slice).
- Dark-mode pixel-perfection (prototype is light-first; dark scheme stays defined and
  non-broken via tokens, but is not the design target).
- Changing toolchain/dependency versions or adding Gradle plugins.

## Key decisions (from brainstorming)

| Decision | Choice |
|---|---|
| Design-system scope | Full overhaul of theme **and** build core reusable components now |
| Data fidelity | Full real data from Room, including the "Tagihan mendatang" list (JOIN) |
| App-shell scope | Restyle bottom bar **and** restructure tabs to match the design |
| Placeholder screens | Tagihan/Keuangan/Lainnya stay "Coming soon" for now |
| Font | Bundle Plus Jakarta Sans (Google Fonts, OFL); download confirmed at implementation time |

## Design tokens (from prototype)

- **Brand:** `#FF3D6A` (primary), header gradient `linear-gradient(160deg, #FF2E6E, #FF5A5C)`,
  hover/darker `#E62E58`.
- **Semantic:** success `#16A34A` (bg `#DCFCE7`), danger `#DC2626` (bg `#FEE2E2`),
  accent purple `#7C3AED` (bg `#EDE9FE`), WhatsApp green `#25D366`.
- **Neutrals:** ink `#1A1A1F`, muted `#6B6B72`, faint `#9A9AA2`, surface `#F7F7F9`,
  card white `#FFFFFF`, hairline `#F1F2F5` / `#ECECEF`.
- **Radii:** cards 20–22, buttons/tiles 16, small tiles 12–13, chips/pills 999 (full).
- **Shadow:** soft, e.g. `0 10px 30px -14px rgba(20,20,30,.2)` (elevated card),
  `0 6px 20px -16px rgba(20,20,30,.2)` (list card).
- **Type:** Plus Jakarta Sans, weights 400/500/600/700/800. Display numbers are 800 with
  tight tracking (`-.8px`).

## Architecture

### A. Design system — `libraries/design`

Approach: **Material3 + a `RentzyTokens` CompositionLocal**.

- `theme/Color.kt` — replace teal palette with the token palette above.
- `theme/Theme.kt` — `RentzyTheme` maps `MaterialTheme.colorScheme` (primary=pink,
  error=danger, etc.) and provides `LocalRentzyTokens`. Light + dark schemes both defined.
- `theme/RentzyTokens.kt` (new) — data holder for values that have no Material color role:
  `headerGradient: Brush`, `success`, `successContainer`, `mutedText`, `faintText`,
  `surfaceElevated`, radii, shadow specs. Exposed via `LocalRentzyTokens` +
  `MaterialTheme`-style accessor (e.g. `RentzyTheme.tokens`).
- `theme/Type.kt` (new) — Plus Jakarta Sans `FontFamily` from `composeResources/font/`,
  wired into a Material3 `Typography`.
- Fonts: `libraries/design/src/commonMain/composeResources/font/` — Plus Jakarta Sans
  `.ttf` (Regular/Medium/SemiBold/Bold/ExtraBold). Downloaded from Google Fonts (OFL).
  Requires explicit download approval before fetching.

### B. Core components — `libraries/design/component`

Stateless, token-driven, data+callback only:

- `RentzyGradientHeader` — gradient background + content slot; handles top status-bar inset.
- `RentzyStatCard` — number card; `large` variant (income + trend row) and `compact` variant
  (label + value + subtitle, optional danger color).
- `RentzyOccupancyDonut` — conic/arc progress ring with center percentage + side label.
- `RentzyQuickAction` — rounded icon tile + two-line caption + onClick.
- `RentzySectionHeader` — bold title + optional trailing "See all ›" action.
- `RentzyBillRow` — leading urgency bar + tenant/unit + amount/due; onClick.
- Restyle existing `RentzyButton`, `RentzyTextField`, `RentzyStateViews` to the new tokens.

Components live in `:libraries:design`; anything genuinely Beranda-only stays feature-local.

### C. Beranda feature — `features/home`

**`home-api` (`model/`)**
- Extend `DashboardSummary`: add `prevMonthIncome: Double` (for the trend %),
  `overdueBillCount: Int`. Keep `netThisMonth`/`occupancyRatio` derived props; add
  `incomeTrendRatio: Float?` derived from prev vs current income.
- New `UpcomingBill(tenantName: String, unitLabel: String, amount: Double, dueDate: LocalDate,
  urgency: BillUrgency)` where `BillUrgency` (LATE/DUE_SOON/UPCOMING) drives the row color.

**`libraries/database` — `BillDao`**
- New relational read for the upcoming list, e.g.
  `observeUpcomingWithTenantUnit(until: String): Flow<List<UpcomingBillRow>>` — a `@Query`
  JOIN across `bills → leases → units`, `leases → tenants`, returning a POJO
  (billId, amount, dueDate, status, tenantName, unitLabel). Filter to
  `status IN ('UNPAID','PARTIAL','LATE')` and `dueDate <= :until`, order by `dueDate ASC`.

**`home-impl`**
- `data/HomeRepository` — add prev-month income (reuse `paymentDao.totalIncomeBetween` for the
  previous month range), overdue count (bills with status LATE, or due before today), and map
  `UpcomingBillRow → UpcomingBill` (urgency from dueDate vs today + status). Inject the extra
  DAOs it needs (bill already injected; ensure lease/unit/tenant access via the JOIN query so
  no new cross-feature deps).
- `data/UpcomingBillMapper` — pure mapping row → domain incl. urgency calc.
- `domain/GetDashboardSummaryUseCase` (exists) + `GetUpcomingBillsUseCase` (new, or fold into
  summary — decide in plan; prefer a single `HomeState` fed by repository).
- `presentation/HomeState` — `summary: Resource<DashboardSummary>`,
  `upcomingBills: Resource<List<UpcomingBill>>` (or a combined `Resource<HomeDashboard>`).
- `presentation/HomeViewModel` — load both on init via `viewModelScope.launch(dispatchers.io)`.
- `presentation/HomeScreen` — rebuild to match the prototype: gradient header (greeting +
  month + notif bell), income stat card w/ trend, arrears + occupancy-donut row, 3 quick
  actions, "Tagihan mendatang" section + bill rows. Nav via lambda params
  (`onOpenBills`, `onOpenExpenses`, `onOpenNotifications`, `onAddBill`). Currency via
  `formatCurrency(amount, currencyCode)`; `currencyCode` from `SettingsStore`.

### D. App shell — `app/shared`

- `navigation/RentzyDestination` — restructure to `BERANDA, PROPERTI, TAGIHAN, KEUANGAN,
  LAINNYA` (routes + string-resource labels). Tenants is no longer a top tab.
- `ui/RentzyBottomBar` — restyle: real icons (Material icons or vector paths mirroring the
  prototype), active tint = primary pink, token-based colors.
- `ui/RentzyApp` — enable edge-to-edge so the Beranda gradient draws behind the status bar
  (`WindowInsets` / Compose insets; no `expect/actual` needed — header pads by
  `WindowInsets.statusBars`). Wire new routes; Beranda quick-actions navigate to
  Tagihan/Keuangan. Placeholder `RentzyEmptyState` screens for Tagihan/Keuangan/Lainnya.
  A "Semua penyewa" entry inside Lainnya opens a (placeholder) Tenants screen.

### E. Internationalization

- String tables in `commonMain/composeResources/values/strings.xml` (EN) +
  `values-id/strings.xml` (ID) in `home-impl` (screen text) and `app/shared` (tab labels).
  No hardcoded user-facing strings. Greeting name and month are data/formatted, not literals.

### F. Loading / Error / Empty

- Loading → `RentzyLoading`. Error → `RentzyEmptyState` (title + message).
- Empty (no properties yet) → dedicated Beranda-empty content matching the prototype's
  "Belum ada properti" state with a "+ Tambah properti" CTA (navigates to property setup /
  property list). Empty state is driven by `totalUnits == 0` (or property count == 0).

## Data flow

```
HomeScreen (Composable)
  → HomeViewModel.load()  [viewModelScope.launch(dispatchers.io)]
      → GetDashboardSummaryUseCase → HomeRepository.getSummary()
            → paymentDao.totalIncomeBetween(thisMonth) / (prevMonth)
            → billDao.totalOutstanding() / overdue count
            → unitDao.countOccupied() / count()
      → upcoming bills → HomeRepository.observeUpcomingBills()
            → billDao.observeUpcomingWithTenantUnit(horizon) → mapper → List<UpcomingBill>
  → setState { copy(summary = Success(...), upcomingBills = Success(...)) }
  → Screen recomposes via collectAsStateWithLifecycle()
```

## Testing

- `HomeRepositoryTest` (fake DAOs): income trend ratio (incl. zero prev-month), overdue count,
  upcoming-bill urgency classification, empty database → empty/zero summary.
- `UpcomingBillMapperTest`: row → domain, urgency from dueDate vs today + status.
- `HomeViewModelTest`: Uninitialized → Loading → Success/Error transitions; empty vs populated.
- Fakes over mocks (per `ai/testing-conventions.md`).

## Definition of done

- Both Android and iOS targets compile (`commonMain` shared; no target-specific breakage).
- Beranda renders with real data; loading/error/empty handled.
- Zero hardcoded user-facing strings (EN + ID present).
- Money formatted via `formatCurrency`; colors/typography via design tokens (no ad-hoc hex in
  the feature).
- New/changed logic covered by tests; existing tests still pass.
- No toolchain/dependency/plugin changes.

## Open items to resolve during planning

- Whether `HomeState` uses one combined `Resource<HomeDashboard>` or two separate resources
  (summary + upcomingBills). Lean: combined for a single load lifecycle.
- Exact icon source for bottom bar + quick actions (Material icons vs bundled vector assets
  mirroring the prototype SVGs).
- Exact Room JOIN POJO shape and whether a `@Transaction`/relation or a flat JOIN query.
