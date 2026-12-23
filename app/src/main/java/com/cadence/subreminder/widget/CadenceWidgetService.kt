package com.cadence.subreminder.widget

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.content.ContextCompat
import com.cadence.subreminder.R
import com.cadence.subreminder.data.CadenceFormat
import com.cadence.subreminder.data.EnrichedSubscription
import com.cadence.subreminder.data.SubscriptionRepository
import kotlinx.coroutines.runBlocking

class CadenceWidgetService : RemoteViewsService() {

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val kind = intent.getStringExtra(EXTRA_KIND) ?: WidgetKinds.COMPACT
        val mode = intent.getStringExtra(EXTRA_MODE) ?: WidgetKinds.MODE_STACK
        val rowsPerPage = intent.getIntExtra(EXTRA_ROWS_PER_PAGE, 3).coerceAtLeast(1)
        return CadenceWidgetFactory(applicationContext, kind, mode, rowsPerPage)
    }

    companion object {
        const val EXTRA_KIND = "extra_widget_kind"
        const val EXTRA_MODE = "extra_widget_mode"
        const val EXTRA_ROWS_PER_PAGE = "extra_rows_per_page"
    }
}

private class CadenceWidgetFactory(
    private val context: Context,
    private val kind: String,
    private val mode: String,
    private val rowsPerPage: Int
) : RemoteViewsService.RemoteViewsFactory {

    private var subs: List<EnrichedSubscription> = emptyList()
    private var pages: List<List<EnrichedSubscription>> = emptyList()

    override fun onCreate() {
        reload()
    }

    override fun onDataSetChanged() {
        reload()
    }

    private fun reload() {
        subs = runBlocking {
            runCatching { SubscriptionRepository(context).getEnrichedNow() }.getOrDefault(emptyList())
        }
        pages = if (mode == WidgetKinds.MODE_STACK && kind != WidgetKinds.FOCUS) {
            subs.chunked(rowsPerPage)
        } else {
            emptyList()
        }
    }

    override fun onDestroy() {
        subs = emptyList()
        pages = emptyList()
    }

    override fun getCount(): Int = when {
        subs.isEmpty() -> 0
        kind == WidgetKinds.FOCUS -> subs.size
        mode == WidgetKinds.MODE_STACK -> pages.size
        else -> subs.size
    }

    private fun emptyFallbackView(): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_item_focus_card)

    private fun openAppFillIntent(): Intent = Intent().apply {
        putExtra(WidgetActionReceiver.EXTRA_CMD, WidgetActionReceiver.CMD_OPEN_APP)
    }

    override fun getViewAt(position: Int): RemoteViews {
        return when {
            kind == WidgetKinds.FOCUS -> {
                val sub = subs.getOrNull(position) ?: return emptyFallbackView()
                buildFocusCard(sub, position + 1, subs.size)
            }

            mode == WidgetKinds.MODE_STACK && kind == WidgetKinds.COMPACT -> {
                val pageItems = pages.getOrNull(position) ?: return emptyFallbackView()
                buildCompactWholePage(pageItems, position + 1, pages.size)
            }

            mode == WidgetKinds.MODE_STACK && kind == WidgetKinds.PANORAMA -> {
                val pageItems = pages.getOrNull(position) ?: return emptyFallbackView()
                buildPanoramaWholePage(pageItems, position + 1, pages.size)
            }

            kind == WidgetKinds.COMPACT -> {
                val sub = subs.getOrNull(position) ?: return emptyFallbackView()
                buildCompactRow(sub, showDivider = position > 0)
            }

            else -> {
                val sub = subs.getOrNull(position) ?: return emptyFallbackView()
                buildPanoramaRow(sub, showDivider = position > 0)
            }
        }
    }

    private fun buildFocusCard(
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
        pageItems: List<EnrichedSubscription>,
        pageIdx: Int,
        totalPages: Int
    ): RemoteViews {
        val pageRv = RemoteViews(context.packageName, R.layout.widget_item_compact_page)
        val next30Rmb = subs.filter { it.daysLeft <= 30 && !it.isManualRenewed }.sumOf { it.priceCny }

        pageRv.setTextViewText(R.id.header_title, "近期续费 · ${subs.size}项")
        pageRv.setTextViewText(R.id.header_summary, "30天待付 ${CadenceFormat.formatRmb(next30Rmb)}")

        if (totalPages > 1) {
            pageRv.setViewVisibility(R.id.page_indicator, View.VISIBLE)
            pageRv.setTextViewText(R.id.page_indicator, "$pageIdx/$totalPages")
        } else {
            pageRv.setViewVisibility(R.id.page_indicator, View.GONE)
        }

        pageRv.removeAllViews(R.id.page_rows_container)
        pageItems.forEachIndexed { idx, sub ->
            pageRv.addView(R.id.page_rows_container, buildCompactRow(sub, showDivider = idx > 0))
        }

        pageRv.setOnClickFillInIntent(R.id.stack_page_root, openAppFillIntent())
        return pageRv
    }

    private fun buildPanoramaWholePage(
        pageItems: List<EnrichedSubscription>,
        pageIdx: Int,
        totalPages: Int
    ): RemoteViews {
        val pageRv = RemoteViews(context.packageName, R.layout.widget_item_panorama_page)
        val monthlyAvgRmb = subs.sumOf { it.monthlyNormCny }
        val yearlyEstRmb = monthlyAvgRmb * 12.0
        val next7Rmb = subs.filter { it.daysLeft <= 7 && !it.isManualRenewed }.sumOf { it.priceCny }
        val nextUnpaid = subs.firstOrNull { !it.isManualRenewed } ?: subs.firstOrNull()

        pageRv.setTextViewText(R.id.hero_eyebrow, "月均订阅支出 (RMB) · ${subs.size} 项生效")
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
            pageRv.addView(R.id.page_rows_container, buildPanoramaRow(sub, showDivider = idx > 0))
        }

        pageRv.setOnClickFillInIntent(R.id.stack_page_root, openAppFillIntent())
        return pageRv
    }

    private fun buildCompactRow(sub: EnrichedSubscription, showDivider: Boolean): RemoteViews {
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

    private fun buildPanoramaRow(sub: EnrichedSubscription, showDivider: Boolean): RemoteViews {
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

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = when {
        kind == WidgetKinds.FOCUS -> subs.getOrNull(position)?.entity?.id ?: position.toLong()
        mode == WidgetKinds.MODE_STACK -> position.toLong()
        else -> subs.getOrNull(position)?.entity?.id ?: position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
