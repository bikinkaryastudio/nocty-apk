package com.example.system

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.InAppNotificationItem
import com.example.data.model.NoctyNotificationType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object NoctySystemNotificationManager {

    const val CHANNEL_UPDATES = "nocty_updates"
    const val CHANNEL_SOCIAL = "nocty_social"
    const val CHANNEL_STREAK = "nocty_streak"

    private const val NOTIF_ID_APP_UPDATE = 4201
    private const val NOTIF_ID_APP_UPDATE_PROGRESS = 4204
    private const val NOTIF_ID_STREAK = 4202
    private const val NOTIF_ID_SOCIAL_BASE = 4300

    private val json = Json { ignoreUnknownKeys = true }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        if (nm.getNotificationChannel(CHANNEL_UPDATES) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_UPDATES,
                    "Pembaruan Aplikasi NOCTY",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifikasi rilis versi terbaru NOCTY serta progres unduhan APK."
                    enableVibration(true)
                    setShowBadge(true)
                }
            )
        }

        if (nm.getNotificationChannel(CHANNEL_SOCIAL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_SOCIAL,
                    "Aktivitas Sosial & DM Musik",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Pengikut baru, titipan lagu teman, dan undangan dengar bersama Nocty Twin."
                }
            )
        }

        if (nm.getNotificationChannel(CHANNEL_STREAK) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_STREAK,
                    "Pengingat Streak Harian",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Pengingat malam lembut untuk menjaga streak mendengarkan musik harianmu."
                }
            )
        }
    }

    fun canPostNotifications(context: Context): Boolean =
        PermissionCheckerHelper.isNotificationGranted(context)

    fun summarizeUpdateChangelog(changelog: String): String {
        val cleaned = changelog
            .lineSequence()
            .map { it.trim().trimStart('-', '*', '•', '#').trim() }
            .filter {
                it.isNotBlank() &&
                    !it.startsWith("versionCode", ignoreCase = true) &&
                    !it.startsWith("version_code", ignoreCase = true) &&
                    !it.startsWith("sha256", ignoreCase = true)
            }
            .take(2)
            .joinToString(" • ")
        return if (cleaned.isNotBlank()) {
            cleaned.take(150)
        } else {
            "Ketuk untuk melihat pembaruan dan pasang langsung di aplikasi."
        }
    }

    @SuppressLint("MissingPermission")
    fun showAppUpdateNotification(
        context: Context,
        latestVersion: String,
        downloadUrl: String,
        apkUrl: String = "",
        changelog: String = ""
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val openAppIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("nocty://update-prompt"),
            context,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIF_ID_APP_UPDATE,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val updateNowIntent = Intent(context, NoctyNotificationActionReceiver::class.java).apply {
            action = NoctyNotificationActionReceiver.ACTION_START_IN_APP_UPDATE
            putExtra(NoctyNotificationActionReceiver.EXTRA_SYSTEM_NOTIF_ID, NOTIF_ID_APP_UPDATE)
            putExtra(NoctyNotificationActionReceiver.EXTRA_UPDATE_APK_URL, apkUrl)
            putExtra(NoctyNotificationActionReceiver.EXTRA_UPDATE_VERSION, latestVersion)
            putExtra(NoctyNotificationActionReceiver.EXTRA_UPDATE_RELEASE_URL, downloadUrl)
        }
        val updateNowPending = PendingIntent.getBroadcast(
            context,
            NOTIF_ID_APP_UPDATE + 1,
            updateNowIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val summary = summarizeUpdateChangelog(changelog)
        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_nocty_notif)
            .setContentTitle("NOCTY v$latestVersion sudah tersedia!")
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentIntent)
            .addAction(0, "Update Sekarang", updateNowPending)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_APP_UPDATE, notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun showAppUpdateProgressNotification(
        context: Context,
        latestVersion: String,
        progressPercent: Int,
        downloadedBytes: Long = 0L,
        totalBytes: Long = 0L
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val indeterminate = progressPercent < 0 || totalBytes <= 0L
        val pct = progressPercent.coerceIn(0, 100)
        val openAppIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("nocty://update-install"),
            context,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIF_ID_APP_UPDATE_PROGRESS,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val idLocale = java.util.Locale("id", "ID")
        val contentText = when {
            totalBytes > 0L -> {
                val dlMb = downloadedBytes.toDouble() / (1024.0 * 1024.0)
                val totalMb = totalBytes.toDouble() / (1024.0 * 1024.0)
                String.format(idLocale, "%.1f dari %.1f MB (%d%%)", dlMb, totalMb, pct)
            }
            downloadedBytes > 0L -> {
                val dlMb = downloadedBytes.toDouble() / (1024.0 * 1024.0)
                String.format(idLocale, "%.1f MB diunduh...", dlMb)
            }
            else -> "Menyiapkan paket pembaruan..."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_nocty_notif)
            .setContentTitle("Mengunduh pembaruan NOCTY v$latestVersion")
            .setContentText(contentText)
            .setProgress(100, pct, indeterminate)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_APP_UPDATE_PROGRESS, notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun showAppUpdateReadyNotification(
        context: Context,
        latestVersion: String,
        apkFile: java.io.File
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val installPending = runCatching {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            PendingIntent.getActivity(
                context,
                NOTIF_ID_APP_UPDATE_PROGRESS + 1,
                installIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }.getOrNull()

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_nocty_notif)
            .setContentTitle("NOCTY v$latestVersion Siap Dipasang")
            .setContentText("Unduhan 100% selesai. Ketuk untuk memasang pembaruan.")
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setAutoCancel(true)
            .apply { if (installPending != null) setContentIntent(installPending) }
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_APP_UPDATE_PROGRESS, notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun showAppUpdateFailedNotification(
        context: Context,
        message: String
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_nocty_notif)
            .setContentTitle("Unduhan Pembaruan Gagal")
            .setContentText(message)
            .setProgress(0, 0, false)
            .setOngoing(false)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_APP_UPDATE_PROGRESS, notification)
        }
    }

    fun cancelUpdateProgressNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIF_ID_APP_UPDATE_PROGRESS)
        }
    }

    @SuppressLint("MissingPermission")
    fun showStreakReminderNotification(
        context: Context,
        currentStreak: Int
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val deepLinkIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("nocty://social"),
            context,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pending = PendingIntent.getActivity(
            context,
            NOTIF_ID_STREAK,
            deepLinkIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val streakLabel = if (currentStreak > 0) "$currentStreak hari" else "harianmu"
        val notification = NotificationCompat.Builder(context, CHANNEL_STREAK)
            .setSmallIcon(R.drawable.ic_nocty_notif)
            .setContentTitle("Jaga Streak Musik $streakLabel 🔥")
            .setContentText("Belum sempat putar lagu hari ini? Buka NOCTY dan cek note temanmu.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_STREAK, notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun showSocialNotification(
        context: Context,
        item: InAppNotificationItem
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val sysId = NOTIF_ID_SOCIAL_BASE + (item.id.hashCode() and 0x0FFF)
        val deepLinkUri = item.deepLinkUri ?: when (item.type) {
            NoctyNotificationType.NEW_FOLLOWER ->
                "nocty://profile/${item.actorHandle ?: item.actorUserId ?: ""}"
            NoctyNotificationType.SEND_SONG ->
                "nocty://play/${item.attachedTrack?.id ?: ""}"
            NoctyNotificationType.TWIN_INVITE ->
                "nocty://twin/${item.twinRoomCode ?: ""}"
            else -> "nocty://social"
        }

        val contentIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(deepLinkUri),
            context,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            item.attachedTrack?.let { tr ->
                putExtra(NoctyNotificationActionReceiver.EXTRA_TRACK_JSON, json.encodeToString(tr))
            }
        }
        val contentPending = PendingIntent.getActivity(
            context,
            sysId,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_SOCIAL)
            .setSmallIcon(R.drawable.ic_nocty_notif)
            .setContentTitle(item.title)
            .setContentText(item.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(item.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPending)
            .setAutoCancel(true)

        when (item.type) {
            NoctyNotificationType.NEW_FOLLOWER -> {
                val followIntent = Intent(context, NoctyNotificationActionReceiver::class.java).apply {
                    action = NoctyNotificationActionReceiver.ACTION_FOLLOW_BACK
                    putExtra(NoctyNotificationActionReceiver.EXTRA_NOTIFICATION_ID, item.id)
                    putExtra(NoctyNotificationActionReceiver.EXTRA_SYSTEM_NOTIF_ID, sysId)
                    putExtra(NoctyNotificationActionReceiver.EXTRA_USER_ID, item.actorUserId)
                }
                val followPending = PendingIntent.getBroadcast(
                    context,
                    sysId + 10_000,
                    followIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, "Follow Back", followPending)
            }

            NoctyNotificationType.SEND_SONG -> {
                item.attachedTrack?.let { track ->
                    val playIntent = Intent(context, NoctyNotificationActionReceiver::class.java).apply {
                        action = NoctyNotificationActionReceiver.ACTION_PLAY_SHARED_TRACK
                        putExtra(NoctyNotificationActionReceiver.EXTRA_NOTIFICATION_ID, item.id)
                        putExtra(NoctyNotificationActionReceiver.EXTRA_SYSTEM_NOTIF_ID, sysId)
                        putExtra(NoctyNotificationActionReceiver.EXTRA_TRACK_JSON, json.encodeToString(track))
                        putExtra(NoctyNotificationActionReceiver.EXTRA_DEEP_LINK, "nocty://play/${track.id}")
                    }
                    val playPending = PendingIntent.getBroadcast(
                        context,
                        sysId + 20_000,
                        playIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.addAction(0, "Putar Lagu", playPending)
                }
            }

            NoctyNotificationType.TWIN_INVITE -> {
                val roomCode = item.twinRoomCode
                if (!roomCode.isNullOrBlank()) {
                    val joinIntent = Intent(context, NoctyNotificationActionReceiver::class.java).apply {
                        action = NoctyNotificationActionReceiver.ACTION_JOIN_TWIN
                        putExtra(NoctyNotificationActionReceiver.EXTRA_NOTIFICATION_ID, item.id)
                        putExtra(NoctyNotificationActionReceiver.EXTRA_SYSTEM_NOTIF_ID, sysId)
                        putExtra(NoctyNotificationActionReceiver.EXTRA_TWIN_CODE, roomCode)
                        putExtra(NoctyNotificationActionReceiver.EXTRA_DEEP_LINK, "nocty://twin/$roomCode")
                    }
                    val joinPending = PendingIntent.getBroadcast(
                        context,
                        sysId + 30_000,
                        joinIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.addAction(0, "Gabung Twin", joinPending)
                }
            }

            else -> Unit
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(sysId, builder.build())
        }
    }
}
