# Reminders Feature Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Turn Rentzy's disabled "Bill due" / "Lease ending" Settings rows into working offline local notifications, fully implemented on iOS with all decision logic shared in `commonMain` so Android only needs its platform sink later.

**Architecture:** A pure `ReminderPlanner` (commonMain) computes which notifications should exist from unpaid bills + expiring leases + settings. `SyncRemindersUseCase` (commonMain) reads the DB via a narrow `ReminderDataSource`, runs the planner, and hands the result to a platform `Notifier.sync(list)` that reconciles pending notifications (remove-all + reschedule). Reminders re-sync at app launch and whenever the user changes a reminder toggle/offset. iOS implements `Notifier` with `UNUserNotificationCenter`; Android stays a safe no-op stub.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform, Koin, Room (KMP), kotlinx-datetime 0.7.1 (`kotlin.time.Clock`/`Instant` + `kotlinx.datetime.LocalDate`), kotlinx-coroutines, `UNUserNotificationCenter` (iOS).

**Reference spec:** `docs/superpowers/specs/2026-08-26-reminders-design.md`

---

## File Structure

**New files**
- `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/IosNotifier.kt` — real iOS notifier.
- `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/ExpiringLeaseRow.kt` — DAO row.
- `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/ReminderStrings.kt` — bilingual notification content + date formatting.
- `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/ReminderPlanner.kt` — pure planner.
- `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/ReminderDataSource.kt` — narrow DB reader + DAO-backed adapter.
- `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/SyncRemindersUseCase.kt` — glue use case.
- `features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/reminders/ReminderPlannerTest.kt`
- `features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/reminders/SyncRemindersUseCaseTest.kt`

**Modified files**
- `libraries/platform/src/commonMain/kotlin/com/rentzy/platform/Notifier.kt` — new interface + models.
- `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/Stubs.ios.kt` — drop `IosNotifier` (moved out).
- `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/Stubs.android.kt` — `AndroidNotifier` → safe no-op + note.
- `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/LeaseDao.kt` — `+expiringWithTenantUnit`.
- `libraries/localstorage/src/commonMain/kotlin/com/rentzy/localstorage/SettingsStore.kt` — `AppSettings` gains reminder members; store adds 2 prefs.
- `features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/FakeAppSettings.kt` — implement new members.
- `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsState.kt`
- `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsViewModel.kt`
- `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsScreen.kt`
- `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsStrings.kt`
- `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/di/SettingsModule.kt`
- `features/settings/settings-impl/build.gradle.kts` — add `:libraries:platform` dependency.
- `app/shared/src/commonMain/kotlin/com/rentzy/shared/ui/RentzyApp.kt` — launch-time sync.

---

## Task 1: `Notifier` contract + models

**Files:**
- Modify: `libraries/platform/src/commonMain/kotlin/com/rentzy/platform/Notifier.kt`

- [ ] **Step 1: Replace the interface**

Overwrite `Notifier.kt` with:

```kotlin
package com.rentzy.platform

/** One local notification to schedule. [id] is stable ("bill-42" / "lease-7"). */
data class ScheduledReminder(
    val id: String,
    val title: String,
    val body: String,
    val atEpochSeconds: Long,
)

/** Result of checking/requesting the OS notification permission. */
enum class ReminderPermission { GRANTED, DENIED, NOT_DETERMINED }

/**
 * Schedules offline local notifications for bill due dates and expiring leases.
 * iOS is backed by UNUserNotificationCenter; Android (later) by WorkManager +
 * NotificationManager. All "which reminders exist" logic lives in the shared
 * ReminderPlanner — this interface is only the platform execution sink.
 */
interface Notifier {
    /** Current authorization state, without prompting. */
    suspend fun authorizationStatus(): ReminderPermission

    /** Prompt for authorization if NOT_DETERMINED; returns the resulting state. */
    suspend fun requestAuthorization(): ReminderPermission

    /** Remove all app-owned pending notifications, then schedule [reminders]. */
    suspend fun sync(reminders: List<ScheduledReminder>)
}
```

- [ ] **Step 2: Verify commonMain still compiles (interface only; impls updated in Tasks 2–3)**

The platform module won't fully compile until Tasks 2 & 3 update the actuals. Proceed to Task 2; a combined compile check happens in Task 3.

- [ ] **Step 3: Commit**

```bash
git add libraries/platform/src/commonMain/kotlin/com/rentzy/platform/Notifier.kt
git commit -m "feat(platform): redefine Notifier around batch sync + permission"
```

---

## Task 2: iOS `Notifier` implementation

**Files:**
- Create: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/IosNotifier.kt`
- Modify: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/Stubs.ios.kt`

- [ ] **Step 1: Remove the old `IosNotifier` from `Stubs.ios.kt`**

Edit `Stubs.ios.kt` so it keeps ONLY the report exporter stub:

```kotlin
package com.rentzy.platform

/**
 * Placeholder platform bridges. Real implementations (PDFKit / OOXML export)
 * land during feature development.
 */
class IosReportExporter : ReportExporter {
    override suspend fun exportXlsx(fileName: String, document: ReportDocument): String {
        throw NotImplementedError("ReportExporter is implemented during feature development")
    }

    override suspend fun exportPdf(fileName: String, document: ReportDocument): String {
        throw NotImplementedError("ReportExporter is implemented during feature development")
    }
}
```

- [ ] **Step 2: Create `IosNotifier.kt`**

```kotlin
package com.rentzy.platform

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

/**
 * iOS local notifications via UNUserNotificationCenter. The app owns all of its
 * notifications, so [sync] clears every pending request before rescheduling.
 */
class IosNotifier : Notifier {

    private val center = UNUserNotificationCenter.currentNotificationCenter()

    override suspend fun authorizationStatus(): ReminderPermission =
        suspendCancellableCoroutine { cont ->
            center.getNotificationSettingsWithCompletionHandler { settings ->
                val status = settings?.authorizationStatus
                cont.resume(
                    when (status) {
                        UNAuthorizationStatusAuthorized,
                        UNAuthorizationStatusProvisional,
                        UNAuthorizationStatusEphemeral,
                        -> ReminderPermission.GRANTED
                        UNAuthorizationStatusNotDetermined -> ReminderPermission.NOT_DETERMINED
                        else -> ReminderPermission.DENIED
                    },
                )
            }
        }

    override suspend fun requestAuthorization(): ReminderPermission =
        suspendCancellableCoroutine { cont ->
            val options = UNAuthorizationOptionAlert or
                UNAuthorizationOptionSound or
                UNAuthorizationOptionBadge
            center.requestAuthorizationWithOptions(options) { granted, _ ->
                cont.resume(if (granted) ReminderPermission.GRANTED else ReminderPermission.DENIED)
            }
        }

    override suspend fun sync(reminders: List<ScheduledReminder>) {
        center.removeAllPendingNotificationRequests()
        val calendar = NSCalendar.currentCalendar
        val units = NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay or
            NSCalendarUnitHour or NSCalendarUnitMinute
        reminders.forEach { reminder ->
            val content = UNMutableNotificationContent().apply {
                setTitle(reminder.title)
                setBody(reminder.body)
                setSound(UNNotificationSound.defaultSound)
            }
            val date = NSDate.dateWithTimeIntervalSince1970(reminder.atEpochSeconds.toDouble())
            val components = calendar.components(units, date)
            val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
                dateComponents = components,
                repeats = false,
            )
            val request = UNNotificationRequest.requestWithIdentifier(
                identifier = reminder.id,
                content = content,
                trigger = trigger,
            )
            center.addNotificationRequest(request, null)
        }
    }
}
```

