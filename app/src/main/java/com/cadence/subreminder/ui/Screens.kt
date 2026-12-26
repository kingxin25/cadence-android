package com.cadence.subreminder.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.subreminder.data.CadenceFormat
import com.cadence.subreminder.data.CurrencyUnit
import com.cadence.subreminder.data.EnrichedSubscription
import com.cadence.subreminder.data.UrgencyLevel
import com.cadence.subreminder.ui.theme.LocalCadencePalette
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

private val CATEGORY_COLORS = mapOf(
    "效率与AI" to Color(0xFF2A64F6),
    "影音娱乐" to Color(0xFFDC4B36),
    "云端存储" to Color(0xFF26845F),
    "生活服务" to Color(0xFFC97D12)
)

@Composable
fun SubscriptionListScreen(
    subs: List<EnrichedSubscription>,
    sortMode: SortMode,
    isBatteryUnrestricted: Boolean,
    onSelectSort: (SortMode) -> Unit,
    onRequestBatteryUnrestricted: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRefreshWidgets: () -> Unit,
    onToggleTheme: () -> Unit,
    onAddClick: () -> Unit,
    onCardClick: (EnrichedSubscription) -> Unit,
    onToggleManualRenew: (Long) -> Unit,
    contentPadding: PaddingValues
) {
    val palette = LocalCadencePalette.current
    val today = LocalDate.now()

    val sorted = when (sortMode) {
        SortMode.SOON -> subs
        SortMode.PRICE -> subs.sortedWith(compareByDescending<EnrichedSubscription> { it.monthlyNormCny }.thenBy { it.daysLeft })
        SortMode.CATEGORY -> subs.sortedWith(compareBy<EnrichedSubscription> { it.entity.category }.thenBy { it.daysLeft })
    }

    val monthlyAvgRmb = subs.sumOf { it.monthlyNormCny }
    val next7Rmb = subs.filter { it.daysLeft <= 7 && !it.isManualRenewed }.sumOf { it.priceCny }
    val urgentCount = subs.count { it.daysLeft <= 3 && !it.isManualRenewed }
    val nextUnpaid = subs.firstOrNull { !it.isManualRenewed } ?: subs.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
            start = 18.dp,
            end = 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${today.year}年${today.monthValue}月${today.dayOfMonth}日 · ${CadenceFormat.formatWeekdayCn(today.dayOfWeek)}",
                        color = palette.inkSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "续律",
                        color = palette.inkPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRefreshWidgets),
                        shape = CircleShape,
                        color = palette.card,
                        border = BorderStroke(1.dp, palette.hairline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "同步刷新小组件",
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleTheme),
                        shape = CircleShape,
                        color = palette.card,
                        border = BorderStroke(1.dp, palette.hairline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "切换深浅外观",
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onAddClick),
                        shape = CircleShape,
                        color = palette.accent
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "新增订阅",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Warm Paper Hero Summary Card (Unified RMB)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.hairline)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "月均折算支出 (RMB)",
                                color = palette.inkSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            FormattedPriceText(
                                amount = monthlyAvgRmb,
                                currency = CurrencyUnit.CNY,
                                fontSize = 32.sp
                            )
                        }

                        UrgencyPill(
                            text = if (urgentCount > 0) "$urgentCount 项 3 天内到期" else "近期无紧急待付",
                            urgency = if (urgentCount > 0) UrgencyLevel.URGENT else UrgencyLevel.CALM,
                            showDot = true
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = palette.hairline)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeroMetricItem(
                            label = "未来 7 天",
                            value = CadenceFormat.formatRmb(next7Rmb),
                            valueColor = if (next7Rmb > 0.0) palette.urgent else palette.inkPrimary
                        )
                        HeroMetricItem(
                            label = "年度预估",
                            value = CadenceFormat.formatRmbInt(monthlyAvgRmb * 12.0),
                            valueColor = palette.inkPrimary
                        )
                        HeroMetricItem(
                            label = "最近待付",
                            value = nextUnpaid?.remainText ?: "—",
                            valueColor = palette.inkPrimary
                        )
                    }
                }
            }
        }

        // Battery Keep-Alive Protection Banner (Auto-hides once user grants Unrestricted!)
        if (!isBatteryUnrestricted) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.soon.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.soonBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = palette.soon,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "开启防杀后台，避免小组件变空白",
                                    color = palette.inkPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "三星 One UI 会自动休眠侧载应用，请设为「不受限制」并移出休眠名单",
                                    color = palette.inkSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable(onClick = onRequestBatteryUnrestricted),
                                shape = RoundedCornerShape(11.dp),
                                color = palette.accent
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "一键设为不受限制",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable(onClick = onOpenAppSettings),
                                shape = RoundedCornerShape(11.dp),
                                color = palette.canvas,
                                border = BorderStroke(1.dp, palette.hairline)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "应用电池设置",
                                        color = palette.inkSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sort Filter Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SortMode.entries.forEach { mode ->
                    val active = sortMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) palette.card else Color.Transparent)
                            .clickable { onSelectSort(mode) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = mode.label,
                            color = if (active) palette.inkPrimary else palette.inkSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${subs.size} 项生效",
                    color = palette.inkTertiary,
                    style = TextStyle(fontSize = 12.sp, fontFeatureSettings = "tnum")
                )
            }
        }

        // Subscription Cards
        items(sorted, key = { it.entity.id }) { sub ->
            SubscriptionCard(
                sub = sub,
                onClick = { onCardClick(sub) },
                onToggleManualRenew = { onToggleManualRenew(sub.entity.id) }
            )
        }
    }
}

