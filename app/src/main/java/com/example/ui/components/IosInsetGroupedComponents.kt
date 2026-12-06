package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalNoctyStrings
import com.example.ui.theme.NoctyPalette
import com.example.ui.theme.NoctyTheme

@Composable
fun IosCenteredTopBar(
    title: String,
    onBack: () -> Unit,
    backTag: String = "ios_top_back_button",
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalNoctyStrings.current
    val colors = NoctyTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack)
                .testTag(backTag),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.pillBackground)
                    .border(0.8.dp, colors.glassBorderMid, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = strings.back,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 56.dp)
        )

        if (trailingContent != null) {
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                trailingContent()
            }
        }
    }
}

@Composable
fun IosSectionHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = NoctyTheme.colors
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp
        ),
        color = colors.textSecondary.copy(alpha = 0.85f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp)
    )
}

@Composable
fun IosInsetGroupedContainer(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    LiquidGlassSurface(
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun IosInsetGroupedNavRow(
    icon: ImageVector,
    title: String,
    valueText: String? = null,
    onClick: () -> Unit,
    accentTint: Color? = null,
    titleTint: Color? = null,
    badgeText: String? = null,
    showChevron: Boolean = true,
    showDivider: Boolean = true,
    testTag: String? = null
) {
    val colors = NoctyTheme.colors
    val rowMod = Modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
        .clickable(onClick = onClick)
        .let { m -> if (testTag != null) m.testTag(testTag) else m }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = rowMod.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentTint ?: colors.textPrimary.copy(alpha = 0.88f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = titleTint ?: colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = NoctyPalette.SuccessMint.copy(alpha = 0.20f),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = NoctyPalette.SuccessMint,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            if (!valueText.isNullOrBlank()) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = if (showChevron) 4.dp else 0.dp)
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textSecondary.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = colors.glassBorderMid.copy(alpha = 0.50f),
                modifier = Modifier.padding(start = 52.dp)
            )
        }
    }
}

@Composable
fun IosInsetGroupedToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onRowLabelClick: (() -> Unit)? = null,
    accentTint: Color? = null,
    badgeText: String? = null,
    badgeGranted: Boolean = true,
    showDivider: Boolean = true,
    testTag: String? = null
) {
    val colors = NoctyTheme.colors
    val rowClick = onRowLabelClick ?: { onCheckedChange(!checked) }
    val rowMod = Modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
        .clickable(onClick = rowClick)
        .let { m -> if (testTag != null) m.testTag(testTag) else m }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = rowMod.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentTint ?: colors.textPrimary.copy(alpha = 0.88f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badgeText.isNullOrBlank()) {
                    val bColor = if (badgeGranted) Color(0xFF34C759) else NoctyPalette.WarmAmberGlow
                    Surface(
                        shape = CircleShape,
                        color = bColor.copy(alpha = 0.16f),
                        border = BorderStroke(0.7.dp, bColor.copy(alpha = 0.40f))
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = bColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            NoctyGlassSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = colors.glassBorderMid.copy(alpha = 0.50f),
                modifier = Modifier.padding(start = 52.dp)
            )
        }
    }
}