> Interop note: if `compileKotlinIosSimulatorArm64` reports a slightly different
> generated symbol name (e.g. an argument label), adjust to what the compiler
> suggests — the API shape above is correct.

- [ ] **Step 3: Commit (compiles together with Task 3)**

```bash
git add libraries/platform/src/iosMain/kotlin/com/rentzy/platform/IosNotifier.kt \
        libraries/platform/src/iosMain/kotlin/com/rentzy/platform/Stubs.ios.kt
git commit -m "feat(platform): implement iOS Notifier via UNUserNotificationCenter"
```

---

## Task 3: Android `Notifier` safe no-op

**Files:**
- Modify: `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/Stubs.android.kt`

- [ ] **Step 1: Replace `AndroidNotifier` with a no-op (must NOT throw — the launch sync runs on Android too)**

Edit `Stubs.android.kt` so the notifier no longer throws:

```kotlin
package com.rentzy.platform

/**
 * Placeholder platform bridges. Real implementations (PdfDocument / OOXML export)
 * land during feature development.
 */

/**
 * No-op reminder sink for Android. The scheduling logic is shared in
 * `settings_impl.reminders.ReminderPlanner` (commonMain); to finish Android,
 * implement these three methods with WorkManager + NotificationManager and the
 * POST_NOTIFICATIONS runtime permission. Do NOT throw here — SyncRemindersUseCase
 * runs at app launch on Android, and throwing would crash startup.
 */
class AndroidNotifier : Notifier {
    override suspend fun authorizationStatus(): ReminderPermission = ReminderPermission.DENIED
    override suspend fun requestAuthorization(): ReminderPermission = ReminderPermission.DENIED
    override suspend fun sync(reminders: List<ScheduledReminder>) = Unit
}

class AndroidReportExporter : ReportExporter {
    override suspend fun exportXlsx(fileName: String, document: ReportDocument): String {
        throw NotImplementedError("ReportExporter is implemented during feature development")
    }

    override suspend fun exportPdf(fileName: String, document: ReportDocument): String {
        throw NotImplementedError("ReportExporter is implemented during feature development")
    }
}
```

- [ ] **Step 2: Compile the platform module for both targets**

Run: `./gradlew :libraries:platform:compileKotlinIosSimulatorArm64 :libraries:platform:compileDebugKotlinAndroid`
Expected: BUILD SUCCESSFUL. (Koin `PlatformModule.ios`/`.android` are unchanged — both notifiers still have no-arg constructors.)

- [ ] **Step 3: Commit**

```bash
git add libraries/platform/src/androidMain/kotlin/com/rentzy/platform/Stubs.android.kt
git commit -m "feat(platform): make AndroidNotifier a safe no-op with impl note"
```

---

## Task 4: DB query for expiring leases with names

**Files:**
- Create: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/ExpiringLeaseRow.kt`
- Modify: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/LeaseDao.kt`

- [ ] **Step 1: Create the row model**

```kotlin
package com.rentzy.database.dao

/** An active, expiring lease joined with tenant + unit labels, for reminders. */
data class ExpiringLeaseRow(
    val leaseId: Long,
    val tenantName: String,
    val unitLabel: String,
    val endDate: String,
)
```

- [ ] **Step 2: Add the query to `LeaseDao`**

Insert this function into the `LeaseDao` interface (place it just after `observeExpiringBefore`, keeping the existing `import` for `ExpiringLeaseRow` — same package, so no import needed):

```kotlin
    @Query(
        """
        SELECT l.id AS leaseId, t.name AS tenantName, u.label AS unitLabel, l.endDate AS endDate
        FROM leases l
        JOIN units u ON l.unitId = u.id
        JOIN tenants t ON l.tenantId = t.id
        WHERE l.status = 'ACTIVE' AND l.endDate IS NOT NULL AND l.endDate <= :until
        ORDER BY l.endDate ASC
        LIMIT :limit
        """,
    )
    suspend fun expiringWithTenantUnit(until: String, limit: Int): List<ExpiringLeaseRow>
```

- [ ] **Step 3: Compile the database module (Room KSP validates the query)**

Run: `./gradlew :libraries:database:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL (Room generates the query implementation; a SQL error would fail here).

- [ ] **Step 4: Commit**

```bash
git add libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/ExpiringLeaseRow.kt \
        libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/LeaseDao.kt
git commit -m "feat(database): query expiring leases with tenant + unit labels"
```

---

## Task 5: Extend `AppSettings` + `SettingsStore` with reminder prefs

**Files:**
- Modify: `libraries/localstorage/src/commonMain/kotlin/com/rentzy/localstorage/SettingsStore.kt`
- Modify: `features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/FakeAppSettings.kt`

- [ ] **Step 1: Add reminder members to the `AppSettings` interface**

In `SettingsStore.kt`, add these to the `AppSettings` interface body (after `onboardingCompleted` / its setter):

```kotlin
    val reminderOffsetDays: StateFlow<Int>
    val billReminderEnabled: StateFlow<Boolean>
    val leaseReminderEnabled: StateFlow<Boolean>

    fun setReminderOffsetDays(days: Int)
    fun setBillReminderEnabled(enabled: Boolean)
    fun setLeaseReminderEnabled(enabled: Boolean)
```

Add `import kotlinx.coroutines.flow.StateFlow` is already present. No new import needed.

- [ ] **Step 2: Implement the new members in `SettingsStore`**

`reminderOffsetDays`/`setReminderOffsetDays` already exist — add `override` to both. Then add the two new enabled flows + setters, and two new pref keys.

Change the existing declarations to:

```kotlin
    private val _reminderOffsetDays = MutableStateFlow(prefs.getInt(KEY_REMINDER_OFFSET, DEFAULT_REMINDER_OFFSET))
    override val reminderOffsetDays: StateFlow<Int> = _reminderOffsetDays.asStateFlow()

    private val _billReminderEnabled = MutableStateFlow(prefs.getBoolean(KEY_BILL_REMINDER, false))
    override val billReminderEnabled: StateFlow<Boolean> = _billReminderEnabled.asStateFlow()

    private val _leaseReminderEnabled = MutableStateFlow(prefs.getBoolean(KEY_LEASE_REMINDER, false))
    override val leaseReminderEnabled: StateFlow<Boolean> = _leaseReminderEnabled.asStateFlow()
