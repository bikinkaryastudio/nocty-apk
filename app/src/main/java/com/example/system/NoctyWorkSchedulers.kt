package com.example.system

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.NoctySocialStore
import com.example.data.local.PreferencesRepository
import com.example.data.model.InAppNotificationItem
import com.example.data.model.NoctyNotificationType
import java.time.LocalDate
import java.util.Calendar
import java.util.concurrent.TimeUnit

class NoctyUpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(
            PreferencesRepository.SERVICE_PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val enabled = prefs.getBoolean(PreferencesRepository.KEY_UPDATE_NOTIFICATIONS, true)
        if (!enabled) return Result.success()

        val result = NoctyUpdateChecker.checkForUpdates()
        val info = result.getOrNull() ?: return Result.retry()
        if (NoctyUpdateChecker.shouldNotifyNewRelease(applicationContext, info)) {
            val summary = NoctySystemNotificationManager.summarizeUpdateChangelog(info.changelog)
            val socialStore = NoctySocialStore(applicationContext)
            socialStore.addNotification(
                InAppNotificationItem(
                    id = "notif_update_${info.remoteVersionCode}_${info.latestVersion}",
                    typeCode = NoctyNotificationType.APP_UPDATE.code,
                    title = "NOCTY v${info.latestVersion} sudah tersedia!",
                    body = summary,
                    createdAtMs = System.currentTimeMillis(),
                    isRead = false,
                    deepLinkUri = "nocty://update-prompt"
                )
            )
            NoctySystemNotificationManager.showAppUpdateNotification(
                context = applicationContext,
                latestVersion = info.latestVersion,
                downloadUrl = info.downloadUrl,
                apkUrl = info.apkUrl,
                changelog = info.changelog
            )
            NoctyUpdateChecker.markVersionNotified(applicationContext, info.remoteVersionCode)
        }
        return Result.success()
    }
}

class NoctyStreakReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(
            PreferencesRepository.SERVICE_PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val enabled = prefs.getBoolean(PreferencesRepository.KEY_STREAK_REMINDER, true)
        if (!enabled) return Result.success()

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (hour < 19) return Result.success()

        val today = LocalDate.now().toString()
        val lastPlayDate = prefs.getString(PreferencesRepository.KEY_LAST_PLAY_DATE, null)
        val lastRemindedDate = prefs.getString(PreferencesRepository.KEY_LAST_STREAK_REMINDER_DATE, null)
        if (lastPlayDate == today || lastRemindedDate == today) {
            return Result.success()
        }

        prefs.edit().putString(PreferencesRepository.KEY_LAST_STREAK_REMINDER_DATE, today).apply()

        val socialStore = NoctySocialStore(applicationContext)
        socialStore.addNotification(
            InAppNotificationItem(
                id = "notif_streak_$today",
                typeCode = NoctyNotificationType.STREAK_REMINDER.code,
                title = "Jaga Streak Musikmu Hari Ini 🔥",
                body = "Belum sempat memutar lagu hari ini? Dengarkan 1 lagu malam ini agar streak tetap aman.",
                createdAtMs = System.currentTimeMillis(),
                isRead = false,
                deepLinkUri = "nocty://social"
            )
        )
        NoctySystemNotificationManager.showStreakReminderNotification(
            context = applicationContext,
            currentStreak = 0
        )
        return Result.success()
    }
}

object NoctyWorkSchedulers {
    private const val UPDATE_WORK_NAME = "nocty_periodic_update_check"
    private const val STREAK_WORK_NAME = "nocty_periodic_streak_reminder"

    fun schedulePeriodicWorkers(context: Context) {
        val wm = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return

        val updateRequest = PeriodicWorkRequestBuilder<NoctyUpdateCheckWorker>(15, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        val streakRequest = PeriodicWorkRequestBuilder<NoctyStreakReminderWorker>(3, TimeUnit.HOURS)
            .build()

        wm.enqueueUniquePeriodicWork(
            UPDATE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            updateRequest
        )
        wm.enqueueUniquePeriodicWork(
            STREAK_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            streakRequest
        )
    }
}
