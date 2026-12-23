package com.cadence.subreminder.widget

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.cadence.subreminder.R
import com.cadence.subreminder.data.CadenceFormat
import com.cadence.subreminder.data.EnrichedSubscription

/**
 * Shared builder for widget pages and rows, used by both:
 * - Android 12+ (API 31+) RemoteViews.RemoteCollectionItems (in-place, survives app process kill!)
 * - Android 8-11 (API 26-30) RemoteViewsService fallback
 */
object WidgetPageBuilder {

    fun buildCollectionEntries(
        context: Context,
        kind: String,
        mode: String,
        rowsPerPage: Int,
        subs: List<EnrichedSubscription>
    ): List<Pair<Long, RemoteViews>> {
        if (subs.isEmpty()) return emptyList()

        return when {
            kind == WidgetKinds.FOCUS -> {
                subs.mapIndexed { idx, sub ->
                    sub.entity.id to buildFocusCard(context, sub, idx + 1, subs.size)
                }
            }

            mode == WidgetKinds.MODE_STACK && kind == WidgetKinds.COMPACT -> {
                val pages = subs.chunked(rowsPerPage)
                pages.mapIndexed { idx, pageItems ->
                    (idx + 1).toLong() to buildCompactWholePage(context, subs, pageItems, idx + 1, pages.size)
                }
            }

            mode == WidgetKinds.MODE_STACK && kind == WidgetKinds.PANORAMA -> {
                val pages = subs.chunked(rowsPerPage)
                pages.mapIndexed { idx, pageItems ->
                    (idx + 1).toLong() to buildPanoramaWholePage(context, subs, pageItems, idx + 1, pages.size)
                }
            }

            kind == WidgetKinds.COMPACT -> {
                subs.mapIndexed { idx, sub ->
                    sub.entity.id to buildCompactRow(context, sub, showDivider = idx > 0)
                }
            }

            else -> {
                subs.mapIndexed { idx, sub ->
                    sub.entity.id to buildPanoramaRow(context, sub, showDivider = idx > 0)
                }
            }
        }
    }

    private fun openAppFillIntent(): Intent = Intent().apply {
        putExtra(WidgetActionReceiver.EXTRA_CMD, WidgetActionReceiver.CMD_OPEN_APP)
    }

    private fun buildFocusCard(
        context: Context,
        sub: EnrichedSubscription,
        pageIdx: Int,
        totalPages: Int
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_item_focus_card)
        rv.setInt(R.id.badge_bg, "setColorFilter", sub.entity.colorHex.toInt())
        rv.setTextViewText(R.id.badge_text, sub.preset.badgeChar)
        bindActionPill(context, rv, sub)

        val heroNum = when {
            sub.isManualRenewed -> "✓"
            sub.daysLeft == 0 -> "今天"
            else -> "${sub.daysLeft}"
        }
        val heroUnit = when {
            sub.isManualRenewed -> "本期已续费"
            sub.daysLeft == 0 -> "到期"
            else -> "天后到期"
        }
        rv.setTextViewText(R.id.hero_num, heroNum)
        rv.setTextColor(R.id.hero_num, ContextCompat.getColor(context, urgencyColorRes(sub.urgency)))
        rv.setTextViewText(R.id.hero_unit, heroUnit)

        if (totalPages > 1) {
            rv.setViewVisibility(R.id.page_index_label, View.VISIBLE)
            rv.setTextViewText(R.id.page_index_label, "$pageIdx/$totalPages")
        } else {
            rv.setViewVisibility(R.id.page_index_label, View.GONE)
        }

        rv.setTextViewText(R.id.sub_name, sub.entity.name)
        bindUrgencyProgress(rv, sub.urgency, sub.elapsedRatio)

        val dueStr = CadenceFormat.formatMonthDay(sub.effectiveDueDate) + if (sub.isManual) " · 手动" else ""
        rv.setTextViewText(R.id.sub_due, dueStr)
        rv.setTextViewText(R.id.sub_price, CadenceFormat.formatMoney(sub.entity.price, sub.currency, sub.cycle.shortUnit))

