package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.CoupleStreakState
import com.example.data.model.NoctyStreakState
import com.example.data.model.StreakTier
import com.example.data.model.StreakVisualMood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun renderStreakCardBitmap9x16(
    context: Context,
    streakState: NoctyStreakState,
    coupleState: CoupleStreakState?,
    username: String,
    isIndonesian: Boolean
): Bitmap = withContext(Dispatchers.IO) {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val jakartaBold = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) }.getOrNull()
        ?: Typeface.DEFAULT_BOLD
    val jakartaSemi = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_semibold) }.getOrNull()
        ?: Typeface.DEFAULT_BOLD
    val mono = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
        ?: Typeface.MONOSPACE

    val isCouple = coupleState != null && coupleState.isPaired
    val displayCount = if (isCouple) coupleState.count else streakState.count
    val displayTier = if (isCouple) coupleState.effectiveTier else streakState.tier
    val mood = if (isCouple) {
        if (coupleState.count <= 0 && !coupleState.bothLitToday) StreakVisualMood.EXTINGUISHED else StreakVisualMood.NORMAL
    } else {
        streakState.visualMood
    }

    val tierMainArgb = when (mood) {
        StreakVisualMood.FROZEN -> 0xFF7DD3FC.toInt()
        StreakVisualMood.EXTINGUISHED -> 0xFF64748B.toInt()
        else -> displayTier.mainColor.toArgb()
    }
    val tierCoreArgb = when (mood) {
        StreakVisualMood.FROZEN -> 0xFFE0F2FE.toInt()
        StreakVisualMood.EXTINGUISHED -> 0xFF94A3B8.toInt()
        else -> displayTier.coreColor.toArgb()
    }
    val tierGlowArgb = when (mood) {
        StreakVisualMood.FROZEN -> 0xFF38BDF8.toInt()
        StreakVisualMood.EXTINGUISHED -> 0xFF334155.toInt()
        else -> displayTier.glowColor.toArgb()
    }

    // Obsidian Dark Background (#07070A)
    canvas.drawColor(0xFF07070A.toInt())

    // Ambient Tier Glow
    val glowAlpha = if (mood == StreakVisualMood.EXTINGUISHED) 40 else 115
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            w * 0.5f,
            h * 0.34f,
            560f,
            Color.argb(glowAlpha, Color.red(tierGlowArgb), Color.green(tierGlowArgb), Color.blue(tierGlowArgb)),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(w * 0.5f, h * 0.34f, 560f, glowPaint)

    if (displayTier.secondaryGlowColor != null && mood == StreakVisualMood.NORMAL) {
        val sec = displayTier.secondaryGlowColor.toArgb()
        val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.34f,
                h * 0.28f,
                420f,
                Color.argb(72, Color.red(sec), Color.green(sec), Color.blue(sec)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.34f, h * 0.28f, 420f, secPaint)
    }

    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(190, 226, 232, 240)
        textSize = 30f
        typeface = mono
        textAlign = Paint.Align.CENTER
    }
    val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 32f
        typeface = jakartaSemi
        textAlign = Paint.Align.CENTER
    }

    val headerLabel = if (isCouple) {
        "NOCTY COUPLE STREAK · @$username & @${coupleState.partnerUsername}"
    } else {
        "NOCTY STREAK · @$username"
    }
    canvas.drawText(headerLabel, w * 0.5f, 150f, labelPaint)

    // Tier pill
    val pillText = "TIER ${displayTier.tierNumber} · ${displayTier.title.uppercase()}"
    val pillW = 460f
    val pillRect = RectF(w * 0.5f - pillW * 0.5f, 200f, w * 0.5f + pillW * 0.5f, 272f)
    canvas.drawRoundRect(pillRect, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(38, 255, 255, 255)
    })
    canvas.drawRoundRect(pillRect, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(95, Color.red(tierMainArgb), Color.green(tierMainArgb), Color.blue(tierMainArgb))
    })
    canvas.drawText(pillText, w * 0.5f, 248f, pillTextPaint)

    // Vector Flame Mascot Illustration on Canvas
    drawExportFlameMascot(
        canvas = canvas,
        cx = w * 0.5f,
        cy = 600f,
        scale = 2.0f,
        mainColor = tierMainArgb,
        coreColor = tierCoreArgb,
        tier = displayTier,
        mood = mood
    )

    // Count Hero Number
    val countPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (mood == StreakVisualMood.EXTINGUISHED) Color.argb(180, 148, 163, 184) else tierMainArgb
        textSize = 188f
        typeface = jakartaBold
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(displayCount.toString(), w * 0.5f, 1020f, countPaint)

    // Flanked horizontal dividers + subtitle
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(64, 255, 255, 255)
        strokeWidth = 2.5f
    }
    canvas.drawLine(140f, 1076f, 350f, 1076f, linePaint)
    canvas.drawLine(w - 350f, 1076f, w - 140f, 1076f, linePaint)

    val subTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 42f
        typeface = jakartaBold
        textAlign = Paint.Align.CENTER
    }
    val subtitle = when {
        isCouple && isIndonesian -> "Hari Beruntun Bersama"
        isCouple -> "Days Together"
        isIndonesian -> "Hari Beruntun"
        else -> "Day Streak"
    }
    canvas.drawText(subtitle, w * 0.5f, 1090f, subTitlePaint)

    // Glass container for 7-day progress or couple summary
    val cardRect = RectF(90f, 1185f, w - 90f, 1620f)
    canvas.drawRoundRect(cardRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(18, 255, 255, 255)
    })
    canvas.drawRoundRect(cardRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
        color = Color.argb(46, 255, 255, 255)
    })

    if (!isCouple) {
        val dayLabels = if (isIndonesian) listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
        else listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val dayTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 226, 232, 240)
            textSize = 28f
            typeface = jakartaSemi
            textAlign = Paint.Align.CENTER
        }
        val startX = 185f
        val stepX = (w - 370f) / 6f
        dayLabels.forEachIndexed { idx, label ->
            val x = startX + idx * stepX
            val active = streakState.weekDaysActive.getOrElse(idx) { false }
            val frozen = streakState.weekDaysFrozen.getOrElse(idx) { false }
            val dotColor = when {
                active -> tierMainArgb
                frozen -> 0xFF7DD3FC.toInt()
                else -> Color.argb(30, 255, 255, 255)
            }
            canvas.drawCircle(x, 1280f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor })
            canvas.drawText(label, x, 1360f, dayTextPaint)
        }

        // 3 metrics inside card
        val statValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            typeface = jakartaBold
            textAlign = Paint.Align.CENTER
        }
        val statLblPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(165, 203, 213, 225)
            textSize = 26f
            typeface = jakartaSemi
            textAlign = Paint.Align.CENTER
        }
        val metrics = listOf(
            Triple("${streakState.longest}h", if (isIndonesian) "Terpanjang" else "Longest", w * 0.25f),
            Triple("${streakState.totalDays}h", if (isIndonesian) "Total Hari" else "Total Days", w * 0.50f),
            Triple("${streakState.recoveriesLeft}/3", if (isIndonesian) "Sisa Freeze" else "Freezes Left", w * 0.75f)
        )
        metrics.forEach { (v, l, mx) ->
            canvas.drawText(v, mx, 1495f, statValPaint)
            canvas.drawText(l, mx, 1545f, statLblPaint)
        }
    } else {
        val partnerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = jakartaBold
            textAlign = Paint.Align.CENTER
        }
        val subCouplePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 203, 213, 225)
            textSize = 30f
            typeface = jakartaSemi
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "@$username  ×  @${coupleState.partnerUsername}",
            w * 0.5f,
            1320f,
            partnerPaint
        )
        val statusMsg = when {
            coupleState.bothLitToday && isIndonesian -> "Api Couple Menyala Hari Ini"
            coupleState.bothLitToday -> "Couple Flame Lit Today"
            isIndonesian -> "Putar 1 lagu masing-masing setiap hari"
            else -> "Play 1 track each day together"
        }
        canvas.drawText(statusMsg, w * 0.5f, 1405f, subCouplePaint)
        canvas.drawText(
            "${if (isIndonesian) "Terpanjang" else "Longest"}: ${coupleState.longest} ${if (isIndonesian) "Hari" else "Days"}",
            w * 0.5f,
            1515f,
            subCouplePaint.apply { color = tierCoreArgb }
        )
    }

    canvas.drawText("NOCTY AUDIO · nocty-official.galleryarkan.my.id", w * 0.5f, 1790f, labelPaint)
    bmp
}

