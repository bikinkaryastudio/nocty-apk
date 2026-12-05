package com.example.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

data class NoctyAppIconOption(
    val key: String,
    val labelId: String,
    val labelEn: String,
    val aliasClassName: String,
    @DrawableRes val previewDrawable: Int,
    val badgeColor: Color
)

object NoctyAppIconCatalog {
    val options: List<NoctyAppIconOption> = listOf(
        NoctyAppIconOption("default", "Satin Klasik", "Classic Satin", "com.example.MainActivityAliasDefault", R.drawable.ic_nocty_launcher, Color(0xFF23252C)),
        NoctyAppIconOption("obsidian", "Obsidian", "Obsidian", "com.example.MainActivityAliasObsidian", R.drawable.ic_launcher_theme_obsidian, Color(0xFF14151A)),
        NoctyAppIconOption("clear_glass", "Clear Glass", "Clear Glass", "com.example.MainActivityAliasClearGlass", R.drawable.ic_launcher_theme_clear_glass, Color(0xFFBBD3EE)),
        NoctyAppIconOption("silver_chrome", "Chrome", "Chrome", "com.example.MainActivityAliasSilverChrome", R.drawable.ic_launcher_theme_silver_chrome, Color(0xFFC5CCD8)),
        NoctyAppIconOption("tahoe_blue", "Tahoe Blue", "Tahoe Blue", "com.example.MainActivityAliasTahoeBlue", R.drawable.ic_launcher_theme_tahoe_blue, Color(0xFF2D7FF9)),
        NoctyAppIconOption("aurora_violet", "Aurora", "Aurora", "com.example.MainActivityAliasAuroraViolet", R.drawable.ic_launcher_theme_aurora_violet, Color(0xFF9E64FF)),
        NoctyAppIconOption("cyber_cyan", "Cyber Cyan", "Cyber Cyan", "com.example.MainActivityAliasCyberCyan", R.drawable.ic_launcher_theme_cyber_cyan, Color(0xFF23E3F7)),
        NoctyAppIconOption("crimson_vinyl", "Crimson", "Crimson", "com.example.MainActivityAliasCrimsonVinyl", R.drawable.ic_launcher_theme_crimson_vinyl, Color(0xFFD9385A)),
        NoctyAppIconOption("emerald_moss", "Emerald", "Emerald", "com.example.MainActivityAliasEmeraldMoss", R.drawable.ic_launcher_theme_emerald_moss, Color(0xFF1CA975)),
        NoctyAppIconOption("gold_sovereign", "Gold", "Gold", "com.example.MainActivityAliasGoldSovereign", R.drawable.ic_launcher_theme_gold_sovereign, Color(0xFFE6BA58)),
        NoctyAppIconOption("rose_quartz", "Rose Quartz", "Rose Quartz", "com.example.MainActivityAliasRoseQuartz", R.drawable.ic_launcher_theme_rose_quartz, Color(0xFFF39EB8)),
        NoctyAppIconOption("indigo_dusk", "Indigo Dusk", "Indigo Dusk", "com.example.MainActivityAliasIndigoDusk", R.drawable.ic_launcher_theme_indigo_dusk, Color(0xFF4758D6)),
        NoctyAppIconOption("sunset_coral", "Sunset Coral", "Sunset Coral", "com.example.MainActivityAliasSunsetCoral", R.drawable.ic_launcher_theme_sunset_coral, Color(0xFFFF785A)),
        NoctyAppIconOption("arctic_ice", "Arctic Ice", "Arctic Ice", "com.example.MainActivityAliasArcticIce", R.drawable.ic_launcher_theme_arctic_ice, Color(0xFF8CDDF9)),
        NoctyAppIconOption("plum_velvet", "Plum Velvet", "Plum Velvet", "com.example.MainActivityAliasPlumVelvet", R.drawable.ic_launcher_theme_plum_velvet, Color(0xFF8D3C7D)),
        NoctyAppIconOption("deep_ocean", "Deep Ocean", "Deep Ocean", "com.example.MainActivityAliasDeepOcean", R.drawable.ic_launcher_theme_deep_ocean, Color(0xFF14527A)),
        NoctyAppIconOption("neon_lime", "Neon Lime", "Neon Lime", "com.example.MainActivityAliasNeonLime", R.drawable.ic_launcher_theme_neon_lime, Color(0xFF9DF24B)),
        NoctyAppIconOption("warm_terracotta", "Terracotta", "Terracotta", "com.example.MainActivityAliasWarmTerracotta", R.drawable.ic_launcher_theme_warm_terracotta, Color(0xFFD86C4A)),
        NoctyAppIconOption("starlight_pearl", "Starlight", "Starlight", "com.example.MainActivityAliasStarlightPearl", R.drawable.ic_launcher_theme_starlight_pearl, Color(0xFFE7E2D8)),
        NoctyAppIconOption("mono_brutalist", "Brutalist", "Brutalist", "com.example.MainActivityAliasMonoBrutalist", R.drawable.ic_launcher_theme_mono_brutalist, Color(0xFF444444))
    )

    fun switchLauncherIcon(context: Context, selectedKey: String) {
        val pm = context.packageManager
        val targetOption = options.firstOrNull { it.key == selectedKey } ?: options.first()
        options.forEach { option ->
            val component = ComponentName(context.packageName, option.aliasClassName)
            val newState = if (option.key == targetOption.key) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching {
                if (pm.getComponentEnabledSetting(component) != newState) {
                    pm.setComponentEnabledSetting(component, newState, PackageManager.DONT_KILL_APP)
                }
            }
        }
    }
}
