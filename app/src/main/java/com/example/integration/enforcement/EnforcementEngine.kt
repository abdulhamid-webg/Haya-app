package com.example.integration.enforcement

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.AppTimeLimitEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.FocusSessionPackageEntity
import com.example.data.local.HayaDatabase
import com.example.data.local.ManagedAppEntity
import com.example.data.local.RestrictionHistoryEntity
import com.example.data.local.ScheduledRestrictionEntity
import com.example.data.local.SelfProtectionEntity
import com.example.domain.model.EnforcementEventCategory
import com.example.domain.model.FocusSessionMode
import com.example.domain.model.FocusSessionStatus
import com.example.domain.model.SuspensionResult
import com.example.integration.deviceowner.DeviceOwnerManager
import com.example.integration.permissions.UsageAccessManager
import com.example.data.preferences.HayaPreferencesDataSource
import com.example.integration.islamic.SalahTimesCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Central enforcement reconciliation engine.
 * Reconciles persisted Room state (manual blocks, daily limits, Focus/Strict sessions,
 * scheduled restrictions, Salah-based focus automation, and self-protection preference)
 * with real Android DevicePolicyManager and UsageStatsManager APIs.
 *
 * Never assumes a previous API call succeeded without verifying Android's return values.
 */
class EnforcementEngine(
    private val context: Context,
    private val database: HayaDatabase,
    private val deviceOwnerManager: DeviceOwnerManager,
    private val usageAccessManager: UsageAccessManager,
    private val scheduler: EnforcementScheduler,
    private val preferencesDataSource: HayaPreferencesDataSource? = null
) {
    private val mutex = Mutex()

    companion object {
        private const val CHANNEL_ID = "haya_enforcement_channel"
        private const val NOTIFICATION_ID_BASE = 3100
        const val REASON_MANUAL = "Manual Block"
        const val REASON_TIME_LIMIT = "Daily Time Limit"
        const val REASON_FOCUS = "Focus Mode"
        const val REASON_STRICT_FOCUS = "Strict Focus Mode"
        const val REASON_SCHEDULE = "Scheduled Restriction"
    }

    init {
        ensureNotificationChannel()
    }

    /**
     * Full reconciliation pass called on app launch, resume, boot, clock change, or alarm pulse.
     */
    suspend fun reconcile(triggerReason: String = "manual") = withContext(Dispatchers.IO) {
        mutex.withLock {
            val now = System.currentTimeMillis()
            val todayIso = usageAccessManager.getCurrentLocalDateIso()
            val doState = deviceOwnerManager.refreshState()

            // 1. Re-verify Self-Protection uninstall block state if desired
            val savedProtection = database.selfProtectionDao().get()
            if (savedProtection != null) {
                var verified = doState.isUninstallBlocked
                var err: String? = null
                if (doState.isDeviceOwnerActive && savedProtection.desiredUninstallBlocked && !verified) {
                    val retry = deviceOwnerManager.setSelfUninstallBlocked(true)
                    verified = retry.getOrDefault(false)
                    err = retry.exceptionOrNull()?.localizedMessage
                    logEvent(
                        category = EnforcementEventCategory.SELF_PROTECTION,
                        action = if (verified) "Uninstall protection restored" else "Protection restore failed",
                        succeeded = verified,
                        details = err ?: "Re-verified after trigger: $triggerReason"
                    )
                }
                database.selfProtectionDao().upsert(
                    savedProtection.copy(
                        verifiedUninstallBlocked = verified,
                        lastVerifiedAtMillis = now,
                        lastError = err
                    )
                )
            }

            // 2. Check & expire active Focus / Strict Focus session if endTime elapsed
            val activeSession = database.focusSessionDao().getActiveSession()
            val activeFocusPackages = if (activeSession != null) {
                if (now >= activeSession.endTimeMillis) {
                    database.focusSessionDao().updateSessionStatus(
                        sessionId = activeSession.id,
                        status = FocusSessionStatus.COMPLETED.name,
                        strictLockActive = false
                    )
                    scheduler.cancelFocusExpiration()
                    logEvent(
                        category = if (activeSession.mode == FocusSessionMode.STRICT.name) {
                            EnforcementEventCategory.STRICT_FOCUS
                        } else {
                            EnforcementEventCategory.FOCUS_MODE
                        },
                        action = "Session completed",
                        succeeded = true,
                        details = "\"${activeSession.name}\" completed automatically."
                    )
                    notifyUser(
                        title = "Focus Session Complete",
                        body = "\"${activeSession.name}\" has ended. Eligible apps are being restored."
                    )
                    emptySet()
                } else {
                    scheduler.scheduleFocusExpiration(activeSession.endTimeMillis)
                    database.focusSessionDao().getPackagesForSession(activeSession.id)
                        .map { it.packageName }
                        .toSet()
                }
            } else {
                emptySet()
            }

            // 3. Reconcile Daily App Time Limits & midnight reset
            val allLimits = database.appTimeLimitDao().getAll()
            val usageToday = if (usageAccessManager.isUsageAccessGranted()) {
                usageAccessManager.getPerAppUsageTodayMillis()
            } else {
                emptyMap()
            }

            val limitBlockedPackages = mutableSetOf<String>()
            var needsReset = allLimits.any { it.lastResetDateIso.isNotBlank() && it.lastResetDateIso != todayIso }
            if (needsReset) {
                database.appTimeLimitDao().resetAllForNewDay(todayIso, now)
                logEvent(
                    category = EnforcementEventCategory.TIME_LIMIT,
                    action = "Midnight usage reset",
                    succeeded = true,
                    details = "Daily limits reset for $todayIso."
                )
            }

            val refreshedLimits = database.appTimeLimitDao().getAll()
            for (limit in refreshedLimits) {
                val measuredUsage = usageToday[limit.packageName] ?: limit.todayUsageMillis
                val limitMillis = limit.dailyLimitMinutes.coerceAtLeast(1) * 60_000L
                val reachedLimit = limit.isEnabled && usageAccessManager.isUsageAccessGranted() &&
                    measuredUsage >= limitMillis

                if (reachedLimit) {
                    limitBlockedPackages.add(limit.packageName)
                }

                if (measuredUsage != limit.todayUsageMillis ||
                    limit.isLimitSuspended != reachedLimit ||
                    limit.lastResetDateIso != todayIso
                ) {
                    database.appTimeLimitDao().upsert(
                        limit.copy(
                            todayUsageMillis = measuredUsage,
                            lastResetDateIso = todayIso,
                            isLimitSuspended = reachedLimit,
                            updatedAtMillis = now
                        )
                    )
                }

                if (reachedLimit && !limit.isLimitSuspended) {
                    logEvent(
                        category = EnforcementEventCategory.TIME_LIMIT,
                        action = "Daily limit reached",
                        packageName = limit.packageName,
                        appLabel = limit.appLabel,
                        succeeded = doState.isDeviceOwnerActive,
                        details = if (doState.isDeviceOwnerActive) {
                            "${limit.appLabel} reached its ${limit.dailyLimitMinutes}m limit."
                        } else {
                            "${limit.appLabel} reached its ${limit.dailyLimitMinutes}m limit (Device Owner needed to suspend)."
                        }
                    )
                }
            }

            // 4. Reconcile Scheduled Restrictions
            val schedules = database.scheduledRestrictionDao().getAll()
            val scheduleBlockedPackages = mutableSetOf<String>()
            for (schedule in schedules) {
                val shouldBeActive = ScheduleEvaluator.isScheduleActiveAt(schedule, now)
                if (shouldBeActive) {
                    scheduleBlockedPackages.addAll(ScheduleEvaluator.parsePackagesCsv(schedule.targetPackagesCsv))
                }
                if (shouldBeActive != schedule.isCurrentlyActive) {
                    database.scheduledRestrictionDao().setCurrentlyActive(schedule.id, shouldBeActive, now)
                    logEvent(
                        category = EnforcementEventCategory.SCHEDULE,
                        action = if (shouldBeActive) "Schedule activated" else "Schedule ended",
                        succeeded = true,
                        details = "\"${schedule.title}\" (${ScheduleEvaluator.formatMinuteOfDay(schedule.startMinuteOfDay)}–${ScheduleEvaluator.formatMinuteOfDay(schedule.endMinuteOfDay)})"
                    )
                }
            }

            // 4b. Reconcile Salah-based Focus Automation schedules
            val prefs = preferencesDataSource?.preferencesFlow?.first()
            val salahSchedules = database.salahFocusScheduleDao().getAll()
            if (prefs != null && prefs.autoSalahSchedulingEnabled && salahSchedules.isNotEmpty()) {
                val dailySalah = runCatching { SalahTimesCalculator.calculateFor(prefs, now) }.getOrNull()
                if (dailySalah != null) {
                    for (salahSchedule in salahSchedules) {
                        val shouldBeActive = SalahTimesCalculator.isSalahScheduleActiveAt(
                            salahSchedule, dailySalah, now
                        )
                        if (shouldBeActive) {
                            scheduleBlockedPackages.addAll(
                                ScheduleEvaluator.parsePackagesCsv(salahSchedule.targetPackagesCsv)
                            )
                        }
                        if (shouldBeActive != salahSchedule.isCurrentlyActive) {
                            database.salahFocusScheduleDao().setCurrentlyActive(salahSchedule.id, shouldBeActive, now)
                            logEvent(
                                category = EnforcementEventCategory.SCHEDULE,
                                action = if (shouldBeActive) "Salah schedule activated" else "Salah schedule ended",
                                succeeded = true,
                                details = "\"${salahSchedule.title}\" (${salahSchedule.anchorType})"
                            )
                        }
                    }
                }
            }

            // 5. Combine with manually suspended managed apps
            val managedApps = database.managedAppDao().getAll()
            val manualBlockedPackages = managedApps
                .filter { it.isSuspendedByHaya && it.suspensionReason == REASON_MANUAL }
                .map { it.packageName }
                .toSet()

            val targetSuspendedSet = manualBlockedPackages +
                limitBlockedPackages +
                scheduleBlockedPackages +
                activeFocusPackages

            // Restore any app previously suspended by Haya that is no longer targeted
            val previouslySuspendedByHaya = managedApps
                .filter { it.isSuspendedByHaya }
                .map { it.packageName }
                .toSet()

            val toRestore = (previouslySuspendedByHaya - targetSuspendedSet).toList()
            val toSuspend = targetSuspendedSet.toList()

            if (doState.isDeviceOwnerActive) {
                if (toRestore.isNotEmpty()) {
                    val restoreResult = deviceOwnerManager.suspendPackages(toRestore, suspend = false)
                    updateManagedStatesAfterRestore(restoreResult, managedApps, now)
                }
                if (toSuspend.isNotEmpty()) {
                    val suspendResult = deviceOwnerManager.suspendPackages(toSuspend, suspend = true)
                    updateManagedStatesAfterSuspend(
                        result = suspendResult,
                        manualSet = manualBlockedPackages,
                        focusSet = activeFocusPackages,
                        scheduleSet = scheduleBlockedPackages,
                        limitSet = limitBlockedPackages,
                        existing = managedApps,
                        nowMillis = now
                    )
                }
            }

            if (triggerReason.contains("BOOT", ignoreCase = true) ||
                triggerReason.contains("TIME", ignoreCase = true)
            ) {
                logEvent(
                    category = EnforcementEventCategory.REBOOT_RECOVERY,
                    action = "Restrictions reconciled",
                    succeeded = true,
                    details = "Trigger=$triggerReason · Active target apps=${targetSuspendedSet.size} · DeviceOwner=${doState.status.name}"
                )
            }

            scheduler.scheduleNextMidnightReset()
            scheduler.scheduleNextReconcilePulse()
        }
    }

    suspend fun setManualSuspension(
        targets: List<Pair<String, String>>,
        suspend: Boolean
    ): SuspensionResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val packages = targets.map { it.first }
        val labels = targets.toMap()
        val result = deviceOwnerManager.suspendPackages(packages, suspend)

        for (pkg in packages) {
            val label = labels[pkg] ?: pkg
            val isProtected = pkg in result.protectedSkippedPackages
            val succeeded = pkg in result.succeededPackages
            database.managedAppDao().upsert(
                ManagedAppEntity(
                    packageName = pkg,
                    appLabel = label,
                    isSystemApp = isProtected,
                    isProtected = isProtected,
                    isSuspendedByHaya = if (suspend) succeeded else !succeeded && deviceOwnerManager.isPackageSuspended(pkg),
                    suspensionReason = if (suspend && succeeded) REASON_MANUAL else null,
                    lastAttemptSucceeded = succeeded,
                    lastError = when {
                        isProtected -> "Protected system or essential app."
                        succeeded -> null
                        else -> result.errorMessage ?: "Android declined to change suspension state."
                    },
                    updatedAtMillis = now
                )
            )
        }

        logEvent(
            category = EnforcementEventCategory.APP_SUSPENSION,
            action = if (suspend) "Suspend apps" else "Restore apps",
            succeeded = result.allSucceeded,
            details = "Succeeded=${result.succeededPackages.size}, Failed=${result.failedPackages.size}, Protected=${result.protectedSkippedPackages.size}" +
                (result.errorMessage?.let { " · $it" } ?: "")
        )
        result
    }

    suspend fun restoreAllSuspendedApps(): SuspensionResult = withContext(Dispatchers.IO) {
        val activeSession = database.focusSessionDao().getActiveSession()
        if (activeSession != null && activeSession.strictLockActive && System.currentTimeMillis() < activeSession.endTimeMillis) {
            return@withContext SuspensionResult(
                requestedPackages = emptyList(),
                succeededPackages = emptyList(),
                failedPackages = emptyList(),
                protectedSkippedPackages = emptyList(),
                errorMessage = "Cannot restore all apps while a Strict Focus session is active."
            )
        }
        val suspended = database.managedAppDao().getSuspendedByHaya()
        val result = deviceOwnerManager.suspendPackages(suspended.map { it.packageName }, suspend = false)
        val now = System.currentTimeMillis()
        suspended.forEach { entity ->
            if (entity.packageName in result.succeededPackages) {
                database.managedAppDao().upsert(
                    entity.copy(
                        isSuspendedByHaya = false,
                        suspensionReason = null,
                        lastAttemptSucceeded = true,
                        lastError = null,
                        updatedAtMillis = now
                    )
                )
            }
        }
        logEvent(
            category = EnforcementEventCategory.APP_SUSPENSION,
            action = "Restore all apps",
            succeeded = result.allSucceeded,
            details = "Restored ${result.succeededPackages.size} app(s)." +
                (result.errorMessage?.let { " · $it" } ?: "")
        )
        result
    }

    suspend fun startFocusSession(
        name: String,
        mode: FocusSessionMode,
        durationMinutes: Int,
        selectedApps: List<Pair<String, String>>
    ): Result<FocusSessionEntity> = withContext(Dispatchers.IO) {
        if (selectedApps.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Select at least one app for the focus session."))
        }
        if (durationMinutes < 1) {
            return@withContext Result.failure(IllegalArgumentException("Duration must be at least 1 minute."))
        }
        val existing = database.focusSessionDao().getActiveSession()
        if (existing != null && System.currentTimeMillis() < existing.endTimeMillis) {
            return@withContext Result.failure(IllegalStateException("Another focus session is already active."))
        }

        val now = System.currentTimeMillis()
        val end = now + durationMinutes * 60_000L
        val session = FocusSessionEntity(
            name = name.ifBlank {
                if (mode == FocusSessionMode.STRICT) "Strict Focus Session" else "Focus Session"
            },
            mode = mode.name,
            startTimeMillis = now,
            endTimeMillis = end,
            durationMinutes = durationMinutes,
            status = FocusSessionStatus.ACTIVE.name,
            strictLockActive = mode == FocusSessionMode.STRICT,
            createdAtMillis = now
        )
        val id = database.focusSessionDao().insertSession(session)
        database.focusSessionDao().insertSessionPackages(
            selectedApps.map { (pkg, label) ->
                FocusSessionPackageEntity(sessionId = id, packageName = pkg, appLabel = label)
            }
        )

        val suspendResult = deviceOwnerManager.suspendPackages(
            selectedApps.map { it.first },
            suspend = true
        )
        val existingManaged = database.managedAppDao().getAll().associateBy { it.packageName }
        selectedApps.forEach { (pkg, label) ->
            val ok = pkg in suspendResult.succeededPackages
            val prev = existingManaged[pkg]
            database.managedAppDao().upsert(
                ManagedAppEntity(
                    packageName = pkg,
                    appLabel = label,
                    isSystemApp = prev?.isSystemApp ?: false,
                    isProtected = pkg in suspendResult.protectedSkippedPackages,
                    isSuspendedByHaya = ok || (prev?.isSuspendedByHaya == true),
                    suspensionReason = if (mode == FocusSessionMode.STRICT) REASON_STRICT_FOCUS else REASON_FOCUS,
                    lastAttemptSucceeded = ok,
                    lastError = if (ok) null else suspendResult.errorMessage,
                    updatedAtMillis = now
                )
            )
        }

        scheduler.scheduleFocusExpiration(end)
        logEvent(
            category = if (mode == FocusSessionMode.STRICT) {
                EnforcementEventCategory.STRICT_FOCUS
            } else {
                EnforcementEventCategory.FOCUS_MODE
            },
            action = "Session started",
            succeeded = true,
            details = "\"${session.name}\" (${durationMinutes}m) · Selected=${selectedApps.size}, Suspended=${suspendResult.succeededPackages.size}"
        )
        notifyUser(
            title = if (mode == FocusSessionMode.STRICT) "Strict Focus Active" else "Focus Session Active",
            body = "\"${session.name}\" running for ${durationMinutes}m."
        )
        Result.success(session.copy(id = id))
    }

    suspend fun cancelActiveFocusSession(): Result<Unit> = withContext(Dispatchers.IO) {
        val active = database.focusSessionDao().getActiveSession()
            ?: return@withContext Result.failure(IllegalStateException("No active focus session."))
        if (active.strictLockActive && System.currentTimeMillis() < active.endTimeMillis) {
            logEvent(
                category = EnforcementEventCategory.STRICT_FOCUS,
                action = "Cancel blocked",
                succeeded = false,
                details = "Attempt to cancel active Strict Focus session \"${active.name}\" was blocked."
            )
            return@withContext Result.failure(
                IllegalStateException("Strict Focus Mode is active. Wait for the timer to complete.")
            )
        }

        database.focusSessionDao().updateSessionStatus(
            sessionId = active.id,
            status = FocusSessionStatus.CANCELLED.name,
            strictLockActive = false
        )
        scheduler.cancelFocusExpiration()
        logEvent(
            category = EnforcementEventCategory.FOCUS_MODE,
            action = "Session cancelled",
            succeeded = true,
            details = "\"${active.name}\" ended early by owner."
        )
        reconcile("focus_cancelled")
        Result.success(Unit)
    }

    suspend fun setSelfUninstallProtection(enabled: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        val result = deviceOwnerManager.setSelfUninstallBlocked(enabled)
        val now = System.currentTimeMillis()
        database.selfProtectionDao().upsert(
            SelfProtectionEntity(
                id = 1,
                desiredUninstallBlocked = enabled,
                verifiedUninstallBlocked = result.getOrDefault(false),
                lastVerifiedAtMillis = now,
                lastError = result.exceptionOrNull()?.localizedMessage
            )
        )
        logEvent(
            category = EnforcementEventCategory.SELF_PROTECTION,
            action = if (enabled) "Enable uninstall protection" else "Disable uninstall protection",
            succeeded = result.isSuccess,
            details = result.exceptionOrNull()?.localizedMessage
                ?: if (enabled) "Android verified uninstall block is ACTIVE." else "Uninstall block removed."
        )
        result
    }

    private suspend fun updateManagedStatesAfterSuspend(
        result: SuspensionResult,
        manualSet: Set<String>,
        focusSet: Set<String>,
        scheduleSet: Set<String>,
        limitSet: Set<String>,
        existing: List<ManagedAppEntity>,
        nowMillis: Long
    ) {
        val map = existing.associateBy { it.packageName }
        result.requestedPackages.forEach { pkg ->
            val prev = map[pkg]
            val reason = when {
                pkg in focusSet -> REASON_FOCUS
                pkg in scheduleSet -> REASON_SCHEDULE
                pkg in limitSet -> REASON_TIME_LIMIT
                pkg in manualSet -> REASON_MANUAL
                else -> prev?.suspensionReason
            }
            val succeeded = pkg in result.succeededPackages
            database.managedAppDao().upsert(
                ManagedAppEntity(
                    packageName = pkg,
                    appLabel = prev?.appLabel ?: pkg,
                    isSystemApp = prev?.isSystemApp ?: false,
                    isProtected = pkg in result.protectedSkippedPackages,
                    isSuspendedByHaya = succeeded,
                    suspensionReason = if (succeeded) reason else prev?.suspensionReason,
                    lastAttemptSucceeded = succeeded,
                    lastError = if (succeeded) null else result.errorMessage,
                    updatedAtMillis = nowMillis
                )
            )
        }
    }

    private suspend fun updateManagedStatesAfterRestore(
        result: SuspensionResult,
        existing: List<ManagedAppEntity>,
        nowMillis: Long
    ) {
        val map = existing.associateBy { it.packageName }
        result.succeededPackages.forEach { pkg ->
            val prev = map[pkg] ?: return@forEach
            database.managedAppDao().upsert(
                prev.copy(
                    isSuspendedByHaya = false,
                    suspensionReason = null,
                    lastAttemptSucceeded = true,
                    lastError = null,
                    updatedAtMillis = nowMillis
                )
            )
        }
    }

    suspend fun logEvent(
        category: EnforcementEventCategory,
        action: String,
        succeeded: Boolean,
        details: String,
        packageName: String? = null,
        appLabel: String? = null
    ) {
        runCatching {
            database.restrictionHistoryDao().insert(
                RestrictionHistoryEntity(
                    category = category.name,
                    packageName = packageName,
                    appLabel = appLabel,
                    action = action,
                    succeeded = succeeded,
                    details = details
                )
            )
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Haya Discipline Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Updates when focus sessions start/finish or daily limits are reached."
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun notifyUser(title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        runCatching { nm.notify(NOTIFICATION_ID_BASE + (System.currentTimeMillis() % 500).toInt(), notification) }
    }

}
