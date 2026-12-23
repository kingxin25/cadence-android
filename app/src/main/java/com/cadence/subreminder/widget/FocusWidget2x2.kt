package com.cadence.subreminder.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.cadence.subreminder.MainActivity
import com.cadence.subreminder.R
import com.cadence.subreminder.data.CadenceFormat
import com.cadence.subreminder.data.EnrichedSubscription
import com.cadence.subreminder.data.SubscriptionRepository

class FocusWidget2x2 : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val subs = SubscriptionRepository(context).getEnrichedNow()
        provideContent {
            val prefs = currentState<Preferences>()
            val pageIndex = prefs[PREF_PAGE_INDEX] ?: 0
            FocusWidget2x2Content(subs = subs, rawPageIndex = pageIndex)
        }
    }
}

class FocusWidget2x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FocusWidget2x2()
}

@Composable
private fun FocusWidget2x2Content(
    subs: List<EnrichedSubscription>,
    rawPageIndex: Int
) {
    val size = LocalSize.current
    // If height is sufficient for a full focus card, use clean page-flipping; otherwise auto-fallback to edge-aligned scroll
    val canFitOnePage = size.height >= 134.dp

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_surface))
            .clickable(actionStartActivity<MainActivity>())
            .padding(vertical = 12.dp)
    ) {
        if (subs.isEmpty()) {
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "暂无生效订阅",
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_ink_tertiary),
                        fontSize = 12.sp
                    )
                )
            }
        } else if (canFitOnePage) {
            val safePage = ((rawPageIndex % subs.size) + subs.size) % subs.size
            val sub = subs[safePage]
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
            ) {
                FocusCardBody(sub = sub, showInlineStepper = true, currentPage = safePage, totalPages = subs.size)
            }
        } else {
            // Auto-scroll fallback when widget height is squeezed below 1 full page;
            // LazyColumn spans edge-to-edge so scrollbar hugs the outer right border without overlapping prices.
            LazyColumn(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(end = 2.dp)
            ) {
                itemsIndexed(
                    items = subs,
                    itemId = { _, item -> item.entity.id }
                ) { index, sub ->
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 16.dp, bottom = if (index < subs.lastIndex) 10.dp else 0.dp)
                            .clickable(actionStartActivity<MainActivity>())
                    ) {
                        if (index > 0) {
                            Box(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(0.75.dp)
                                    .background(ColorProvider(R.color.widget_divider))
                            ) {}
                            Spacer(modifier = GlanceModifier.height(8.dp))
                        }
                        FocusCardBody(sub = sub, showInlineStepper = false, currentPage = index, totalPages = subs.size)
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusCardBody(
    sub: EnrichedSubscription,
    showInlineStepper: Boolean,
    currentPage: Int,
    totalPages: Int
) {
    // Top Row: Service badge + Urgency / Manual Renew Pill
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WidgetServiceBadge(sub = sub, sizeDp = 28.dp, fontSizeSp = 13)
        Spacer(modifier = GlanceModifier.defaultWeight())
        WidgetUrgencyOrRenewPill(sub = sub)
    }

    if (showInlineStepper) {
        Spacer(modifier = GlanceModifier.height(8.dp))
    } else {
        Spacer(modifier = GlanceModifier.height(6.dp))
    }

    // Center Hero: Countdown + Page Stepper
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        val heroNum = when {
            sub.isManualRenewed -> "✓"
            sub.daysLeft == 0 -> "今天"
            else -> "${sub.daysLeft}"
        }
        val heroUnit = when {
            sub.isManualRenewed -> "已续费"
            sub.daysLeft == 0 -> "到期"
            else -> "天后到期"
        }
        Text(
            text = heroNum,
            style = TextStyle(
                color = ColorProvider(urgencyColorRes(sub.urgency)),
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.width(4.dp))
        Text(
            text = heroUnit,
            style = TextStyle(
                color = ColorProvider(R.color.widget_ink_secondary),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            modifier = GlanceModifier.padding(bottom = 3.dp),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        if (showInlineStepper && totalPages > 1) {
            WidgetPageStepper(
                currentPage = currentPage,
                totalPages = totalPages,
                widgetKind = "focus"
            )
        }
    }

    Spacer(modifier = GlanceModifier.height(2.dp))

    Text(
        text = sub.entity.name,
        style = TextStyle(
            color = ColorProvider(R.color.widget_ink_primary),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        ),
        maxLines = 1
    )

    Spacer(modifier = GlanceModifier.height(6.dp))

    LinearProgressIndicator(
        progress = sub.elapsedRatio,
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(4.dp),
        color = ColorProvider(urgencyColorRes(sub.urgency)),
        backgroundColor = ColorProvider(R.color.widget_divider)
    )

    Spacer(modifier = GlanceModifier.height(8.dp))

    // Bottom: Due Date + Original Currency Price
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = CadenceFormat.formatMonthDay(sub.effectiveDueDate) + if (sub.isManual) "·手动" else "",
            style = TextStyle(
                color = ColorProvider(R.color.widget_ink_secondary),
                fontSize = 11.sp
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        Text(
            text = CadenceFormat.formatMoney(sub.entity.price, sub.currency, sub.cycle.shortUnit),
            style = TextStyle(
                color = ColorProvider(R.color.widget_ink_primary),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}