```

Change `setReminderOffsetDays` to `override fun`, and add the two setters next to it:

```kotlin
    override fun setReminderOffsetDays(days: Int) {
        prefs.putInt(KEY_REMINDER_OFFSET, days)
        _reminderOffsetDays.value = days
    }

    override fun setBillReminderEnabled(enabled: Boolean) {
        prefs.putBoolean(KEY_BILL_REMINDER, enabled)
        _billReminderEnabled.value = enabled
    }

    override fun setLeaseReminderEnabled(enabled: Boolean) {
        prefs.putBoolean(KEY_LEASE_REMINDER, enabled)
        _leaseReminderEnabled.value = enabled
    }
```

In the `companion object`, add the two keys after `KEY_REMINDER_OFFSET`:

```kotlin
        const val KEY_BILL_REMINDER = "settings.bill_reminder_enabled"
        const val KEY_LEASE_REMINDER = "settings.lease_reminder_enabled"
```

- [ ] **Step 3: Update `FakeAppSettings` to implement the new members**

Add to `FakeAppSettings` (after the `_onboarded` block and before the setters), and add the corresponding setters:

```kotlin
    private val _reminderOffsetDays = MutableStateFlow(3)
    override val reminderOffsetDays: StateFlow<Int> = _reminderOffsetDays
    private val _billReminderEnabled = MutableStateFlow(false)
    override val billReminderEnabled: StateFlow<Boolean> = _billReminderEnabled
    private val _leaseReminderEnabled = MutableStateFlow(false)
    override val leaseReminderEnabled: StateFlow<Boolean> = _leaseReminderEnabled
```

And in the setters section:

```kotlin
    override fun setReminderOffsetDays(days: Int) { _reminderOffsetDays.value = days }
    override fun setBillReminderEnabled(enabled: Boolean) { _billReminderEnabled.value = enabled }
    override fun setLeaseReminderEnabled(enabled: Boolean) { _leaseReminderEnabled.value = enabled }
```

- [ ] **Step 4: Compile localstorage + settings test source**

Run: `./gradlew :libraries:localstorage:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add libraries/localstorage/src/commonMain/kotlin/com/rentzy/localstorage/SettingsStore.kt \
        features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/FakeAppSettings.kt
git commit -m "feat(settings): persist reminder enable flags + offset in AppSettings"
```

---

## Task 6: `ReminderStrings` (bilingual notification content)

**Files:**
- Create: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/ReminderStrings.kt`
- Test: `features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/reminders/ReminderStringsTest.kt`

- [ ] **Step 1: Write the failing test**

```kotlin
package com.rentzy.settings_impl.reminders

import com.rentzy.baseclass.domain.AppLanguage
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReminderStringsTest {
    @Test fun formats_short_date_in_indonesian() {
        val s = ReminderStrings(AppLanguage.ID)
        assertEquals("26 Agu 2026", s.shortDate(LocalDate(2026, 8, 26)))
    }

    @Test fun formats_short_date_in_english() {
        val s = ReminderStrings(AppLanguage.EN)
        assertEquals("26 Aug 2026", s.shortDate(LocalDate(2026, 8, 26)))
    }

    @Test fun bill_body_contains_tenant_unit_date_and_amount() {
        val s = ReminderStrings(AppLanguage.ID)
        val body = s.billBody("Budi", "Kamar 3", LocalDate(2026, 8, 26), "Rp 500.000")
        assertTrue(body.contains("Budi"))
        assertTrue(body.contains("Kamar 3"))
        assertTrue(body.contains("26 Agu 2026"))
        assertTrue(body.contains("Rp 500.000"))
    }

    @Test fun lease_body_contains_tenant_unit_and_date() {
        val s = ReminderStrings(AppLanguage.EN)
        val body = s.leaseBody("Sara", "Unit A", LocalDate(2026, 9, 1))
        assertTrue(body.contains("Sara"))
        assertTrue(body.contains("Unit A"))
        assertTrue(body.contains("1 Sep 2026"))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*ReminderStringsTest*"`
Expected: FAIL / compile error — `ReminderStrings` does not exist.

- [ ] **Step 3: Implement `ReminderStrings`**

```kotlin
package com.rentzy.settings_impl.reminders

import com.rentzy.baseclass.domain.AppLanguage
import kotlinx.datetime.LocalDate

/**
 * EN/ID content for reminder notifications. Kept separate from SettingsStrings
 * (which holds on-screen labels) because these strings are baked into scheduled
 * notifications. See ShellStrings for why Compose resources aren't used here.
 */
class ReminderStrings(private val lang: AppLanguage) {

    val billTitle get() = t("Bill due soon", "Tagihan segera jatuh tempo")
    val leaseTitle get() = t("Lease ending soon", "Kontrak segera berakhir")

    fun billBody(tenant: String, unit: String, dueDate: LocalDate, amount: String): String =
        t(
            "$tenant – $unit: $amount due ${shortDate(dueDate)}",
            "$tenant – $unit: $amount jatuh tempo ${shortDate(dueDate)}",
        )

    fun leaseBody(tenant: String, unit: String, endDate: LocalDate): String =
        t(
            "$tenant – $unit: lease ends ${shortDate(endDate)}",
            "$tenant – $unit: kontrak berakhir ${shortDate(endDate)}",
        )

    /** e.g. "26 Aug 2026" / "26 Agu 2026". Month 1..12 → 0-based index. */
    fun shortDate(date: LocalDate): String {
        val months = if (lang == AppLanguage.ID) MONTHS_ID else MONTHS_EN
        return "${date.dayOfMonth} ${months[date.monthNumber - 1]} ${date.year}"
    }

    private fun t(en: String, id: String) = if (lang == AppLanguage.ID) id else en

    private companion object {
        val MONTHS_EN = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val MONTHS_ID = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    }
}
```

> Note: `LocalDate.monthNumber` and `LocalDate.dayOfMonth` are kotlinx-datetime 0.7.1 properties.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*ReminderStringsTest*"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/ReminderStrings.kt \
        features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/reminders/ReminderStringsTest.kt
git commit -m "feat(reminders): bilingual notification content strings"
```

---

## Task 7: `ReminderPlanner` (pure logic)

**Files:**
- Create: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/ReminderPlanner.kt`
- Test: `features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/reminders/ReminderPlannerTest.kt`

**Prerequisite:** settings-impl must depend on `:libraries:platform` (for `ScheduledReminder`). Add it now.

- [ ] **Step 1: Add the platform dependency to settings-impl**

In `features/settings/settings-impl/build.gradle.kts`, add to the `commonMain` dependencies block (next to the other `project(...)` lines):

```kotlin
            implementation(project(":libraries:platform"))
```

- [ ] **Step 2: Write the failing test**

