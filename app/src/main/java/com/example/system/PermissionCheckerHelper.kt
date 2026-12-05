package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.data.local.LocalAudioScanner
import com.example.player.NoctyAccessibilityHelper

data class NoctyPermissionStatus(
    val notificationGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val overlayGranted: Boolean,
    val accessibilityGranted: Boolean,
    val audioScanGranted: Boolean,
    val recordAudioGranted: Boolean
) {
    val coreGrantedCount: Int
        get() = listOf(
            notificationGranted,
            overlayGranted,
            audioScanGranted,
            batteryUnrestricted
        ).count { it }
}

/**
 * Single source of truth for OS permission state checks and system settings launchers.
 */
object PermissionCheckerHelper {

    fun checkAll(context: Context): NoctyPermissionStatus {
        return NoctyPermissionStatus(
            notificationGranted = isNotificationGranted(context),
            batteryUnrestricted = isBatteryOptimizationIgnored(context),
            overlayGranted = canDrawOverlays(context),
            accessibilityGranted = NoctyAccessibilityHelper.isServiceEnabled(context),
            audioScanGranted = LocalAudioScanner.hasAudioScanPermission(context),
            recordAudioGranted = isRecordAudioGranted(context)
        )
    }

    fun isNotificationGranted(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val channelEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)
        return runtimeGranted && channelEnabled
    }

    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        return runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        }.getOrDefault(true)
    }

    fun canDrawOverlays(context: Context): Boolean {
        return runCatching {
            Settings.canDrawOverlays(context)
        }.getOrDefault(false)
    }

    fun isRecordAudioGranted(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("BatteryLife")
    fun openBatteryOptimizationPrompt(context: Context) {
        val direct = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val launchedDirect = runCatching {
            context.startActivity(direct)
        }.isSuccess
        if (!launchedDirect) {
            DeviceCapabilityDetector.openOemBatterySettings(context)
        }
    }

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