private fun drawExportFlameMascot(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    scale: Float,
    mainColor: Int,
    coreColor: Int,
    tier: StreakTier,
    mood: StreakVisualMood
) {
    val s = scale
    val outerPath = Path().apply {
        moveTo(cx, cy - 135f * s)
        cubicTo(cx + 85f * s, cy - 45f * s, cx + 100f * s, cy + 55f * s, cx, cy + 125f * s)
        cubicTo(cx - 100f * s, cy + 55f * s, cx - 85f * s, cy - 45f * s, cx, cy - 135f * s)
        close()
    }
    val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        if (tier == StreakTier.NOCTY_AURORA && mood == StreakVisualMood.NORMAL) {
            shader = LinearGradient(
                cx - 90f * s, cy - 120f * s,
                cx + 90f * s, cy + 120f * s,
                intArrayOf(0xFF38BDF8.toInt(), 0xFFA855F7.toInt(), 0xFFFB7185.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        } else {
            color = mainColor
        }
        if (mood == StreakVisualMood.EXTINGUISHED) alpha = 95
    }
    canvas.drawPath(outerPath, outerPaint)

    val corePath = Path().apply {
        moveTo(cx, cy - 45f * s)
        cubicTo(cx + 46f * s, cy + 5f * s, cx + 56f * s, cy + 68f * s, cx, cy + 110f * s)
        cubicTo(cx - 56f * s, cy + 68f * s, cx - 46f * s, cy + 5f * s, cx, cy - 45f * s)
        close()
    }
    canvas.drawPath(corePath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = coreColor
        if (mood == StreakVisualMood.EXTINGUISHED) alpha = 90
    })

    // Cute eyes + smile
    val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (mood == StreakVisualMood.EXTINGUISHED) 0xFFE2E8F0.toInt() else 0xFF141118.toInt()
        strokeWidth = 6f * s
        strokeCap = Paint.Cap.ROUND
    }
    if (mood == StreakVisualMood.EXTINGUISHED) {
        canvas.drawLine(cx - 34f * s, cy + 18f * s, cx - 14f * s, cy + 18f * s, eyePaint)
        canvas.drawLine(cx + 14f * s, cy + 18f * s, cx + 34f * s, cy + 18f * s, eyePaint)
    } else {
        canvas.drawCircle(cx - 24f * s, cy + 16f * s, 8f * s, eyePaint)
        canvas.drawCircle(cx + 24f * s, cy + 16f * s, 8f * s, eyePaint)
        val smilePath = Path().apply {
            moveTo(cx - 14f * s, cy + 36f * s)
            quadTo(cx, cy + 52f * s, cx + 14f * s, cy + 36f * s)
        }
        canvas.drawPath(smilePath, Paint(eyePaint).apply { style = Paint.Style.STROKE })
    }

    if (mood == StreakVisualMood.FROZEN) {
        val cubeRect = RectF(cx - 110f * s, cy - 110f * s, cx + 110f * s, cy + 125f * s)
        canvas.drawRoundRect(cubeRect, 28f * s, 28f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 125, 211, 252)
        })
        canvas.drawRoundRect(cubeRect, 28f * s, 28f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f * s
            color = 0xFFBAE6FD.toInt()
        })
    }
}