```kotlin
package com.rentzy.settings_impl.reminders

import com.rentzy.baseclass.domain.AppLanguage
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReminderPlannerTest {

    private val zone = TimeZone.UTC
    // "now" = 2026-08-01 00:00 UTC
    private val now = LocalDate(2026, 8, 1).atTime(0, 0).toInstant(zone)

    private fun config(
        billEnabled: Boolean = true,
        billOffsetDays: Int = 3,
        leaseEnabled: Boolean = true,
    ) = ReminderPlanner.Config(
        billEnabled = billEnabled,
        billOffsetDays = billOffsetDays,
        leaseEnabled = leaseEnabled,
        currencyCode = "IDR",
        strings = ReminderStrings(AppLanguage.EN),
    )

    private fun bill(id: Long, due: LocalDate) =
        ReminderPlanner.BillInput(id, 500_000.0, due, "Budi", "Kamar 3")

    private fun lease(id: Long, end: LocalDate) =
        ReminderPlanner.LeaseInput(id, end, "Sara", "Unit A")

    @Test fun schedules_bill_offset_days_before_due_at_9am() {
        val out = ReminderPlanner.plan(now, zone, config(), listOf(bill(42, LocalDate(2026, 8, 20))), emptyList())
        assertEquals(1, out.size)
        assertEquals("bill-42", out[0].id)
        // fire = 2026-08-17 09:00 UTC
        val expected = LocalDate(2026, 8, 17).atTime(9, 0).toInstant(zone).epochSeconds
        assertEquals(expected, out[0].atEpochSeconds)
    }

    @Test fun schedules_lease_30_days_before_end() {
        val out = ReminderPlanner.plan(now, zone, config(), emptyList(), listOf(lease(7, LocalDate(2026, 9, 30))))
        assertEquals(1, out.size)
        assertEquals("lease-7", out[0].id)
        val expected = LocalDate(2026, 8, 31).atTime(9, 0).toInstant(zone).epochSeconds
        assertEquals(expected, out[0].atEpochSeconds)
    }

    @Test fun skips_reminders_whose_fire_time_already_passed() {
        // due 2026-08-02, offset 3 → fire 2026-07-30, before now
        val out = ReminderPlanner.plan(now, zone, config(), listOf(bill(1, LocalDate(2026, 8, 2))), emptyList())
        assertTrue(out.isEmpty())
    }

    @Test fun skips_reminders_beyond_the_90_day_horizon() {
        // due 2026-12-01, offset 3 → fire 2026-11-28, > now+90d (2026-10-30)
        val out = ReminderPlanner.plan(now, zone, config(), listOf(bill(1, LocalDate(2026, 12, 1))), emptyList())
        assertTrue(out.isEmpty())
    }

    @Test fun omits_bills_when_bill_reminders_disabled() {
        val out = ReminderPlanner.plan(now, zone, config(billEnabled = false), listOf(bill(1, LocalDate(2026, 8, 20))), emptyList())
        assertTrue(out.isEmpty())
    }

    @Test fun omits_leases_when_lease_reminders_disabled() {
        val out = ReminderPlanner.plan(now, zone, config(leaseEnabled = false), emptyList(), listOf(lease(1, LocalDate(2026, 8, 20))))
        assertTrue(out.isEmpty())
    }

    @Test fun caps_total_at_max_pending_keeping_earliest() {
        val bills = (1..80L).map { bill(it, LocalDate(2026, 8, 10).plusDays(it.toInt())) }
        val out = ReminderPlanner.plan(now, zone, config(), bills, emptyList())
        assertEquals(ReminderPlanner.MAX_PENDING, out.size)
        // sorted ascending by fire time
        assertTrue(out.zipWithNext().all { (a, b) -> a.atEpochSeconds <= b.atEpochSeconds })
    }

    private fun LocalDate.plusDays(d: Int) =
        plus(d, kotlinx.datetime.DateTimeUnit.DAY)
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*ReminderPlannerTest*"`
Expected: FAIL / compile error — `ReminderPlanner` does not exist.

- [ ] **Step 4: Implement `ReminderPlanner`**

```kotlin
package com.rentzy.settings_impl.reminders

import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.platform.ScheduledReminder
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Pure decision logic: given bills, leases and reminder settings, computes the
 * exact set of notifications that should exist. Shared across platforms — Android
 * will reuse this verbatim once its Notifier is implemented.
 */
object ReminderPlanner {

    const val LEASE_OFFSET_DAYS = 30
    const val FIRE_HORIZON_DAYS = 90
    const val MAX_PENDING = 60
    private const val FIRE_HOUR = 9
    private const val FIRE_MINUTE = 0

    data class BillInput(
        val billId: Long,
        val amount: Double,
        val dueDate: LocalDate,
        val tenantName: String,
        val unitLabel: String,
    )

    data class LeaseInput(
        val leaseId: Long,
        val endDate: LocalDate,
        val tenantName: String,
        val unitLabel: String,
    )

    data class Config(
        val billEnabled: Boolean,
        val billOffsetDays: Int,
        val leaseEnabled: Boolean,
        val currencyCode: String,
        val strings: ReminderStrings,
    )

    fun plan(
        now: Instant,
        zone: TimeZone,
        config: Config,
        bills: List<BillInput>,
        leases: List<LeaseInput>,
    ): List<ScheduledReminder> {
        val today = now.toLocalDateTime(zone).date
        val horizonDate = today.plus(FIRE_HORIZON_DAYS, DateTimeUnit.DAY)
        val out = mutableListOf<ScheduledReminder>()

        if (config.billEnabled) {
            for (b in bills) {
                val fireDate = b.dueDate.minus(config.billOffsetDays, DateTimeUnit.DAY)
                if (fireDate > horizonDate) continue
                val fireAt = fireDate.atTime(FIRE_HOUR, FIRE_MINUTE).toInstant(zone)
                if (fireAt <= now) continue
                out += ScheduledReminder(
                    id = "bill-${b.billId}",
                    title = config.strings.billTitle,
                    body = config.strings.billBody(
                        b.tenantName, b.unitLabel, b.dueDate, formatCurrency(b.amount, config.currencyCode),
                    ),
                    atEpochSeconds = fireAt.epochSeconds,
                )
            }
        }

        if (config.leaseEnabled) {
            for (l in leases) {
                val fireDate = l.endDate.minus(LEASE_OFFSET_DAYS, DateTimeUnit.DAY)
                if (fireDate > horizonDate) continue
                val fireAt = fireDate.atTime(FIRE_HOUR, FIRE_MINUTE).toInstant(zone)
                if (fireAt <= now) continue
                out += ScheduledReminder(
                    id = "lease-${l.leaseId}",
                    title = config.strings.leaseTitle,
                    body = config.strings.leaseBody(l.tenantName, l.unitLabel, l.endDate),
                    atEpochSeconds = fireAt.epochSeconds,
                )
            }
        }

        return out.sortedBy { it.atEpochSeconds }.take(MAX_PENDING)
    }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*ReminderPlannerTest*"`
Expected: PASS (all 7 tests).

- [ ] **Step 6: Commit**

