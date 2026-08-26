# Reminders Feature — Design Spec

**Date:** 2026-08-26
**Status:** Approved for planning
**Platform scope:** iOS full implementation now; Android kept as a safe no-op stub with a note (logic is shared, only the platform sink lands later).

## Summary

Rentzy's Settings screen already advertises two reminder rows ("Bill due" / "Lease
ending — D-30") behind disabled toggles, and `SettingsStore` already persists an
unused `reminderOffsetDays` (default 3). This feature turns those into working local
notifications:

- **Bill-due reminders** — fire `dueDate − offset` days before an unpaid bill is due.
- **Lease-end reminders** — fire `endDate − 30` days before an active lease ends.

Both are offline local notifications. No backend, no networking (guardrail #1).

## Decisions (locked)

| Question | Decision |
|---|---|
| Reminder types in MVP | Both bill-due and lease-end |
| Platform now | **iOS only** (full). Android stays a stub with a note; shared logic lives in `commonMain` so Android later only fills the platform sink. |
| Settings controls | Per-type on/off toggles **+ editable offset for bills**. Lease offset fixed at 30 days. |
| Permission timing | Requested **when the user first enables a reminder toggle** (contextual). On denial, revert the toggle and show a hint to enable notifications in iOS Settings. |
| Where the logic lives | Existing `settings-impl` module (owns the reminder UI + prefs, already depends on `:libraries:database`). No new Gradle module → `settings.gradle.kts` untouched (guardrail #5). |
| Reconcile strategy | Batch `Notifier.sync(list)` = remove all app-owned pending notifications + reschedule the given list. Idempotent; maps directly to iOS APIs. |

## Separation of concerns (so Android is trivial later)

All **decision logic** is pure and in `commonMain`; only notification **execution** is
platform-specific.

| Layer | Location | Platform |
|---|---|---|
| `ReminderPlanner` (computes which reminders exist) | `settings-impl/commonMain` | shared |
| `SyncRemindersUseCase` (reads DB → planner → Notifier) | `settings-impl/commonMain` | shared |
| `Notifier` interface + models | `:libraries:platform/commonMain` | shared |
| `IosNotifier` (UNUserNotificationCenter) | `:libraries:platform/iosMain` | **iOS full** |
| `AndroidNotifier` (safe no-op + TODO) | `:libraries:platform/androidMain` | **stub** |

## Component: `Notifier` contract (`:libraries:platform`)

Replaces the current unused `schedule(id, ...)` / `cancel(id)` interface.

```kotlin
data class ScheduledReminder(
    val id: String,            // deterministic: "bill-<billId>", "lease-<leaseId>"
    val title: String,
    val body: String,
    val atEpochSeconds: Long,  // local fire time as epoch seconds
)

enum class ReminderPermission { GRANTED, DENIED, NOT_DETERMINED }

interface Notifier {
    suspend fun authorizationStatus(): ReminderPermission
    suspend fun requestAuthorization(): ReminderPermission   // triggers system prompt if NOT_DETERMINED
    suspend fun sync(reminders: List<ScheduledReminder>)      // remove all app-owned pending + schedule these
}
```

Methods are `suspend` because iOS notification APIs are completion-handler based
(wrapped via `suspendCancellableCoroutine`).

## Component: `ReminderPlanner` (pure, `commonMain`)

The shared brain. Android reuses it verbatim.

**Inputs:**
- `now` and the device time zone (via `kotlinx-datetime`).
- Settings: `billEnabled`, `billOffsetDays`, `leaseEnabled` (lease offset is a constant `LEASE_OFFSET_DAYS = 30`).
- Unpaid/upcoming bills (from `UpcomingBillRow`: `billId, amount, dueDate, status, tenantName, unitLabel`).
- Expiring active leases (from a new joined row — see DAO change).
- Localized templates (`ReminderStrings(lang)`) + a currency-format lambda.

**Rules:**
- **Bill:** `fireTime = dueDate − billOffsetDays` at **09:00 local**. Skip if `fireTime <= now`. `id = "bill-<billId>"`. Body e.g. *"Tagihan <tenant> – <unit> jatuh tempo <tgl>, Rp X"*.
- **Lease:** `fireTime = endDate − 30d` at 09:00 local. Skip if `fireTime <= now`. `id = "lease-<leaseId>"`. Body e.g. *"Kontrak <tenant> – <unit> berakhir <tgl>"*.
- **Horizon + cap:** `FIRE_HORIZON_DAYS = 90` — only schedule reminders whose `fireTime` is within 90 days ahead. Cap total at **`MAX_PENDING = 60`** (< iOS's 64 pending-notification limit). If the planned set exceeds the cap, keep the earliest `fireTime` first.
- If a type's toggle is off, emit none of that type.

Note on the DB query window: fetch candidates by *event* date, not fire date, so
nothing near the horizon edge is missed — bills with `dueDate <= now + FIRE_HORIZON_DAYS + billOffsetDays`,
leases with `endDate <= now + FIRE_HORIZON_DAYS + LEASE_OFFSET_DAYS`. The planner then
applies the exact `fireTime <= now + FIRE_HORIZON_DAYS` filter.

**Output:** `List<ScheduledReminder>`.

## Component: `SyncRemindersUseCase` (`commonMain`, `NoParamUseCase`)

1. Read reminder settings from `SettingsStore` (enabled flags, offset, language, currency).
2. Short-circuit: if permission is not `GRANTED`, call `notifier.sync(emptyList())` (clears anything stale) and return.
3. Query DB off the main thread (`CoroutineDispatchers.io`, guardrail #6):
   - `billDao.upcomingWithTenantUnit(until = now + FIRE_HORIZON_DAYS + billOffsetDays, limit = MAX_PENDING)`.
   - `leaseDao.expiringWithTenantUnit(until = now + FIRE_HORIZON_DAYS + LEASE_OFFSET_DAYS, limit = MAX_PENDING)` (new query).
4. Run `ReminderPlanner.plan(...)`.
5. `notifier.sync(plannedList)`.

## When sync runs

1. **App launch** — in `RentzyRoot`'s `LaunchedEffect`, alongside `refreshBills()`.
2. **Settings change** — when the user toggles a reminder or changes the offset.

*Not in MVP:* re-syncing after a payment/bill/lease mutation while the app is open.
Launch-time reconciliation covers the common case; because the bill offset is
typically D-3, the staleness window is small. Documented as a future enhancement.

## Settings UX

- Two reminder rows become **live toggles** (bill on/off, lease on/off), persisted in `SettingsStore`.
- The "Bill due" row gets an **offset picker** ("remind D-N") bound to `reminderOffsetDays`. Lease stays D-30 (constant, not user-editable).
- **First-enable permission flow (in `SettingsViewModel`):**
  - On toggling a reminder ON: check `authorizationStatus()`. If `NOT_DETERMINED`, call `requestAuthorization()`.
  - If the result is not `GRANTED`: keep the toggle **off**, set a `permissionDenied` state flag → show hint *"Enable notifications in iOS Settings"* / *"Aktifkan notifikasi di Pengaturan iOS"*.
  - If `GRANTED`: persist enabled=true and run `SyncRemindersUseCase`.
  - On toggling OFF: persist enabled=false and run sync (drops that type's reminders).
- All user-facing strings are bilingual EN/ID (guardrail #7).

## iOS implementation (`IosNotifier`)

- `authorizationStatus`: `getNotificationSettingsWithCompletionHandler` → map `authorizationStatus`.
- `requestAuthorization`: `requestAuthorizationWithOptions(alert + sound + badge)`.
- `sync`: `removeAllPendingNotificationRequests()` (the app owns all its notifications), then for each reminder build `UNMutableNotificationContent` + a `UNCalendarNotificationTrigger` (local date components, `repeats = false`) with `identifier = reminder.id`, and `add`.

## Android (note only, not implemented)

Change `AndroidNotifier` to a **safe no-op** (must NOT throw — the launch sync runs on
Android too, and throwing would crash startup):
- `authorizationStatus` → `DENIED`, `requestAuthorization` → `DENIED`, `sync` → no-op.
- Add a comment: scheduling logic lives in the shared `ReminderPlanner`; the Android
  implementation later fills `sync` / permission using WorkManager +
  NotificationManager + the `POST_NOTIFICATIONS` runtime permission.

## Database change

Add one joined query + row model, mirroring `observeActiveLeaseOptions`:

```kotlin
// ExpiringLeaseRow.kt
data class ExpiringLeaseRow(
    val leaseId: Long,
    val tenantName: String,
    val unitLabel: String,
    val endDate: String,
)

// LeaseDao
@Query("""
    SELECT l.id AS leaseId, t.name AS tenantName, u.label AS unitLabel, l.endDate AS endDate
    FROM leases l
    JOIN units u ON l.unitId = u.id
    JOIN tenants t ON l.tenantId = t.id
    WHERE l.status = 'ACTIVE' AND l.endDate IS NOT NULL AND l.endDate <= :until
    ORDER BY l.endDate ASC
""")
suspend fun expiringWithTenantUnit(until: String, limit: Int): List<ExpiringLeaseRow>
```

Bill data reuses the existing `BillDao.upcomingWithTenantUnit(until, limit)`.

## Testing

- **`ReminderPlannerTest`** (pure, the DoD core): offset math, skip-past, horizon/cap,
  per-type enable flags, EN and ID templates, deterministic ids.
- **`SyncRemindersUseCaseTest`**: fake DAOs + fake `Notifier` capturing the synced list;
  covers permission short-circuit and disabled-type cases. Follows the existing
  `FakeDaos` test pattern.

## File change list

**New**
- `settings-impl/commonMain/.../reminders/ReminderPlanner.kt`
- `settings-impl/commonMain/.../reminders/SyncRemindersUseCase.kt`
- `settings-impl/commonMain/.../reminders/ReminderStrings.kt` (bilingual templates)
- `database/commonMain/.../dao/ExpiringLeaseRow.kt`
- Tests: `ReminderPlannerTest.kt`, `SyncRemindersUseCaseTest.kt`

**Changed**
- `:libraries:platform` — `Notifier.kt` (new interface + models), `IosNotifier` (full impl), `AndroidNotifier` (safe no-op + note), `Stubs.*` cleanup as needed, platform Koin modules if constructor signatures change.
- `:libraries:database` — `LeaseDao.kt` (+1 query).
- `:libraries:localstorage` — `SettingsStore.kt` (+2 boolean prefs: `billReminderEnabled`, `leaseReminderEnabled`; reuse `reminderOffsetDays`).
- `settings-impl` — `SettingsState.kt`, `SettingsViewModel.kt`, `SettingsScreen.kt`, `SettingsStrings.kt`; Koin `SettingsModule` wiring for planner/use case/Notifier.
- `:app:shared` — `RentzyApp.kt` (launch-time sync), app Koin assembly if needed.

## Guardrails honored

- Offline-first, no networking/auth (#1).
- No dependency/toolchain/plugin/`settings.gradle.kts`/root-build changes (#3, #4, #5) — reusing `settings-impl`, no new module.
- DB work off the main thread via `CoroutineDispatchers.io` (#6).
- No hardcoded user-facing strings; EN/ID throughout (#7).
- Uses `BaseUseCase`/`NoParamUseCase`, `expect`/`actual`, feature `-impl` + `:libraries` structure (Definition of Done).
