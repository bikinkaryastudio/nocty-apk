package com.example

import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.example.player.NoctyOverlayStateBridge
import com.example.system.NoctySystemNotificationManager
import com.example.system.NoctyWorkSchedulers
import com.vanniktech.emoji.EmojiManager
import com.vanniktech.emoji.ios.IosEmojiProvider

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NoctyApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var startedActivityCount = 0
    private val backgroundRunnable = Runnable {
        if (startedActivityCount == 0) {
            NoctyOverlayStateBridge.setAppInForeground(false)
        }
    }

    override fun onCreate() {
        super.onCreate()
        registerAppForegroundLifecycleTracker()
        appScope.launch {
            runCatching {
                EmojiManager.install(IosEmojiProvider())
            }
            ensurePlaybackNotificationChannel()
            NoctySystemNotificationManager.ensureChannels(this@NoctyApplication)
            NoctyWorkSchedulers.schedulePeriodicWorkers(this@NoctyApplication)
        }
    }

    private fun registerAppForegroundLifecycleTracker() {
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

            override fun onActivityStarted(activity: Activity) {
                mainHandler.removeCallbacks(backgroundRunnable)
                startedActivityCount += 1
                NoctyOverlayStateBridge.setAppInForeground(true)
            }

            override fun onActivityResumed(activity: Activity) {
                mainHandler.removeCallbacks(backgroundRunnable)
                NoctyOverlayStateBridge.setAppInForeground(true)
            }

            override fun onActivityPaused(activity: Activity) = Unit

            override fun onActivityStopped(activity: Activity) {
                startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                if (startedActivityCount == 0 && !activity.isChangingConfigurations) {
                    mainHandler.removeCallbacks(backgroundRunnable)
                    mainHandler.postDelayed(backgroundRunnable, 150L)
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    private fun ensurePlaybackNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(PLAYBACK_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    PLAYBACK_CHANNEL_ID,
                    getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.notification_channel_description)
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        const val PLAYBACK_CHANNEL_ID = "nocty_playback_channel"
    }
}