```bash
git add features/settings/settings-impl/build.gradle.kts \
        features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/ReminderPlanner.kt \
        features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/reminders/ReminderPlannerTest.kt
git commit -m "feat(reminders): pure ReminderPlanner with offset/horizon/cap logic"
```

---

## Task 8: `ReminderDataSource` + `SyncRemindersUseCase`

**Files:**
- Create: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/ReminderDataSource.kt`
- Create: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/SyncRemindersUseCase.kt`
- Test: `features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/reminders/SyncRemindersUseCaseTest.kt`

- [ ] **Step 1: Create `ReminderDataSource` (narrow reader + DAO adapter)**

```kotlin
package com.rentzy.settings_impl.reminders

import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.LeaseDao
import kotlinx.datetime.LocalDate

/** Narrow DB reader for the reminder sync, so it can be faked in tests. */
interface ReminderDataSource {
    suspend fun upcomingBills(untilIsoDate: String, limit: Int): List<ReminderPlanner.BillInput>
    suspend fun expiringLeases(untilIsoDate: String, limit: Int): List<ReminderPlanner.LeaseInput>
}

/** Room-backed [ReminderDataSource]. */
class DaoReminderDataSource(
    private val billDao: BillDao,
    private val leaseDao: LeaseDao,
) : ReminderDataSource {

    override suspend fun upcomingBills(untilIsoDate: String, limit: Int): List<ReminderPlanner.BillInput> =
        billDao.upcomingWithTenantUnit(untilIsoDate, limit).map { row ->
            ReminderPlanner.BillInput(
                billId = row.billId,
                amount = row.amount,
                dueDate = LocalDate.parse(row.dueDate),
                tenantName = row.tenantName,
                unitLabel = row.unitLabel,
            )
        }

    override suspend fun expiringLeases(untilIsoDate: String, limit: Int): List<ReminderPlanner.LeaseInput> =
        leaseDao.expiringWithTenantUnit(untilIsoDate, limit).map { row ->
            ReminderPlanner.LeaseInput(
                leaseId = row.leaseId,
                endDate = LocalDate.parse(row.endDate),
                tenantName = row.tenantName,
                unitLabel = row.unitLabel,
            )
        }
}
```

- [ ] **Step 2: Write the failing test for `SyncRemindersUseCase`**

```kotlin
package com.rentzy.settings_impl.reminders

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReminderPermission
import com.rentzy.platform.ScheduledReminder
import com.rentzy.settings_impl.FakeAppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class SyncRemindersUseCaseTest {

    private val dispatchers = object : CoroutineDispatchers {
        override val main = Dispatchers.Unconfined; override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined; override val unconfined = Dispatchers.Unconfined
    }

    private val fixedNow = LocalDate(2026, 8, 1).atTime(0, 0).toInstant(TimeZone.currentSystemDefault())
    private val clock = object : Clock { override fun now(): Instant = fixedNow }

    private class FakeNotifier(var status: ReminderPermission) : Notifier {
        var synced: List<ScheduledReminder>? = null
        var syncCount = 0
        override suspend fun authorizationStatus() = status
        override suspend fun requestAuthorization() = status
        override suspend fun sync(reminders: List<ScheduledReminder>) { synced = reminders; syncCount++ }
    }

    private class FakeDataSource(
        val bills: List<ReminderPlanner.BillInput> = emptyList(),
        val leases: List<ReminderPlanner.LeaseInput> = emptyList(),
    ) : ReminderDataSource {
        override suspend fun upcomingBills(untilIsoDate: String, limit: Int) = bills
        override suspend fun expiringLeases(untilIsoDate: String, limit: Int) = leases
    }

    private fun useCase(
        settings: FakeAppSettings,
        notifier: FakeNotifier,
        data: FakeDataSource = FakeDataSource(),
    ) = SyncRemindersUseCase(settings, data, notifier, dispatchers, clock)

    @Test fun clears_all_when_no_type_enabled() = runTest {
        val notifier = FakeNotifier(ReminderPermission.GRANTED)
        val settings = FakeAppSettings() // both toggles default false
        useCase(settings, notifier).invoke()
        assertEquals(emptyList(), notifier.synced)
    }

    @Test fun clears_all_when_permission_not_granted() = runTest {
        val notifier = FakeNotifier(ReminderPermission.DENIED)
        val settings = FakeAppSettings().apply { setBillReminderEnabled(true) }
        val data = FakeDataSource(bills = listOf(ReminderPlanner.BillInput(1, 100.0, LocalDate(2026, 8, 20), "B", "U")))
        useCase(settings, notifier, data).invoke()
        assertEquals(emptyList(), notifier.synced)
    }

    @Test fun schedules_enabled_reminders_when_granted() = runTest {
        val notifier = FakeNotifier(ReminderPermission.GRANTED)
        val settings = FakeAppSettings().apply { setBillReminderEnabled(true) }
        val data = FakeDataSource(bills = listOf(ReminderPlanner.BillInput(42, 100.0, LocalDate(2026, 8, 20), "B", "U")))
        useCase(settings, notifier, data).invoke()
        assertEquals(1, notifier.synced?.size)
        assertEquals("bill-42", notifier.synced!![0].id)
    }

    @Test fun ignores_disabled_type_data() = runTest {
        val notifier = FakeNotifier(ReminderPermission.GRANTED)
        val settings = FakeAppSettings().apply { setBillReminderEnabled(true) } // lease OFF
        val data = FakeDataSource(
            bills = listOf(ReminderPlanner.BillInput(42, 100.0, LocalDate(2026, 8, 20), "B", "U")),
            leases = listOf(ReminderPlanner.LeaseInput(7, LocalDate(2026, 9, 30), "S", "A")),
        )
        useCase(settings, notifier, data).invoke()
        assertTrue(notifier.synced!!.all { it.id.startsWith("bill-") })
    }
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*SyncRemindersUseCaseTest*"`
Expected: FAIL / compile error — `SyncRemindersUseCase` does not exist.

- [ ] **Step 4: Implement `SyncRemindersUseCase`**

