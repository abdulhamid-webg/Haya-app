package com.example

import android.app.admin.DevicePolicyManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HayaDatabase
import com.example.data.local.ScheduledRestrictionEntity
import com.example.data.local.SelfProtectionEntity
import com.example.domain.model.DeviceOwnerStatus
import com.example.domain.model.FocusSessionMode
import com.example.domain.model.FocusSessionStatus
import com.example.integration.deviceowner.DeviceOwnerManager
import com.example.integration.enforcement.EnforcementEngine
import com.example.integration.enforcement.EnforcementScheduler
import com.example.integration.enforcement.ProtectedPackagesPolicy
import com.example.integration.enforcement.ScheduleEvaluator
import com.example.integration.permissions.UsageAccessManager
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase2EnforcementTest {

    private lateinit var context: Context
    private lateinit var database: HayaDatabase
    private lateinit var deviceOwnerManager: DeviceOwnerManager
    private lateinit var usageAccessManager: UsageAccessManager
    private lateinit var scheduler: EnforcementScheduler
    private lateinit var engine: EnforcementEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, HayaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        deviceOwnerManager = DeviceOwnerManager(context)
        usageAccessManager = UsageAccessManager(context)
        scheduler = EnforcementScheduler(context)
        engine = EnforcementEngine(
            context = context,
            database = database,
            deviceOwnerManager = deviceOwnerManager,
            usageAccessManager = usageAccessManager,
            scheduler = scheduler
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `device owner not configured reports clearly and blocks self protection`() = runTest {
        shadowOf(context.packageManager).setSystemFeature(
            android.content.pm.PackageManager.FEATURE_DEVICE_ADMIN,
            true
        )
        val state = deviceOwnerManager.refreshState()
        assertEquals(DeviceOwnerStatus.NOT_CONFIGURED, state.status)
        assertFalse(state.canSuspendPackages)

        val result = engine.setSelfUninstallProtection(true)
        assertTrue(result.isFailure)
    }

    @Test
    fun `device owner unavailable when feature missing`() {
        shadowOf(context.packageManager).setSystemFeature(
            android.content.pm.PackageManager.FEATURE_DEVICE_ADMIN,
            false
        )
        val state = deviceOwnerManager.refreshState()
        assertEquals(DeviceOwnerStatus.UNAVAILABLE, state.status)
        assertFalse(state.isDeviceOwnerActive)
    }

    @Test
    fun `device owner active supports uninstall protection enable and disable`() = runTest {
        enableShadowDeviceOwner()

        val state = deviceOwnerManager.refreshState()
        assertEquals(DeviceOwnerStatus.ACTIVE, state.status)

        val enableResult = engine.setSelfUninstallProtection(true)
        assertTrue(enableResult.isSuccess)
        assertTrue(enableResult.getOrThrow())
        assertTrue(deviceOwnerManager.refreshState().isUninstallBlocked)

        val disableResult = engine.setSelfUninstallProtection(false)
        assertTrue(disableResult.isSuccess)
        assertFalse(disableResult.getOrThrow())
        assertFalse(deviceOwnerManager.refreshState().isUninstallBlocked)
    }

    @Test
    fun `protected packages policy safeguards Haya, Shizuku, Settings, and emergency dialer`() {
        val (eligible, protectedList) = ProtectedPackagesPolicy.partitionEligible(
            context,
            listOf(
                "com.example.distraction",
                "com.android.settings",
                "com.android.emergency",
                "moe.shizuku.privileged.api",
                context.packageName
            )
        )
        assertEquals(listOf("com.example.distraction"), eligible)
        assertTrue(protectedList.contains("com.android.settings"))
        assertTrue(protectedList.contains("com.android.emergency"))
        assertTrue(protectedList.contains("moe.shizuku.privileged.api"))
        assertTrue(protectedList.contains(context.packageName))
    }

    @Test
    fun `focus mode starts and cancels normally`() = runTest {
        enableShadowDeviceOwner()
        val start = engine.startFocusSession(
            name = "Morning Deep Work",
            mode = FocusSessionMode.NORMAL,
            durationMinutes = 25,
            selectedApps = listOf("com.instagram.android" to "Instagram")
        )
        assertTrue(start.isSuccess)
        assertNotNull(database.focusSessionDao().getActiveSession())

        val cancel = engine.cancelActiveFocusSession()
        assertTrue(cancel.isSuccess)
        assertEquals(null, database.focusSessionDao().getActiveSession())
    }

    @Test
    fun `strict focus mode blocks casual cancellation until timer completes`() = runTest {
        enableShadowDeviceOwner()
        val start = engine.startFocusSession(
            name = "Strict Study",
            mode = FocusSessionMode.STRICT,
            durationMinutes = 45,
            selectedApps = listOf("com.zhiliaoapp.musically" to "TikTok")
        )
        assertTrue(start.isSuccess)

        val cancelAttempt = engine.cancelActiveFocusSession()
        assertTrue(cancelAttempt.isFailure)
        val active = database.focusSessionDao().getActiveSession()
        assertNotNull(active)
        assertTrue(active!!.strictLockActive)
    }

    @Test
    fun `reconcile expires finished focus session and restores self protection after reboot`() = runTest {
        enableShadowDeviceOwner()
        database.selfProtectionDao().upsert(
            SelfProtectionEntity(
                id = 1,
                desiredUninstallBlocked = true,
                verifiedUninstallBlocked = false
            )
        )
        val expiredSessionId = database.focusSessionDao().insertSession(
            com.example.data.local.FocusSessionEntity(
                name = "Expired Focus",
                mode = FocusSessionMode.STRICT.name,
                startTimeMillis = System.currentTimeMillis() - 3_600_000L,
                endTimeMillis = System.currentTimeMillis() - 60_000L,
                durationMinutes = 30,
                status = FocusSessionStatus.ACTIVE.name,
                strictLockActive = true
            )
        )

        engine.reconcile(triggerReason = "android.intent.action.BOOT_COMPLETED")

        assertEquals(null, database.focusSessionDao().getActiveSession())
        assertTrue(deviceOwnerManager.refreshState().isUninstallBlocked)
        assertTrue(expiredSessionId > 0L)
    }

    @Test
    fun `schedule evaluator handles same day and overnight windows accurately`() {
        val zone = ZoneId.of("UTC")
        val morningSchedule = ScheduledRestrictionEntity(
            title = "Study",
            startMinuteOfDay = 8 * 60,
            endMinuteOfDay = 12 * 60,
            daysOfWeekCsv = "1,2,3,4,5", // Mon-Fri
            targetPackagesCsv = "com.example.social"
        )
        val monday9am = LocalDateTime.of(2026, 12, 21, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val monday1pm = LocalDateTime.of(2026, 12, 21, 13, 0).atZone(zone).toInstant().toEpochMilli()
        val sunday9am = LocalDateTime.of(2026, 12, 20, 9, 0).atZone(zone).toInstant().toEpochMilli()
        assertTrue(ScheduleEvaluator.isScheduleActiveAt(morningSchedule, monday9am, zone))
        assertFalse(ScheduleEvaluator.isScheduleActiveAt(morningSchedule, monday1pm, zone))
        assertFalse(ScheduleEvaluator.isScheduleActiveAt(morningSchedule, sunday9am, zone))

        val nightSchedule = ScheduledRestrictionEntity(
            title = "Night Rest",
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 6 * 60,
            daysOfWeekCsv = "1,2,3,4,5,6,7",
            targetPackagesCsv = "com.example.video"
        )
        val lateNight = LocalDateTime.of(2026, 12, 21, 23, 30).atZone(zone).toInstant().toEpochMilli()
        val earlyMorning = LocalDateTime.of(2026, 12, 22, 4, 15).atZone(zone).toInstant().toEpochMilli()
        val midday = LocalDateTime.of(2026, 12, 22, 12, 0).atZone(zone).toInstant().toEpochMilli()
        assertTrue(ScheduleEvaluator.isScheduleActiveAt(nightSchedule, lateNight, zone))
        assertTrue(ScheduleEvaluator.isScheduleActiveAt(nightSchedule, earlyMorning, zone))
        assertFalse(ScheduleEvaluator.isScheduleActiveAt(nightSchedule, midday, zone))
    }

    @Test
    fun `usage access revoked returns empty map gracefully`() {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
        shadowOf(appOps).setMode(
            android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName,
            android.app.AppOpsManager.MODE_IGNORED
        )
        assertFalse(usageAccessManager.isUsageAccessGranted())
        assertTrue(usageAccessManager.getPerAppUsageTodayMillis().isEmpty())
    }

    private fun enableShadowDeviceOwner() {
        shadowOf(context.packageManager).setSystemFeature(
            android.content.pm.PackageManager.FEATURE_DEVICE_ADMIN,
            true
        )
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        shadowOf(dpm).setDeviceOwner(deviceOwnerManager.adminComponent)
        shadowOf(dpm).setActiveAdmin(deviceOwnerManager.adminComponent)
    }
}
