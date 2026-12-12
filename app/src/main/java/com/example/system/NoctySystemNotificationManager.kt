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
                    "Pembaruan Aplikasi & Blend",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Info versi terbaru NOCTY dan pembaruan playlist Blend bersama teman."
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

    @SuppressLint("MissingPermission")
    fun showAppUpdateNotification(
        context: Context,
        latestVersion: String,
        downloadUrl: String
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val openUrlIntent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIF_ID_APP_UPDATE,
            openUrlIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_nocty_notif)
            .setContentTitle("NOCTY v$latestVersion Tersedia")
            .setContentText("Ketuk untuk melihat pembaruan & rilis terbaru NOCTY.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_APP_UPDATE, notification)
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