```kotlin
package com.rentzy.settings_impl.reminders

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.localstorage.AppSettings
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReminderPermission
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Recomputes the full reminder set from current settings + DB and reconciles the
 * platform notifications. Runs at app launch and on every reminder settings change.
 * Off the main thread (guardrail #6). [clock] is injectable for tests.
 */
class SyncRemindersUseCase(
    private val settings: AppSettings,
    private val dataSource: ReminderDataSource,
    private val notifier: Notifier,
    private val dispatchers: CoroutineDispatchers,
    private val clock: Clock = Clock.System,
) : NoParamUseCase<Unit>() {

    override suspend fun execute(): Unit = withContext(dispatchers.io) {
        val billEnabled = settings.billReminderEnabled.value
        val leaseEnabled = settings.leaseReminderEnabled.value

        if (!billEnabled && !leaseEnabled) {
            notifier.sync(emptyList())
            return@withContext
        }
        if (notifier.authorizationStatus() != ReminderPermission.GRANTED) {
            notifier.sync(emptyList())
            return@withContext
        }

        val zone = TimeZone.currentSystemDefault()
        val now = clock.now()
        val today = now.toLocalDateTime(zone).date
        val offset = settings.reminderOffsetDays.value

        val bills = if (billEnabled) {
            val until = today.plus(ReminderPlanner.FIRE_HORIZON_DAYS + offset, DateTimeUnit.DAY).toString()
            dataSource.upcomingBills(until, ReminderPlanner.MAX_PENDING)
        } else {
            emptyList()
        }

        val leases = if (leaseEnabled) {
            val until = today.plus(
                ReminderPlanner.FIRE_HORIZON_DAYS + ReminderPlanner.LEASE_OFFSET_DAYS, DateTimeUnit.DAY,
            ).toString()
            dataSource.expiringLeases(until, ReminderPlanner.MAX_PENDING)
        } else {
            emptyList()
        }

        val config = ReminderPlanner.Config(
            billEnabled = billEnabled,
            billOffsetDays = offset,
            leaseEnabled = leaseEnabled,
            currencyCode = settings.currencyCode.value,
            strings = ReminderStrings(settings.language.value),
        )
        notifier.sync(ReminderPlanner.plan(now, zone, config, bills, leases))
    }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*SyncRemindersUseCaseTest*"`
Expected: PASS (all 4 tests).

- [ ] **Step 6: Commit**

```bash
git add features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/ReminderDataSource.kt \
        features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/reminders/SyncRemindersUseCase.kt \
        features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/reminders/SyncRemindersUseCaseTest.kt
git commit -m "feat(reminders): SyncRemindersUseCase reconciles notifications from DB"
```

---

## Task 9: `SettingsState` + `SettingsViewModel` toggle/permission/offset logic

**Files:**
- Modify: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsState.kt`
- Modify: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsViewModel.kt`
- Test: `features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/presentation/SettingsReminderViewModelTest.kt`

- [ ] **Step 1: Extend `SettingsState`**

Replace `SettingsState.kt` with:

```kotlin
package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage

data class SettingsState(
    val language: AppLanguage = AppLanguage.ID,
    val currencyCode: String = "IDR",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val busy: Boolean = false,          // sample-data seed/clear in progress
    val profileSaved: Boolean = false,  // one-shot confirmation flag
    val billReminderEnabled: Boolean = false,
    val leaseReminderEnabled: Boolean = false,
    val reminderOffsetDays: Int = 3,
    val permissionDenied: Boolean = false, // show "enable in iOS Settings" hint
)
```

- [ ] **Step 2: Write the failing test**

```kotlin
package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReminderPermission
import com.rentzy.platform.ScheduledReminder
import com.rentzy.settings_impl.FakeAppSettings
import com.rentzy.settings_impl.reminders.FakeReminderDataSource
import com.rentzy.settings_impl.reminders.SyncRemindersUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsReminderViewModelTest {
    // The ViewModel's toggle flow uses viewModelScope.launch (Dispatchers.Main).
    // Route Main to an eager test dispatcher so those coroutines run synchronously
    // and assertions can read the resulting state immediately.
    @BeforeTest fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    private val dispatchers = object : CoroutineDispatchers {
        override val main = Dispatchers.Unconfined; override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined; override val unconfined = Dispatchers.Unconfined
    }

    private class FakeNotifier(var status: ReminderPermission) : Notifier {
        var requested = false
        override suspend fun authorizationStatus() = status
        override suspend fun requestAuthorization(): ReminderPermission { requested = true; return status }
        override suspend fun sync(reminders: List<ScheduledReminder>) = Unit
    }

    private fun vm(settings: FakeAppSettings, notifier: FakeNotifier): SettingsViewModel {
        val sync = SyncRemindersUseCase(settings, FakeReminderDataSource(), notifier, dispatchers)
        return SettingsViewModel(settings, dispatchers, seeder = null, notifier = notifier, syncReminders = sync)
    }

    @Test fun enabling_bill_reminder_with_permission_persists_and_updates_state() {
        val settings = FakeAppSettings()
        val notifier = FakeNotifier(ReminderPermission.GRANTED)
        val vm = vm(settings, notifier)
        vm.onToggleBillReminder(true)
        assertTrue(settings.billReminderEnabled.value)
        assertTrue(vm.state.value.billReminderEnabled)
        assertFalse(vm.state.value.permissionDenied)
    }

    @Test fun enabling_when_not_determined_requests_permission() {
        val settings = FakeAppSettings()
        val notifier = FakeNotifier(ReminderPermission.NOT_DETERMINED)
        val vm = vm(settings, notifier)
        vm.onToggleBillReminder(true)
        assertTrue(notifier.requested)
    }

    @Test fun enabling_when_denied_keeps_off_and_flags_hint() {
        val settings = FakeAppSettings()
        val notifier = FakeNotifier(ReminderPermission.DENIED)
        val vm = vm(settings, notifier)
        vm.onToggleBillReminder(true)
        assertFalse(settings.billReminderEnabled.value)
        assertFalse(vm.state.value.billReminderEnabled)
        assertTrue(vm.state.value.permissionDenied)
    }

    @Test fun disabling_reminder_persists_without_permission_check() {
        val settings = FakeAppSettings().apply { setLeaseReminderEnabled(true) }
        val notifier = FakeNotifier(ReminderPermission.DENIED)
        val vm = vm(settings, notifier)
        vm.onToggleLeaseReminder(false)
        assertFalse(settings.leaseReminderEnabled.value)
        assertFalse(vm.state.value.leaseReminderEnabled)
    }

    @Test fun selecting_offset_persists() {
        val settings = FakeAppSettings()
        val notifier = FakeNotifier(ReminderPermission.GRANTED)
        val vm = vm(settings, notifier)
        vm.selectReminderOffset(5)
        assertEquals(5, settings.reminderOffsetDays.value)
        assertEquals(5, vm.state.value.reminderOffsetDays)
    }
}
```

Also create the shared test fake `FakeReminderDataSource` (used here and reusable):

`features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/reminders/FakeReminderDataSource.kt`

```kotlin
package com.rentzy.settings_impl.reminders

class FakeReminderDataSource(
    private val bills: List<ReminderPlanner.BillInput> = emptyList(),
    private val leases: List<ReminderPlanner.LeaseInput> = emptyList(),
) : ReminderDataSource {
    override suspend fun upcomingBills(untilIsoDate: String, limit: Int) = bills
    override suspend fun expiringLeases(untilIsoDate: String, limit: Int) = leases
}
```

> If Task 8's test defined a private `FakeDataSource`, leave it; this public
> `FakeReminderDataSource` is the shared one for ViewModel tests.

- [ ] **Step 3: Run test to verify it fails**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*SettingsReminderViewModelTest*"`
Expected: FAIL / compile error — new ViewModel members/params don't exist.

- [ ] **Step 4: Update `SettingsViewModel`**

