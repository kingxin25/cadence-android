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

class PanoramaWidget4x4 : GlanceAppWidget() {
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val subs = SubscriptionRepository(context).getEnrichedNow()
        provideContent {
            val prefs = currentState<Preferences>()
            val pageIndex = prefs[PREF_PAGE_INDEX] ?: 0
            PanoramaWidget4x4Content(subs = subs, rawPageIndex = pageIndex)
        }
    }
}

class PanoramaWidget4x4Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PanoramaWidget4x4()
}

@Composable
private fun PanoramaWidget4x4Content(
    subs: List<EnrichedSubscription>,
    rawPageIndex: Int
) {
    val size = LocalSize.current
    val monthlyAvgRmb = subs.sumOf { it.monthlyNormCny }
    val yearlyEstRmb = monthlyAvgRmb * 12.0
    val next7Rmb = subs
        .filter { it.daysLeft <= 7 && !it.isManualRenewed }
        .sumOf { it.priceCny }
    val nextUnpaid = subs.firstOrNull { !it.isManualRenewed } ?: subs.firstOrNull()

    // Sticky hero (~84dp) + footer (~30dp) + vertical paddings (~34dp) = ~148dp
    // Each panorama row with progress bar = ~48dp
    val availableBodyDp = (size.height.value - 148f).coerceAtLeast(0f)
    val rowsPerPage = (availableBodyDp / 48f).toInt()
    val usePagedMode = rowsPerPage >= 2 && subs.isNotEmpty()
    val pages = if (usePagedMode) subs.chunked(rowsPerPage) else emptyList()
    val safePage = if (pages.isNotEmpty()) ((rawPageIndex % pages.size) + pages.size) % pages.size else 0

    // Outer Box has ZERO horizontal padding so any fallback scrollbar hugs the outermost border cleanly!
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_surface))
            .clickable(actionStartActivity<MainActivity>())
            .padding(vertical = 14.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Sticky Top Hero Summary Card (wrapped in Box so horizontal margin stays outside background)
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp)
            ) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ImageProvider(R.drawable.widget_bg_sub_surface))
                        .padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "月均订阅支出 (RMB) · ${subs.size} 项生效",
                            style = TextStyle(
                                color = ColorProvider(R.color.widget_ink_secondary),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = "${CadenceFormat.formatRmb(monthlyAvgRmb)}/月",
                            style = TextStyle(
                                color = ColorProvider(R.color.widget_ink_primary),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = "未来 7 天待付 ${CadenceFormat.formatRmb(next7Rmb)}",
                            style = TextStyle(
                                color = ColorProvider(R.color.widget_ink_tertiary),
                                fontSize = 10.5.sp
                            ),
                            maxLines = 1
                        )
                    }

                    if (nextUnpaid != null) {
                        Box(
                            modifier = GlanceModifier
                                .background(ImageProvider(urgencyPillBgRes(nextUnpaid.urgency)))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "最近：${nextUnpaid.remainText}",
                                style = TextStyle(
                                    color = ColorProvider(urgencyColorRes(nextUnpaid.urgency)),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            if (subs.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight(),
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
            } else if (usePagedMode) {
                // Crisp whole-page mode: zero half-clipped items, zero scrollbar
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
                        PanoramaRow(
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
                // Auto-scroll fallback when widget height is too compact for a full page.
                // Edge-hugging LazyColumn puts scrollbar at 2dp from outer border (16dp clear of prices).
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
                            PanoramaRow(
                                sub = sub,
                                modifier = GlanceModifier.fillMaxWidth(),
                                horizontalPad = true
                            )
                        }
                    }
                }
            }

            // Sticky Bottom Footer Strip
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp)
            ) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(0.75.dp)
                        .background(ColorProvider(R.color.widget_divider))
                ) {}
            }
            Spacer(modifier = GlanceModifier.height(7.dp))

            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(horizontal = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "年度预估 ${CadenceFormat.formatRmbInt(yearlyEstRmb)}",
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_ink_secondary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                if (usePagedMode && pages.size > 1) {
                    WidgetPageStepper(
                        currentPage = safePage,
                        totalPages = pages.size,
                        widgetKind = "panorama"
                    )
                } else {
                    Text(
                        text = if (!usePagedMode && subs.isNotEmpty()) "滑动查看全部" else "续律 · 实时同步",
                        style = TextStyle(
                            color = ColorProvider(R.color.widget_ink_tertiary),
                            fontSize = 10.5.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PanoramaRow(
    sub: EnrichedSubscription,
    modifier: GlanceModifier,
    horizontalPad: Boolean
) {
    val metaText = if (sub.isManual && !sub.isManualRenewed) {
        "${CadenceFormat.formatMonthDay(sub.effectiveDueDate)} · ${sub.remainText}"
    } else {
        CadenceFormat.formatMonthDay(sub.effectiveDueDate)
    }

    val rowMod = if (horizontalPad) {
        modifier.padding(start = 15.dp, end = 16.dp, top = 7.dp, bottom = 7.dp)
    } else {
        modifier.padding(vertical = 5.dp)
    }

    Row(
        modifier = rowMod.clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WidgetServiceBadge(sub = sub, sizeDp = 27.dp, fontSizeSp = 12)

        Spacer(modifier = GlanceModifier.width(9.dp))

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
            Spacer(modifier = GlanceModifier.height(2.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metaText,
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_ink_tertiary),
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                LinearProgressIndicator(
                    progress = sub.elapsedRatio,
                    modifier = GlanceModifier
                        .defaultWeight()
                        .height(3.5.dp),
                    color = ColorProvider(urgencyColorRes(sub.urgency)),
                    backgroundColor = ColorProvider(R.color.widget_divider)
                )
            }
        }

        Spacer(modifier = GlanceModifier.width(8.dp))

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
