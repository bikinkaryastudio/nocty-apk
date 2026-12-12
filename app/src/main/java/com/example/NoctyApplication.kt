package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.system.NoctySystemNotificationManager
import com.example.system.NoctyWorkSchedulers
import com.vanniktech.emoji.EmojiManager
import com.vanniktech.emoji.ios.IosEmojiProvider

class NoctyApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        runCatching {
            EmojiManager.install(IosEmojiProvider())
        }
        ensurePlaybackNotificationChannel()
        NoctySystemNotificationManager.ensureChannels(this)
        NoctyWorkSchedulers.schedulePeriodicWorkers(this)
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