@Composable
private fun HeroMetricItem(label: String, value: String, valueColor: Color) {
    val palette = LocalCadencePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, color = palette.inkTertiary, fontSize = 11.sp)
        Text(
            text = value,
            color = valueColor,
            style = TextStyle(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
fun SubscriptionCard(
    sub: EnrichedSubscription,
    onClick: () -> Unit,
    onToggleManualRenew: () -> Unit
) {
    val palette = LocalCadencePalette.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.hairline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ServiceBadge(
                    presetKey = sub.entity.presetKey,
                    colorHex = sub.entity.colorHex,
                    size = 38.dp,
                    cornerRadius = 11.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = sub.entity.name,
                            color = palette.inkPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        RenewModeBadge(sub)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    val subMeta = if (sub.currency != CurrencyUnit.CNY) {
                        "${sub.entity.category} · ${sub.cycle.label} · ≈${CadenceFormat.formatRmb(sub.priceCny)}"
                    } else {
                        "${sub.entity.category} · ${sub.cycle.label} · 提前${sub.entity.remindDays}天提醒"
                    }
                    Text(
                        text = subMeta,
                        color = palette.inkSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FormattedPriceText(
                        amount = sub.entity.price,
                        currency = sub.currency,
                        unitSuffix = sub.cycle.shortUnit,
                        fontSize = 16.sp
                    )
                    UrgencyPill(text = sub.remainText, urgency = sub.urgency)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(palette.hairline)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(sub.elapsedRatio)
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(palette.urgencyColor(sub.urgency))
                    )
                }

                Text(
                    text = "到期 ${CadenceFormat.formatMonthDayWeekday(sub.effectiveDueDate)}",
                    color = palette.inkTertiary,
                    style = TextStyle(fontSize = 11.sp, fontFeatureSettings = "tnum")
                )

                if (sub.isManual) {
                    ManualRenewButton(
                        isRenewed = sub.isManualRenewed,
                        onClick = onToggleManualRenew
                    )
                }
            }
        }
    }
}

