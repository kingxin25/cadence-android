package com.cadence.subreminder.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.subreminder.data.CadenceFormat
import com.cadence.subreminder.data.CurrencyUnit
import com.cadence.subreminder.data.EnrichedSubscription
import com.cadence.subreminder.data.UrgencyLevel
import com.cadence.subreminder.ui.theme.LocalCadencePalette

fun presetIcon(presetKey: String): ImageVector = when (presetKey) {
    "apple" -> Icons.Rounded.PhoneIphone
    "ai" -> Icons.Rounded.AutoAwesome
    "icloud" -> Icons.Rounded.Cloud
    "bili" -> Icons.Rounded.LiveTv
    "music" -> Icons.Rounded.MusicNote
    "notion" -> Icons.Rounded.EditNote
    "drive" -> Icons.Rounded.CloudDownload
    else -> Icons.Rounded.Star
}

@Composable
fun ServiceBadge(
    presetKey: String,
    colorHex: Long,
    size: Dp = 36.dp,
    cornerRadius: Dp = 11.dp
) {
    val base = Color(colorHex)
    val darker = Color(
        red = (base.red * 0.82f).coerceIn(0f, 1f),
        green = (base.green * 0.82f).coerceIn(0f, 1f),
        blue = (base.blue * 0.82f).coerceIn(0f, 1f),
        alpha = 1f
    )
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(listOf(base, darker))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = presetIcon(presetKey),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun UrgencyPill(
    text: String,
    urgency: UrgencyLevel,
    showDot: Boolean = false
) {
    val palette = LocalCadencePalette.current
    val fg = palette.urgencyColor(urgency)
    val bg = palette.urgencyBg(urgency)

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
        }
        Text(
            text = text,
            color = fg,
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
fun ManualRenewButton(
    isRenewed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadencePalette.current
    val bg = if (isRenewed) palette.calmBg else palette.accent
    val fg = if (isRenewed) palette.calm else Color.White
    val border = if (isRenewed) BorderStroke(1.dp, palette.calmRing) else null

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = border
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isRenewed) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = if (isRenewed) "已续费" else "续费",
                color = fg,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun FormattedPriceText(
    amount: Double,
    currency: CurrencyUnit,
    unitSuffix: String = "",
    fontSize: TextUnit = 16.sp,
    color: Color = LocalCadencePalette.current.inkPrimary
) {
    val palette = LocalCadencePalette.current
    val numText = CadenceFormat.formatPriceNumber(amount)
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontSize = fontSize * 0.72f,
                    fontWeight = FontWeight.SemiBold,
                    color = color.copy(alpha = 0.72f)
                )
            ) {
                append(currency.symbol)
            }
            withStyle(
                SpanStyle(
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            ) {
                append(numText)
            }
            if (unitSuffix.isNotEmpty()) {
                withStyle(
                    SpanStyle(
                        fontSize = fontSize * 0.62f,
                        fontWeight = FontWeight.Medium,
                        color = palette.inkTertiary
                    )
                ) {
                    append(unitSuffix)
                }
            }
        },
        style = TextStyle(fontFeatureSettings = "tnum")
    )
}

@Composable
fun RenewModeBadge(sub: EnrichedSubscription) {
    val palette = LocalCadencePalette.current
    val (bg, fg) = when {
        sub.isManualRenewed -> palette.calmBg to palette.calm
        sub.isManual -> palette.accentSoft to palette.accent
        else -> palette.hairline to palette.inkSecondary
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 1.5.dp)
    ) {
        Text(
            text = sub.renewType.label,
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
