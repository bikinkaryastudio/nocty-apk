package com.example.ui.components

import android.content.Context
import android.graphics.Color as AndroidColor
import android.text.Editable
import android.text.TextWatcher
import android.util.LruCache
import android.util.TypedValue
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import com.example.ui.theme.NoctyTheme
import com.vanniktech.emoji.Emoji
import com.vanniktech.emoji.EmojiEditText
import com.vanniktech.emoji.EmojiManager
import com.vanniktech.emoji.emojiInformation
import com.vanniktech.emoji.ios.IosEmojiProvider

object NoctyIosEmojiCache {
    private val provider: IosEmojiProvider by lazy { IosEmojiProvider() }
    private val cache = LruCache<String, ImageBitmap>(180)
    @Volatile
    private var installed = false

    fun ensureInstalled() {
        if (!installed) {
            synchronized(this) {
                if (!installed) {
                    runCatching { EmojiManager.install(provider) }
                    installed = true
                }
            }
        }
    }

    fun getBitmap(context: Context, emoji: Emoji): ImageBitmap? {
        ensureInstalled()
        cache.get(emoji.unicode)?.let { return it }
        return runCatching {
            val drawable = provider.getDrawable(emoji, context)
            val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(160) ?: 128
            val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(160) ?: 128
            val imageBitmap = drawable.toBitmap(width = width, height = height).asImageBitmap()
            cache.put(emoji.unicode, imageBitmap)
            imageBitmap
        }.getOrNull()
    }
}

@Composable
fun IosEmojiText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true
) {
    val context = LocalContext.current
    val emojiRanges = remember(text) {
        NoctyIosEmojiCache.ensureInstalled()
        runCatching { text.emojiInformation().emojiRanges.sortedBy { it.range.first } }.getOrDefault(emptyList())
    }

    val effectiveStyle = style.merge(
        TextStyle(
            color = color,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            fontSize = fontSize,
            textAlign = textAlign ?: TextAlign.Unspecified
        )
    )

    if (emojiRanges.isEmpty()) {
        Text(
            text = text,
            modifier = modifier,
            style = effectiveStyle,
            maxLines = maxLines,
            overflow = overflow,
            softWrap = softWrap
        )
        return
    }

    val resolvedSp = when {
        fontSize != TextUnit.Unspecified && fontSize.isSp -> fontSize.value
        style.fontSize != TextUnit.Unspecified && style.fontSize.isSp -> style.fontSize.value
        else -> 14f
    }
    val emojiPlaceholderSize = (resolvedSp * 1.15f).sp

    val (annotated, inlineContent) = remember(text, emojiRanges, emojiPlaceholderSize) {
        val inlineMap = mutableMapOf<String, InlineTextContent>()
        val built = buildAnnotatedString {
            var cursor = 0
            emojiRanges.forEachIndexed { idx, rangeObj ->
                val start = rangeObj.range.first.coerceIn(cursor, text.length)
                val endExclusive = (rangeObj.range.last + 1).coerceIn(start, text.length)
                if (start > cursor) {
                    append(text.substring(cursor, start))
                }
                val alt = text.substring(start, endExclusive)
                val bitmap = NoctyIosEmojiCache.getBitmap(context, rangeObj.emoji)
                if (bitmap != null) {
                    val key = "ios_emoji_$idx"
                    appendInlineContent(id = key, alternateText = alt)
                    inlineMap[key] = InlineTextContent(
                        Placeholder(
                            width = emojiPlaceholderSize,
                            height = emojiPlaceholderSize,
                            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                        )
                    ) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = alt,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    append(alt)
                }
                cursor = endExclusive
            }
            if (cursor < text.length) {
                append(text.substring(cursor))
            }
        }
        built to inlineMap
    }

    Text(
        text = annotated,
        inlineContent = inlineContent,
        modifier = modifier,
        style = effectiveStyle,
        maxLines = maxLines,
        overflow = overflow,
        softWrap = softWrap
    )
}

@Composable
fun IosEmojiSingleGlyph(
    emoji: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap = remember(emoji) {
        NoctyIosEmojiCache.ensureInstalled()
        val match = runCatching { emoji.emojiInformation().emojiRanges.firstOrNull() }.getOrNull()
        match?.let { NoctyIosEmojiCache.getBitmap(context, it.emoji) }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = emoji,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size)
        )
    } else {
        Text(
            text = emoji,
            fontSize = (size.value * 0.78f).sp,
            modifier = modifier
        )
    }
}

@Composable
fun IosEmojiInputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    prefix: String? = null,
    maxLines: Int = 1,
    shape: Shape = RoundedCornerShape(16.dp),
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null
) {
    val colors = NoctyTheme.colors
    val textArgb = colors.textPrimary.toArgb()
    val hintArgb = colors.textSecondary.copy(alpha = 0.65f).toArgb()
    val singleLine = maxLines == 1
    val latestOnValueChange = androidx.compose.runtime.rememberUpdatedState(onValueChange)
    val latestOnImeAction = androidx.compose.runtime.rememberUpdatedState(onImeAction)

    val androidIme = when (imeAction) {
        ImeAction.Search -> EditorInfo.IME_ACTION_SEARCH
        ImeAction.Send -> EditorInfo.IME_ACTION_SEND
        ImeAction.Next -> EditorInfo.IME_ACTION_NEXT
        else -> EditorInfo.IME_ACTION_DONE
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (colors.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f))
                .border(1.dp, colors.glassBorderMid, shape)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
            ) {
                if (!prefix.isNullOrEmpty()) {
                    Text(
                        text = prefix,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                }

                AndroidView(
                    factory = { ctx ->
                        NoctyIosEmojiCache.ensureInstalled()
                        EmojiEditText(ctx).apply {
                            background = null
                            setBackgroundColor(AndroidColor.TRANSPARENT)
                            setPadding(0, 0, 0, 0)
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                            setEmojiSize((20f * ctx.resources.displayMetrics.scaledDensity).toInt(), false)
                            setTextColor(textArgb)
                            setHintTextColor(hintArgb)
                            this.hint = placeholder
                            this.isSingleLine = singleLine
                            this.maxLines = maxLines
                            this.gravity = if (singleLine) {
                                Gravity.CENTER_VERTICAL or Gravity.START
                            } else {
                                Gravity.TOP or Gravity.START
                            }
                            this.imeOptions = androidIme

                            val updatingFlag = BooleanArray(1)
                            setTag(updatingFlag)
                            setText(value)
                            setSelection(text?.length ?: 0)

                            addTextChangedListener(object : TextWatcher {
                                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                                override fun afterTextChanged(s: Editable?) {
                                    if (!updatingFlag[0]) {
                                        latestOnValueChange.value(s?.toString().orEmpty())
                                    }
                                }
                            })

                            setOnEditorActionListener { _, actionId, _ ->
                                val handler = latestOnImeAction.value
                                if (actionId == androidIme || actionId == EditorInfo.IME_ACTION_DONE ||
                                    actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_SEARCH
                                ) {
                                    handler?.invoke()
                                    handler != null
                                } else {
                                    false
                                }
                            }
                        }
                    },
                    update = { editText ->
                        editText.setTextColor(textArgb)
                        editText.setHintTextColor(hintArgb)
                        if (editText.hint?.toString() != placeholder) {
                            editText.hint = placeholder
                        }
                        val updatingFlag = editText.tag as? BooleanArray
                        if (editText.text?.toString() != value) {
                            updatingFlag?.set(0, true)
                            editText.setText(value)
                            editText.setSelection(value.length)
                            updatingFlag?.set(0, false)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
