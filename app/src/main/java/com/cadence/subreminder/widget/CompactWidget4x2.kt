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
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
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
import androidx.glance.layout.size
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

class CompactWidget4x2 : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val subs = SubscriptionRepository(context).getEnrichedNow()
        provideContent {
            val prefs = currentState<Preferences>()
            val pageIndex = prefs[PREF_PAGE_INDEX] ?: 0
            CompactWidget4x2Content(subs = subs, rawPageIndex = pageIndex)
        }
    }
}

class CompactWidget4x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactWidget4x2()
}

@Composable
private fun CompactWidget4x2Content(
    subs: List<EnrichedSubscription>,
    rawPageIndex: Int
) {
    val size = LocalSize.current
    val next30Rmb = subs
        .filter { it.daysLeft <= 30 && !it.isManualRenewed }
        .sumOf { it.priceCny }

    // Measure exact available body height to compute whole rows per page.
    // Header + vertical padding = ~52dp; each compact row = ~44dp.
    val availableBodyDp = (size.height.value - 52f).coerceAtLeast(0f)
    val rowsPerPage = (availableBodyDp / 44f).toInt()
    val usePagedMode = rowsPerPage >= 2 && subs.isNotEmpty()
    val pages = if (usePagedMode) subs.chunked(rowsPerPage) else emptyList()
    val safePage = if (pages.isNotEmpty()) ((rawPageIndex % pages.size) + pages.size) % pages.size else 0

    // Outer Box has ZERO horizontal padding so any fallback scrollbar hugs the outermost border cleanly!
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_surface))
            .clickable(actionStartActivity<MainActivity>())
            .padding(vertical = 11.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Sticky Header Strip (with its own horizontal padding)
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(7.dp)
                        .background(ImageProvider(R.drawable.widget_dot_accent))
                ) {}
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = "近期续费 · ${subs.size}项",
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_ink_secondary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "30天 ${CadenceFormat.formatRmb(next30Rmb)}",
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_ink_primary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                if (usePagedMode && pages.size > 1) {
                    Spacer(modifier = GlanceModifier.width(7.dp))
                    WidgetPageStepper(
                        currentPage = safePage,
                        totalPages = pages.size,
                        widgetKind = "compact"
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            if (subs.isEmpty()) {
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
            } else if (usePagedMode) {
                // Crisp whole-page mode: zero half-clipped rows, zero overlapping scrollbar
                val pageItems = pages[safePage]
                val fillEvenly = pageItems.size == rowsPerPage
                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .padding(horizontal = 15.dp)
                ) {
                    pageItems.forEachIndexed { idx, sub ->
                        if (idx > 0) {
                            Box(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(0.75.dp)
                                    .background(ColorProvider(R.color.widget_divider))
                            ) {}
                        }
                        CompactQueueRow(
                            sub = sub,
                            modifier = if (fillEvenly) {
                                GlanceModifier.fillMaxWidth().defaultWeight()
                            } else {
                                GlanceModifier.fillMaxWidth()
                            },
                            horizontalPad = false
                        )
                    }
                    if (!fillEvenly) {
                        Spacer(modifier = GlanceModifier.defaultWeight())
                    }
                }
            } else {
                // Auto-scroll fallback when widget height cannot fit a full page cleanly.
                // LazyColumn sits 2dp from the outer right edge while rows keep 16dp right inset,
                // keeping the scrollbar strictly next to the outer border and completely clear of prices!
                LazyColumn(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .padding(end = 2.dp)
                ) {
                    itemsIndexed(
                        items = subs,
                        itemId = { _, item -> item.entity.id }
                    ) { idx, sub ->
                        Column(modifier = GlanceModifier.fillMaxWidth()) {
                            if (idx > 0) {
                                Box(
                                    modifier = GlanceModifier
                                        .fillMaxWidth()
                                        .padding(start = 15.dp, end = 16.dp)
                                ) {
                                    Box(
                                        modifier = GlanceModifier
                                            .fillMaxWidth()
                                            .height(0.75.dp)
                                            .background(ColorProvider(R.color.widget_divider))
                                    ) {}
                                }
                            }
                            CompactQueueRow(
                                sub = sub,
                                modifier = GlanceModifier.fillMaxWidth(),
                                horizontalPad = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactQueueRow(
    sub: EnrichedSubscription,
    modifier: GlanceModifier,
    horizontalPad: Boolean
) {
    val subLine = if (sub.isManual) {
        val status = if (sub.isManualRenewed) "手动已续" else "${sub.remainText} · 手动"
        "${CadenceFormat.formatMonthDay(sub.effectiveDueDate)} · $status"
    } else {
        "${CadenceFormat.formatMonthDay(sub.effectiveDueDate)} · ${sub.cycle.label}"
    }

    val rowMod = if (horizontalPad) {
        modifier.padding(start = 15.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)
    } else {
        modifier.padding(vertical = 4.dp)
    }

    Row(
        modifier = rowMod.clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