        rv.setOnClickFillInIntent(R.id.focus_card_root, openAppFillIntent())
        return rv
    }

    private fun buildCompactWholePage(
        context: Context,
        allSubs: List<EnrichedSubscription>,
        pageItems: List<EnrichedSubscription>,
        pageIdx: Int,
        totalPages: Int
    ): RemoteViews {
        val pageRv = RemoteViews(context.packageName, R.layout.widget_item_compact_page)
        val next30Rmb = allSubs.filter { it.daysLeft <= 30 && !it.isManualRenewed }.sumOf { it.priceCny }

        pageRv.setTextViewText(R.id.header_title, "近期续费 · ${allSubs.size}项")
        pageRv.setTextViewText(R.id.header_summary, "30天待付 ${CadenceFormat.formatRmb(next30Rmb)}")

        if (totalPages > 1) {
            pageRv.setViewVisibility(R.id.page_indicator, View.VISIBLE)
            pageRv.setTextViewText(R.id.page_indicator, "$pageIdx/$totalPages")
        } else {
            pageRv.setViewVisibility(R.id.page_indicator, View.GONE)
        }

        pageRv.removeAllViews(R.id.page_rows_container)
        pageItems.forEachIndexed { idx, sub ->
            pageRv.addView(R.id.page_rows_container, buildCompactRow(context, sub, showDivider = idx > 0))
        }

        pageRv.setOnClickFillInIntent(R.id.stack_page_root, openAppFillIntent())
        return pageRv
    }

    private fun buildPanoramaWholePage(
        context: Context,
        allSubs: List<EnrichedSubscription>,
        pageItems: List<EnrichedSubscription>,
        pageIdx: Int,
        totalPages: Int
    ): RemoteViews {
        val pageRv = RemoteViews(context.packageName, R.layout.widget_item_panorama_page)
        val monthlyAvgRmb = allSubs.sumOf { it.monthlyNormCny }
        val yearlyEstRmb = monthlyAvgRmb * 12.0
        val next7Rmb = allSubs.filter { it.daysLeft <= 7 && !it.isManualRenewed }.sumOf { it.priceCny }
        val nextUnpaid = allSubs.firstOrNull { !it.isManualRenewed } ?: allSubs.firstOrNull()

        pageRv.setTextViewText(R.id.hero_eyebrow, "月均订阅支出 (RMB) · ${allSubs.size} 项生效")
        pageRv.setTextViewText(R.id.hero_monthly, "${CadenceFormat.formatRmb(monthlyAvgRmb)}/月")
        pageRv.setTextViewText(R.id.hero_next7, "未来 7 天待付 ${CadenceFormat.formatRmb(next7Rmb)}")
        pageRv.setTextViewText(R.id.footer_yearly, "年度预估 ${CadenceFormat.formatRmbInt(yearlyEstRmb)}")

        if (nextUnpaid != null) {
            pageRv.setViewVisibility(R.id.hero_next_chip, View.VISIBLE)
            pageRv.setTextViewText(R.id.hero_next_chip, "最近：${nextUnpaid.remainText}")
            pageRv.setInt(R.id.hero_next_chip, "setBackgroundResource", urgencyPillBgRes(nextUnpaid.urgency))
            pageRv.setTextColor(R.id.hero_next_chip, ContextCompat.getColor(context, urgencyColorRes(nextUnpaid.urgency)))
        } else {
            pageRv.setViewVisibility(R.id.hero_next_chip, View.GONE)
        }

        if (totalPages > 1) {
            pageRv.setViewVisibility(R.id.page_indicator, View.VISIBLE)
            pageRv.setTextViewText(R.id.page_indicator, "$pageIdx/$totalPages")
        } else {
            pageRv.setViewVisibility(R.id.page_indicator, View.GONE)
        }

        pageRv.removeAllViews(R.id.page_rows_container)
        pageItems.forEachIndexed { idx, sub ->
            pageRv.addView(R.id.page_rows_container, buildPanoramaRow(context, sub, showDivider = idx > 0))
        }

        pageRv.setOnClickFillInIntent(R.id.stack_page_root, openAppFillIntent())
        return pageRv
    }

    private fun buildCompactRow(
        context: Context,
        sub: EnrichedSubscription,
        showDivider: Boolean
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_item_compact_row)
        rv.setViewVisibility(R.id.row_divider, if (showDivider) View.VISIBLE else View.GONE)
        rv.setInt(R.id.urgency_bar, "setColorFilter", ContextCompat.getColor(context, urgencyColorRes(sub.urgency)))
        rv.setInt(R.id.badge_bg, "setColorFilter", sub.entity.colorHex.toInt())
        rv.setTextViewText(R.id.badge_text, sub.preset.badgeChar)
        rv.setTextViewText(R.id.sub_name, sub.entity.name)

        val meta = if (sub.isManual) {
            val status = if (sub.isManualRenewed) "手动已续" else "${sub.remainText} · 手动"
            "${CadenceFormat.formatMonthDay(sub.effectiveDueDate)} · $status"
        } else {
            "${CadenceFormat.formatMonthDay(sub.effectiveDueDate)} · ${sub.cycle.label}"
        }
        rv.setTextViewText(R.id.sub_meta, meta)
        bindActionPill(context, rv, sub)
        rv.setTextViewText(R.id.sub_price, CadenceFormat.formatMoney(sub.entity.price, sub.currency))
        rv.setOnClickFillInIntent(R.id.row_root, openAppFillIntent())
        return rv
    }

    private fun buildPanoramaRow(
        context: Context,
        sub: EnrichedSubscription,
        showDivider: Boolean
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_item_panorama_row)
        rv.setViewVisibility(R.id.row_divider, if (showDivider) View.VISIBLE else View.GONE)
        rv.setInt(R.id.badge_bg, "setColorFilter", sub.entity.colorHex.toInt())
        rv.setTextViewText(R.id.badge_text, sub.preset.badgeChar)
        rv.setTextViewText(R.id.sub_name, sub.entity.name)

        val meta = if (sub.isManual && !sub.isManualRenewed) {
            "${CadenceFormat.formatMonthDay(sub.effectiveDueDate)} · ${sub.remainText}"
        } else {
            CadenceFormat.formatMonthDay(sub.effectiveDueDate)
        }
        rv.setTextViewText(R.id.sub_meta, meta)
        bindUrgencyProgress(rv, sub.urgency, sub.elapsedRatio)
        bindActionPill(context, rv, sub)
        rv.setTextViewText(R.id.sub_price, CadenceFormat.formatMoney(sub.entity.price, sub.currency))
        rv.setOnClickFillInIntent(R.id.row_root, openAppFillIntent())
        return rv
    }
}
