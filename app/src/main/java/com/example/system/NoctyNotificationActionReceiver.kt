package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.data.local.NoctySocialStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NoctyNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action
        val notifId = intent.getStringExtra(EXTRA_NOTIFICATION_ID)
        val sysNotifId = intent.getIntExtra(EXTRA_SYSTEM_NOTIF_ID, -1)
        val userId = intent.getStringExtra(EXTRA_USER_ID)
        val trackJson = intent.getStringExtra(EXTRA_TRACK_JSON)
        val twinCode = intent.getStringExtra(EXTRA_TWIN_CODE)
        val deepLink = intent.getStringExtra(EXTRA_DEEP_LINK)

        if (sysNotifId != -1) {
            runCatching { NotificationManagerCompat.from(appContext).cancel(sysNotifId) }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val store = NoctySocialStore(appContext)
                if (!notifId.isNullOrBlank()) {
                    store.markNotificationRead(notifId, markActionTaken = true)
                }

                when (action) {
                    ACTION_FOLLOW_BACK -> {
                        if (!userId.isNullOrBlank()) {
                            store.followUserById(userId)
                        }
                    }

                    ACTION_PLAY_SHARED_TRACK -> {
                        val launchIntent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(deepLink ?: "nocty://play"),
                            appContext,
                            MainActivity::class.java
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            if (!trackJson.isNullOrBlank()) {
                                putExtra(EXTRA_TRACK_JSON, trackJson)
                            }
                        }
                        runCatching { appContext.startActivity(launchIntent) }
                    }

                    ACTION_JOIN_TWIN -> {
                        val uri = deepLink ?: if (!twinCode.isNullOrBlank()) {
                            "nocty://twin/$twinCode"
                        } else {
                            "nocty://social"
                        }
                        val launchIntent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(uri),
                            appContext,
                            MainActivity::class.java
                        ).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        runCatching { appContext.startActivity(launchIntent) }
                    }

                    ACTION_START_IN_APP_UPDATE -> {
                        val apkUrl = intent.getStringExtra(EXTRA_UPDATE_APK_URL).orEmpty()
                        val version = intent.getStringExtra(EXTRA_UPDATE_VERSION).orEmpty()
                        val releaseUrl = intent.getStringExtra(EXTRA_UPDATE_RELEASE_URL).orEmpty()
                        InAppApkInstaller.startUpdateFlow(
                            context = appContext,
                            apkUrl = apkUrl,
                            latestVersion = version,
                            releasePageUrl = releaseUrl,
                            launchedFromBackgroundNotification = true
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_FOLLOW_BACK = "com.example.nocty.ACTION_FOLLOW_BACK"
        const val ACTION_PLAY_SHARED_TRACK = "com.example.nocty.ACTION_PLAY_SHARED_TRACK"
        const val ACTION_JOIN_TWIN = "com.example.nocty.ACTION_JOIN_TWIN"
        const val ACTION_START_IN_APP_UPDATE = "com.example.nocty.ACTION_START_IN_APP_UPDATE"

        const val EXTRA_NOTIFICATION_ID = "extra_notif_id"
        const val EXTRA_SYSTEM_NOTIF_ID = "extra_sys_notif_id"
        const val EXTRA_USER_ID = "extra_user_id"
        const val EXTRA_TRACK_JSON = "extra_track_json"
        const val EXTRA_TWIN_CODE = "extra_twin_code"
        const val EXTRA_DEEP_LINK = "extra_deep_link"
        const val EXTRA_UPDATE_APK_URL = "extra_update_apk_url"
        const val EXTRA_UPDATE_VERSION = "extra_update_version"
        const val EXTRA_UPDATE_RELEASE_URL = "extra_update_release_url"
    }
}