@Composable
fun CalendarScreen(
    subs: List<EnrichedSubscription>,
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    onCardClick: (EnrichedSubscription) -> Unit,
    onToggleManualRenew: (Long) -> Unit,
    contentPadding: PaddingValues
) {
    val palette = LocalCadencePalette.current
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val firstDay = ym.atDay(1)
    val startOffset = firstDay.dayOfWeek.value % 7 // Sun=0..Sat=6
    val totalDays = ym.lengthOfMonth()

    val dueMap = subs.groupBy { it.effectiveDueDate }
    val selectedHits = dueMap[selectedDate].orEmpty()
    val monthSubs = subs.filter { YearMonth.from(it.effectiveDueDate) == ym }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
            start = 18.dp,
            end = 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text("月度扣费节律", color = palette.inkSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text("日历", color = palette.inkPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.hairline)
                ) {
                    Text(
                        text = "${ym.year}年${ym.monthValue}月",
                        color = palette.inkSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Calendar Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.hairline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("日", "一", "二", "三", "四", "五", "六").forEach { wd ->
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text(wd, color = palette.inkTertiary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    val totalCells = startOffset + totalDays
                    val rows = (totalCells + 6) / 7
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in 0 until 7) {
                                val dayNum = r * 7 + c - startOffset + 1
                                if (dayNum !in 1..totalDays) {
                                    Spacer(modifier = Modifier.weight(1f).height(42.dp))
                                } else {
                                    val cellDate = ym.atDay(dayNum)
                                    val hits = dueMap[cellDate].orEmpty()
                                    val isToday = cellDate == today
                                    val isSelected = cellDate == selectedDate
                                    val cellBg = when {
                                        isSelected -> palette.inkPrimary
                                        isToday -> palette.accentSoft
                                        else -> Color.Transparent
                                    }
                                    val cellInk = when {
                                        isSelected -> palette.elevated
                                        isToday -> palette.accent
                                        else -> palette.inkPrimary
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(cellBg)
                                            .clickable { onSelectDate(cellDate) },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "$dayNum",
                                            color = cellInk,
                                            style = TextStyle(
                                                fontSize = 13.sp,
                                                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                        if (hits.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                hits.take(3).forEach { h ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.5.dp)
                                                            .clip(CircleShape)
                                                            .background(palette.urgencyColor(h.urgency))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            val title = if (selectedHits.isNotEmpty()) {
                "${CadenceFormat.formatMonthDayWeekday(selectedDate)} · ${selectedHits.size} 项扣费"
            } else {
                "${CadenceFormat.formatMonthDay(selectedDate)} 无扣费 · 本月其余待扣 (${monthSubs.size})"
            }
            Text(
                text = title,
                color = palette.inkSecondary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        val displayList = if (selectedHits.isNotEmpty()) selectedHits else monthSubs
        if (displayList.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.hairline)
                ) {
                    Text(
                        text = "本月已无剩余待扣费项目",
                        color = palette.inkTertiary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(displayList, key = { "cal_${it.entity.id}" }) { sub ->
                SubscriptionCard(
                    sub = sub,
                    onClick = { onCardClick(sub) },
                    onToggleManualRenew = { onToggleManualRenew(sub.entity.id) }
                )
            }
        }
    }
}

@Composable
fun InsightsScreen(
    subs: List<EnrichedSubscription>,
    onCardClick: (EnrichedSubscription) -> Unit,
    contentPadding: PaddingValues
) {
    val palette = LocalCadencePalette.current
    val totalMonthlyRmb = subs.sumOf { it.monthlyNormCny }.coerceAtLeast(0.01)
    val byCat = subs.groupBy { it.entity.category }
        .mapValues { (_, list) -> list.sumOf { it.monthlyNormCny } }
        .entries
        .sortedByDescending { it.value }
    val topSub = subs.maxByOrNull { it.monthlyNormCny }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 92.dp,
            start = 18.dp,
            end = 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text("消费结构与预测", color = palette.inkSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text("洞察", color = palette.inkPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.hairline)
                ) {
                    Text(
                        text = "汇总折算 RMB",
                        color = palette.inkSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Category breakdown
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.hairline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("按分类月均占比", color = palette.inkPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    byCat.forEach { (cat, value) ->
                        val ratio = (value / totalMonthlyRmb).toFloat().coerceIn(0f, 1f)
                        val pct = (ratio * 100f).roundToInt()
                        val barColor = CATEGORY_COLORS[cat] ?: palette.accent
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat, color = palette.inkPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${CadenceFormat.formatRmb(value, "/月")} · $pct%",
                                    color = palette.inkSecondary,
                                    style = TextStyle(fontSize = 12.5.sp, fontFeatureSettings = "tnum")
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(palette.hairline)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(barColor)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Expense Callout
        if (topSub != null) {
            item {
                val sharePct = ((topSub.monthlyNormCny / totalMonthlyRmb) * 100).roundToInt()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onCardClick(topSub) },
                    shape = RoundedCornerShape(20.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.hairline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("核心支出项", color = palette.inkPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ServiceBadge(
                                presetKey = topSub.entity.presetKey,
                                colorHex = topSub.entity.colorHex,
                                size = 44.dp,
                                cornerRadius = 13.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(topSub.entity.name, color = palette.inkPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "占月均总支出的 $sharePct%",
                                    color = palette.inkSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            FormattedPriceText(
                                amount = topSub.monthlyNormCny,
                                currency = CurrencyUnit.CNY,
                                unitSuffix = "/月",
                                fontSize = 17.sp
                            )
                        }
                    }
                }
            }
        }

        // Projections
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.hairline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("支出节律预估 (RMB)", color = palette.inkPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProjectionTile(
                            label = "季度预估",
                            value = CadenceFormat.formatRmbInt(totalMonthlyRmb * 3.0),
                            modifier = Modifier.weight(1f)
                        )
                        ProjectionTile(
                            label = "年度预估",
                            value = CadenceFormat.formatRmbInt(totalMonthlyRmb * 12.0),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectionTile(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalCadencePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.canvas,
        border = BorderStroke(1.dp, palette.hairline)
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, color = palette.inkTertiary, fontSize = 11.sp)
            Text(
                text = value,
                color = palette.inkPrimary,
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
            )
        }
    }
}