Add imports at the top:

```kotlin
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReminderPermission
import com.rentzy.settings_impl.reminders.SyncRemindersUseCase
```

Change the constructor to add two optional params (keeps existing 2-/3-arg call sites and tests working):

```kotlin
class SettingsViewModel(
    private val settings: AppSettings,
    private val dispatchers: CoroutineDispatchers,
    private val seeder: SampleDataSeeder? = null,
    private val notifier: Notifier? = null,
    private val syncReminders: SyncRemindersUseCase? = null,
) : BaseViewModel<SettingsState>(
    SettingsState(
        language = settings.language.value,
        currencyCode = settings.currencyCode.value,
        ownerName = settings.ownerName.value,
        ownerPhone = settings.ownerPhone.value,
        billReminderEnabled = settings.billReminderEnabled.value,
        leaseReminderEnabled = settings.leaseReminderEnabled.value,
        reminderOffsetDays = settings.reminderOffsetDays.value,
    ),
) {
```

Add these methods (e.g. after `selectCurrency`):

```kotlin
    fun onToggleBillReminder(enabled: Boolean) = toggleReminder(enabled, isBill = true)

    fun onToggleLeaseReminder(enabled: Boolean) = toggleReminder(enabled, isBill = false)

    fun selectReminderOffset(days: Int) {
        settings.setReminderOffsetDays(days)
        setState { copy(reminderOffsetDays = days) }
        resync()
    }

    fun dismissPermissionHint() = setState { copy(permissionDenied = false) }

    private fun toggleReminder(enabled: Boolean, isBill: Boolean) {
        if (!enabled) {
            persistEnabled(isBill, false)
            setState { if (isBill) copy(billReminderEnabled = false) else copy(leaseReminderEnabled = false) }
            resync()
            return
        }
        val n = notifier ?: return
        viewModelScope.launch {
            val status = n.authorizationStatus()
            val granted = when (status) {
                ReminderPermission.GRANTED -> true
                ReminderPermission.NOT_DETERMINED -> n.requestAuthorization() == ReminderPermission.GRANTED
                ReminderPermission.DENIED -> false
            }
            if (!granted) {
                setState { copy(permissionDenied = true) }
                return@launch
            }
            persistEnabled(isBill, true)
            setState {
                if (isBill) copy(billReminderEnabled = true, permissionDenied = false)
                else copy(leaseReminderEnabled = true, permissionDenied = false)
            }
            resync()
        }
    }

    private fun persistEnabled(isBill: Boolean, enabled: Boolean) {
        if (isBill) settings.setBillReminderEnabled(enabled) else settings.setLeaseReminderEnabled(enabled)
    }

    private fun resync() {
        val s = syncReminders ?: return
        viewModelScope.launch { s() }
    }
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*SettingsReminderViewModelTest*"`
Expected: PASS (all 5 tests). Also run the existing `SettingsViewModelTest` to confirm no regression:
`./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*SettingsViewModelTest*"` → PASS.

- [ ] **Step 6: Commit**

```bash
git add features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsState.kt \
        features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsViewModel.kt \
        features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/presentation/SettingsReminderViewModelTest.kt \
        features/settings/settings-impl/src/commonTest/kotlin/com/rentzy/settings_impl/reminders/FakeReminderDataSource.kt
git commit -m "feat(settings): reminder toggle + offset + permission logic in ViewModel"
```

---

## Task 10: Settings UI — live toggles, offset picker, permission hint

**Files:**
- Modify: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsStrings.kt`
- Modify: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsScreen.kt`

- [ ] **Step 1: Add/replace strings in `SettingsStrings`**

Replace the reminder-related strings and add new ones. In `SettingsStrings.kt`, remove `remindersComingSoon` and add:

```kotlin
    val remindersHint get() = t(
        "Get a heads-up before bills are due and leases end.",
        "Dapat peringatan sebelum tagihan jatuh tempo dan kontrak berakhir.",
    )
    val billDueReminderDetail get() = t("Before the due date", "Sebelum jatuh tempo")
    val leaseEndDetail2 get() = t("30 days before it ends", "30 hari sebelum berakhir")
    val reminderOffsetRow get() = t("Remind me", "Ingatkan saya")
    fun reminderOffsetValue(days: Int) = t("$days days before", "$days hari sebelum")
    val permissionDeniedHint get() = t(
        "Notifications are off. Enable them for Rentzy in iOS Settings.",
        "Notifikasi mati. Aktifkan untuk Rentzy di Pengaturan iOS.",
    )
```

Keep the existing `billDueReminder` and `leaseEndReminder` labels. Remove the now-unused `billDueDetail`/`leaseEndDetail` only if the compiler flags them as unused is not required — leave them; they are harmless. (The screen will use the new detail strings.)

- [ ] **Step 2: Rewrite the reminders `Section` and `ReminderRow` in `SettingsScreen.kt`**

Add imports at the top of `SettingsScreen.kt`:

```kotlin
import androidx.compose.material3.Switch
```

Replace the reminders `Section { ... }` block (currently lines ~75–79) with:

```kotlin
            Section(s.remindersSection) {
                Text(s.remindersHint, style = MaterialTheme.typography.bodySmall, color = RentzyTheme.tokens.mutedText, modifier = Modifier.padding(4.dp))
                ReminderToggleRow(
                    title = s.billDueReminder,
                    detail = s.billDueReminderDetail,
                    checked = state.billReminderEnabled,
                    onCheckedChange = viewModel::onToggleBillReminder,
                )
                if (state.billReminderEnabled) {
                    Divider()
                    NavRow(s.reminderOffsetRow, s.reminderOffsetValue(state.reminderOffsetDays)) { showOffsetPicker = true }
                }
                Divider()
                ReminderToggleRow(
                    title = s.leaseEndReminder,
                    detail = s.leaseEndDetail2,
                    checked = state.leaseReminderEnabled,
                    onCheckedChange = viewModel::onToggleLeaseReminder,
                )
                if (state.permissionDenied) {
                    Text(s.permissionDeniedHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(4.dp))
                }
            }
```

Add the `showOffsetPicker` state near the other `remember { mutableStateOf(...) }` declarations (after `showProfileDialog`):

```kotlin
    var showOffsetPicker by remember { mutableStateOf(false) }
```

Replace the old `ReminderRow` composable with a toggle version:

```kotlin
@Composable
private fun ReminderToggleRow(
    title: String,
    detail: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = RentzyTheme.tokens.mutedText)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = RentzyTheme.tokens.faintText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
```

Add the offset picker dialog near the other dialogs (after the `showProfileDialog` block), reusing the existing private `PickerDialog`:

```kotlin
    if (showOffsetPicker) {
        PickerDialog(
            title = s.reminderOffsetRow,
            options = listOf(1, 2, 3, 5, 7).map { s.reminderOffsetValue(it) to it },
            onDismiss = { showOffsetPicker = false },
            onPick = { viewModel.selectReminderOffset(it); showOffsetPicker = false },
        )
    }
```

