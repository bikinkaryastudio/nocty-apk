package com.example.system

import android.annotation.SuppressLint
import android.os.Build

data class DeviceIslandInfo(
    val manufacturer: String,
    val model: String,
    val osSkinName: String,
    val hasNativeDynamicIsland: Boolean,
    val badgeId: String,
    val badgeEn: String
)

/**
 * Automatically inspects Android hardware & ROM system properties (HyperOS, MIUI, ColorOS,
 * OxygenOS, Realme UI, OriginOS, One UI 7+, Android 16 Live Updates) to determine whether
 * the device natively provides a Dynamic Island / Live Alerts capsule.
 */
object DeviceCapabilityDetector {

    @SuppressLint("PrivateApi")
    private fun getSystemProperty(key: String): String {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java, String::class.java)
            (method.invoke(null, key, "") as? String).orEmpty().trim()
        }.getOrDefault("")
    }

    fun detect(): DeviceIslandInfo {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val brand = Build.BRAND.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val mLower = "$manufacturer $brand".lowercase()

        val miuiName = getSystemProperty("ro.miui.ui.version.name")
        val hyperOsName = getSystemProperty("ro.miui.os.version.name")
        val oppoRom = getSystemProperty("ro.build.version.opporom")
        val oplusRom = getSystemProperty("ro.build.version.oplusrom")
        val realmeUi = getSystemProperty("ro.build.version.realmeui")
        val vivoOs = getSystemProperty("ro.vivo.os.version")
        val oneUiVersion = getSystemProperty("ro.build.version.oneui").toIntOrNull() ?: 0

        return when {
            hyperOsName.isNotBlank() || (miuiName.isNotBlank() && mLower.contains("xiaomi")) ||
                mLower.contains("xiaomi") || mLower.contains("redmi") || mLower.contains("poco") -> {
                val isHyper = hyperOsName.isNotBlank() || miuiName.contains("V816", ignoreCase = true) ||
                    Build.VERSION.SDK_INT >= 34
                val skin = if (isHyper) "Xiaomi HyperOS" else "MIUI $miuiName".trim()
                DeviceIslandInfo(
                    manufacturer = manufacturer.ifBlank { "Xiaomi" },
                    model = model,
                    osSkinName = skin,
                    hasNativeDynamicIsland = isHyper,
                    badgeId = if (isHyper) {
                        "$skin mendukung Dynamic Island / Live Alerts bawaan OS via MediaSession"
                    } else {
                        "$skin terdeteksi — kontrol audio tampil di panel notifikasi MediaStyle & layar kunci"
                    },
                    badgeEn = if (isHyper) {
                        "$skin natively supports Dynamic Island / Live Alerts via MediaSession"
                    } else {
                        "$skin detected — audio controls appear in standard MediaStyle notification & lock screen"
                    }
                )
            }

            oppoRom.isNotBlank() || oplusRom.isNotBlank() || realmeUi.isNotBlank() ||
                mLower.contains("oppo") || mLower.contains("oneplus") || mLower.contains("realme") -> {
                val skin = when {
                    mLower.contains("oneplus") -> "OxygenOS"
                    mLower.contains("realme") || realmeUi.isNotBlank() -> "Realme UI"
                    else -> "ColorOS"
                }
                val hasFluidCloud = Build.VERSION.SDK_INT >= 34
                DeviceIslandInfo(
                    manufacturer = manufacturer.ifBlank { "OPPO" },
                    model = model,
                    osSkinName = skin,
                    hasNativeDynamicIsland = hasFluidCloud,
                    badgeId = if (hasFluidCloud) {
                        "$skin mendukung Live Capsule / Alerts bawaan OS via MediaSession"
                    } else {
                        "$skin terdeteksi — kontrol audio tampil di panel notifikasi MediaStyle & layar kunci"
                    },
                    badgeEn = if (hasFluidCloud) {
                        "$skin natively supports Live Alerts via MediaSession"
                    } else {
                        "$skin detected — audio controls appear in standard MediaStyle notification & lock screen"
                    }
                )
            }

            vivoOs.isNotBlank() || mLower.contains("vivo") || mLower.contains("iqoo") -> {
                val hasOriginIsland = Build.VERSION.SDK_INT >= 34
                DeviceIslandInfo(
                    manufacturer = manufacturer.ifBlank { "vivo" },
                    model = model,
                    osSkinName = "OriginOS / FuntouchOS",
                    hasNativeDynamicIsland = hasOriginIsland,
                    badgeId = if (hasOriginIsland) {
                        "Perangkat mendukung Origin Island bawaan OS via MediaSession"
                    } else {
                        "OriginOS terdeteksi — kontrol audio tampil di panel notifikasi MediaStyle & layar kunci"
                    },
                    badgeEn = if (hasOriginIsland) {
                        "Device natively supports Origin Island via MediaSession"
                    } else {
                        "OriginOS detected — audio controls appear in standard MediaStyle notification & lock screen"
                    }
                )
            }

            oneUiVersion >= 70000 -> {
                DeviceIslandInfo(
                    manufacturer = manufacturer.ifBlank { "Samsung" },
                    model = model,
                    osSkinName = "Samsung One UI 7+",
                    hasNativeDynamicIsland = true,
                    badgeId = "One UI 7+ mendukung Now Bar bawaan OS via MediaSession",
                    badgeEn = "One UI 7+ natively supports Now Bar via MediaSession"
                )
            }

            Build.VERSION.SDK_INT >= 36 -> {
                DeviceIslandInfo(
                    manufacturer = manufacturer.ifBlank { "Android" },
                    model = model,
                    osSkinName = "Android 16 Live Updates",
                    hasNativeDynamicIsland = true,
                    badgeId = "Android 16 mendukung Live Updates bawaan OS via MediaSession",
                    badgeEn = "Android 16 natively supports Live Updates via MediaSession"
                )
            }

            else -> {
                DeviceIslandInfo(
                    manufacturer = manufacturer.ifBlank { "Android" },
                    model = model,
                    osSkinName = "Android ${Build.VERSION.RELEASE}",
                    hasNativeDynamicIsland = false,
                    badgeId = "Android standar — kontrol media resmi melalui notifikasi MediaStyle & layar kunci",
                    badgeEn = "Standard Android — official media controls via MediaStyle notification & lock screen"
                )
            }
        }
    }

    fun isBatteryUnrestricted(context: android.content.Context): Boolean {
        return runCatching {
            val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        }.getOrDefault(false)
    }

    fun openOemBatterySettings(context: android.content.Context) {
        val mLower = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        val candidates = buildList {
            when {
                mLower.contains("xiaomi") || mLower.contains("redmi") || mLower.contains("poco") -> {
                    add(
                        android.content.Intent().setComponent(
                            android.content.ComponentName(
                                "com.miui.securitycenter",
                                "com.miui.permcenter.autostart.AutoStartManagementActivity"
                            )
                        )
                    )
                }
                mLower.contains("oppo") || mLower.contains("realme") || mLower.contains("oneplus") -> {
                    add(
                        android.content.Intent().setComponent(
                            android.content.ComponentName(
                                "com.coloros.safecenter",
                                "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                            )
                        )
                    )
                }
                mLower.contains("vivo") || mLower.contains("iqoo") -> {
                    add(
                        android.content.Intent().setComponent(
                            android.content.ComponentName(
                                "com.iqoo.secure",
                                "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"
                            )
                        )
                    )
                }
                mLower.contains("samsung") -> {
                    add(
                        android.content.Intent().setComponent(
                            android.content.ComponentName(
                                "com.samsung.android.lool",
                                "com.samsung.android.sm.battery.ui.BatteryActivity"
                            )
                        )
                    )
                }
            }
            add(android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            add(
                android.content.Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:${context.packageName}")
                )
            )
        }
        for (intent in candidates) {
            val launched = runCatching {
                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }.isSuccess
            if (launched) return
        }
    }
}
