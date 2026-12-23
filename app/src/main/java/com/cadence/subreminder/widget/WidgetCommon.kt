package com.cadence.subreminder.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.cadence.subreminder.R
import com.cadence.subreminder.data.EnrichedSubscription
import com.cadence.subreminder.data.SubscriptionRepository
import com.cadence.subreminder.data.UrgencyLevel

val PARAM_SUB_ID = ActionParameters.Key<Long>("cadence_sub_id")

class ToggleManualRenewAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val subId = parameters[PARAM_SUB_ID] ?: return
        SubscriptionRepository(context).toggleManualRenew(subId)
    }
}

object WidgetRefreshHelper {
    suspend fun updateAll(context: Context) {
        runCatching { FocusWidget2x2().updateAll(context) }
        runCatching { CompactWidget4x2().updateAll(context) }
        runCatching { PanoramaWidget4x4().updateAll(context) }
    }
}

fun urgencyColorRes(urgency: UrgencyLevel): Int = when (urgency) {
    UrgencyLevel.URGENT -> R.color.widget_urgent
    UrgencyLevel.SOON -> R.color.widget_soon
    UrgencyLevel.CALM -> R.color.widget_calm
}

fun urgencyPillBgRes(urgency: UrgencyLevel): Int = when (urgency) {
    UrgencyLevel.URGENT -> R.drawable.widget_pill_urgent
    UrgencyLevel.SOON -> R.drawable.widget_pill_soon
    UrgencyLevel.CALM -> R.drawable.widget_pill_calm
}

@Composable
fun WidgetServiceBadge(
    sub: EnrichedSubscription,
    sizeDp: Dp = 26.dp,
    fontSizeSp: Int = 12
) {
    Box(
        modifier = GlanceModifier
            .size(sizeDp)
            .background(Color(sub.entity.colorHex))
            .cornerRadius(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = sub.preset.badgeChar,
            style = TextStyle(
                color = ColorProvider(Color.White),
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
fun WidgetUrgencyOrRenewPill(sub: EnrichedSubscription) {
    if (sub.isManual) {
        val bgRes = if (sub.isManualRenewed) R.drawable.widget_pill_calm else R.drawable.widget_pill_action
        val textColor = if (sub.isManualRenewed) ColorProvider(R.color.widget_calm) else ColorProvider(Color.White)
        val label = if (sub.isManualRenewed) "✓ 已续费" else "续费"
        Box(
            modifier = GlanceModifier
                .background(ImageProvider(bgRes))
                .padding(horizontal = 9.dp, vertical = 3.dp)
                .clickable(
                    actionRunCallback<ToggleManualRenewAction>(
                        actionParametersOf(PARAM_SUB_ID to sub.entity.id)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = TextStyle(
                    color = textColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    } else {
        Box(
            modifier = GlanceModifier
                .background(ImageProvider(urgencyPillBgRes(sub.urgency)))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = sub.remainText,
                style = TextStyle(
                    color = ColorProvider(urgencyColorRes(sub.urgency)),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}