> If the compiler flags a leftover unused import (e.g. `clip`, `RentzyTheme.tokens.pillShape`, `hairline` no longer used by the removed pill), remove those specific unused imports.

- [ ] **Step 3: Compile the settings module for both targets**

Run: `./gradlew :features:settings:settings-impl:compileKotlinIosSimulatorArm64 :features:settings:settings-impl:compileDebugKotlinAndroid`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsStrings.kt \
        features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsScreen.kt
git commit -m "feat(settings): live reminder toggles, offset picker, permission hint"
```

---

## Task 11: Koin wiring for the reminder graph

**Files:**
- Modify: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/di/SettingsModule.kt`

- [ ] **Step 1: Register the data source, use case, and updated ViewModel**

Replace `SettingsModule.kt` with:

```kotlin
package com.rentzy.settings_impl.di

import com.rentzy.settings_impl.domain.CreateFirstProperty
import com.rentzy.settings_impl.domain.DefaultCreateFirstProperty
import com.rentzy.settings_impl.presentation.OnboardingViewModel
import com.rentzy.settings_impl.presentation.SettingsViewModel
import com.rentzy.settings_impl.reminders.DaoReminderDataSource
import com.rentzy.settings_impl.reminders.ReminderDataSource
import com.rentzy.settings_impl.reminders.SyncRemindersUseCase
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val settingsModule: Module = module {
    single<CreateFirstProperty> { DefaultCreateFirstProperty(get()) }
    single<ReminderDataSource> { DaoReminderDataSource(get(), get()) }
    single { SyncRemindersUseCase(get(), get(), get(), get()) }
    viewModel { OnboardingViewModel(get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get(), get()) }
}
```

> Koin resolves `SyncRemindersUseCase(get(), get(), get(), get())` as
> `(AppSettings, ReminderDataSource, Notifier, CoroutineDispatchers)` — the 5th
> param `clock` uses its default. `SettingsViewModel(get() ×5)` =
> `(AppSettings, CoroutineDispatchers, SampleDataSeeder, Notifier, SyncRemindersUseCase)`.
> `CoroutineDispatchers`, `Notifier`, and `SampleDataSeeder` singletons already
> exist in the graph (baseclass/platform/database modules).

- [ ] **Step 2: Verify `CoroutineDispatchers` is in the Koin graph**

Run: `grep -rn "CoroutineDispatchers\|DefaultCoroutineDispatchers" app/shared/src libraries/baseclass/src --include=*.kt | grep -i "single\|module"`
Expected: a `single { DefaultCoroutineDispatchers() } bind CoroutineDispatchers` (or equivalent) exists. If NOT found, add to `settingsModule`: `single<com.rentzy.baseclass.coroutine.CoroutineDispatchers> { com.rentzy.baseclass.coroutine.DefaultCoroutineDispatchers() }` — but only if it is truly absent (SettingsViewModel already injects it today, so it is expected to exist).

- [ ] **Step 3: Commit**

```bash
git add features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/di/SettingsModule.kt
git commit -m "feat(settings): wire reminder data source + sync use case into Koin"
```

---

## Task 12: Run the sync at app launch

**Files:**
- Modify: `app/shared/src/commonMain/kotlin/com/rentzy/shared/ui/RentzyApp.kt`

- [ ] **Step 1: Inject and invoke `SyncRemindersUseCase` in `RentzyRoot`**

Add the import:

```kotlin
import com.rentzy.settings_impl.reminders.SyncRemindersUseCase
```

Add the parameter to `RentzyRoot` (next to `refreshBills`):

```kotlin
    syncReminders: SyncRemindersUseCase = koinInject(),
```

Update the existing `LaunchedEffect` to also run the sync after refreshing bills:

```kotlin
    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) {
            runCatching { refreshBills() }
            runCatching { syncReminders() }
        }
    }
```

- [ ] **Step 2: Compile app:shared for both targets**

Run: `./gradlew :app:shared:compileKotlinIosSimulatorArm64 :app:shared:compileDebugKotlinAndroid`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add app/shared/src/commonMain/kotlin/com/rentzy/shared/ui/RentzyApp.kt
git commit -m "feat(app): sync reminders at launch alongside bill refresh"
```

---

## Task 13: Full verification

- [ ] **Step 1: Run the whole unit-test suite (host/JVM)**

Run: `./gradlew test`
Expected: BUILD SUCCESSFUL — all existing + new tests pass.

- [ ] **Step 2: Run the settings module iOS tests explicitly**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test`
Expected: BUILD SUCCESSFUL — `ReminderStringsTest`, `ReminderPlannerTest`, `SyncRemindersUseCaseTest`, `SettingsReminderViewModelTest`, `SettingsViewModelTest` all pass.

- [ ] **Step 3: Build the Android debug APK (proves the no-op Android path compiles + links)**

Run: `./gradlew :app:androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Build the iOS framework**

Run: `./gradlew :app:shared:linkDebugFrameworkIosSimulatorArm64`
Expected: BUILD SUCCESSFUL (this links the `UNUserNotificationCenter` interop in `IosNotifier`).

- [ ] **Step 5: Manual smoke test in the iOS Simulator (via the iOS Simulator tooling)**

1. Run the app; open **Lainnya (More)**.
2. Toggle **Tagihan jatuh tempo** on → the iOS permission prompt appears → Allow.
3. Confirm the offset row appears; change it to "5 hari sebelum".
4. Toggle **Kontrak berakhir** on (no second prompt — already authorized).
5. Seed sample data if needed (Sample data section) and relaunch; confirm no crash (launch sync runs).
6. Deny the prompt on a fresh install to confirm the toggle reverts and the hint shows.

Expected: toggles persist across relaunch, no crash, permission hint appears only on denial.

- [ ] **Step 6: Final confirmation commit (if any lint/import cleanups were needed)**

```bash
git add -A
git commit -m "chore(reminders): cleanup after verification" || echo "nothing to commit"
```

---

## Notes for the implementer

- **kotlinx-datetime 0.7.1:** use `import kotlin.time.Clock` / `import kotlin.time.Instant`, and `import kotlinx.datetime.*` for `LocalDate`, `TimeZone`, `DateTimeUnit`, `atTime`, `toInstant`, `toLocalDateTime`, `plus`, `minus`. `Instant.epochSeconds` is a `Long`.
- **Config cache is disabled** in this project — Gradle commands run without it; that's expected.
- **iOS interop:** the exact generated Kotlin/Native symbol names for `UNUserNotificationCenter` can vary slightly by Kotlin version. If `linkDebugFrameworkIosSimulatorArm64` or the iOS compile fails on a symbol, follow the compiler's suggested name; the call shapes in Task 2 are correct.
- **Do not** change `libs.versions.toml`, root `build.gradle.kts`, `settings.gradle.kts`, or add plugins (guardrails #3–#5). This plan adds only an intra-project module dependency in `settings-impl/build.gradle.kts`.
