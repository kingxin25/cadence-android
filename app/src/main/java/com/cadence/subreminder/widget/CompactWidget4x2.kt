package com.cadence.subreminder.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.cadence.subreminder.MainActivity
import com.cadence.subreminder.R
import com.cadence.subreminder.data.CadenceFormat
import com.cadence.subreminder.data.EnrichedSubscription
import com.cadence.subreminder.data.SubscriptionRepository

class CompactWidget4x2 : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val subs = SubscriptionRepository(context).getEnrichedNow()
        provideContent {
            CompactWidget4x2Content(subs)
        }
    }
}

class CompactWidget4x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactWidget4x2()
}

@Composable
private fun CompactWidget4x2Content(subs: List<EnrichedSubscription>) {
    val top3 = subs.take(3)
    val next30Rmb = subs
        .filter { it.daysLeft <= 30 && !it.isManualRenewed }
        .sumOf { it.priceCny }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_surface))
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 15.dp, vertical = 12.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Header Strip
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(7.dp)
                        .background(ImageProvider(R.drawable.widget_dot_accent))
                ) {}
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = "近期续费清单",
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_ink_secondary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "30天待付 ${CadenceFormat.formatRmb(next30Rmb)}",
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_ink_primary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            if (top3.isEmpty()) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "暂无近期订阅",
                        style = TextStyle(
                            color = ColorProvider(R.color.widget_ink_tertiary),
                            fontSize = 12.sp
                        )
                    )
                }
            } else {
                top3.forEachIndexed { idx, sub ->
                    if (idx > 0) {
                        Box(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .height(0.75.dp)
                                .background(ColorProvider(R.color.widget_divider))
                        ) {}
                    }
                    CompactQueueRow(sub = sub, modifier = GlanceModifier.defaultWeight())
                }
            }
        }
    }
}

@Composable
private fun CompactQueueRow(
    sub: EnrichedSubscription,
    modifier: GlanceModifier = GlanceModifier
) {
    val subLine = if (sub.isManual) {
        val status = if (sub.isManualRenewed) "手动已续" else "${sub.remainText} · 手动"
        "${CadenceFormat.formatMonthDay(sub.effectiveDueDate)} · $status"
    } else {
        "${CadenceFormat.formatMonthDay(sub.effectiveDueDate)} · ${sub.cycle.label}"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Urgency vertical accent bar
        Box(
            modifier = GlanceModifier
                .width(3.dp)
                .height(22.dp)
                .background(ColorProvider(urgencyColorRes(sub.urgency)))
                .cornerRadius(4.dp)
        ) {}

        Spacer(modifier = GlanceModifier.width(8.dp))

        WidgetServiceBadge(sub = sub, sizeDp = 25.dp, fontSizeSp = 11)

        Spacer(modifier = GlanceModifier.width(8.dp))

        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = sub.entity.name,
                style = TextStyle(
                    color = ColorProvider(R.color.widget_ink_primary),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Text(
                text = subLine,
                style = TextStyle(
                    color = ColorProvider(R.color.widget_ink_tertiary),
                    fontSize = 10.sp
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.width(6.dp))

        WidgetUrgencyOrRenewPill(sub = sub)

        Spacer(modifier = GlanceModifier.width(8.dp))

        Text(
            text = CadenceFormat.formatMoney(sub.entity.price, sub.currency),
            style = TextStyle(
                color = ColorProvider(R.color.widget_ink_primary),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}
