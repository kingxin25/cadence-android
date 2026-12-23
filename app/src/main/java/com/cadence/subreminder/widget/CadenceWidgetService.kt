package com.cadence.subreminder.widget

import android.appwidget.AppWidgetManager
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
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val kind = intent.getStringExtra(EXTRA_KIND) ?: WidgetKinds.COMPACT
        val mode = intent.getStringExtra(EXTRA_MODE) ?: WidgetKinds.MODE_SCROLL
        val rowsPerPage = intent.getIntExtra(EXTRA_ROWS_PER_PAGE, 3).coerceAtLeast(1)
        val layoutRes = intent.getIntExtra(EXTRA_LAYOUT_RES, 0)
        return CadenceWidgetFactory(applicationContext, appWidgetId, kind, mode, rowsPerPage, layoutRes)
    }

    companion object {
        const val EXTRA_KIND = "extra_widget_kind"
        const val EXTRA_MODE = "extra_widget_mode"
        const val EXTRA_ROWS_PER_PAGE = "extra_rows_per_page"
        const val EXTRA_LAYOUT_RES = "extra_layout_res"
    }
}

private class CadenceWidgetFactory(
    private val context: Context,
    private val appWidgetId: Int,
    private val kind: String,
    private val mode: String,
    private val rowsPerPage: Int,
    private val layoutRes: Int
) : RemoteViewsService.RemoteViewsFactory {

    private var subs: List<EnrichedSubscription> = emptyList()
    private var pages: List<List<EnrichedSubscription>> = emptyList()

    private val isPagedMode: Boolean
        get() = mode == WidgetKinds.MODE_STACK || mode == WidgetKinds.MODE_FLIPPER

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
        pages = if (isPagedMode && kind != WidgetKinds.FOCUS) {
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
        isPagedMode -> pages.size
        else -> subs.size
    }

    private fun emptyFallbackView(): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_item_stack_page)

    private fun openAppFillIntent(): Intent = Intent().apply {
        putExtra(WidgetActionReceiver.EXTRA_CMD, WidgetActionReceiver.CMD_OPEN_APP)
    }

    private fun flipNextFillIntent(): Intent = Intent().apply {
        putExtra(WidgetActionReceiver.EXTRA_CMD, WidgetActionReceiver.CMD_FLIP_NEXT)
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        putExtra(WidgetActionReceiver.EXTRA_LAYOUT_RES, layoutRes)
    }

    override fun getViewAt(position: Int): RemoteViews {
        return when {
            kind == WidgetKinds.FOCUS -> {
                val sub = subs.getOrNull(position) ?: return emptyFallbackView()
                buildFocusCard(sub, position + 1, subs.size)
            }

            isPagedMode -> {
                val pageItems = pages.getOrNull(position) ?: return emptyFallbackView()
                buildPagedCard(pageItems, position + 1, pages.size)
            }

            kind == WidgetKinds.COMPACT -> {
                val sub = subs.getOrNull(position) ?: return emptyFallbackView()
                buildCompactRow(sub, showDivider = position > 0, rowTapIntent = openAppFillIntent())
            }

            else -> {
                val sub = subs.getOrNull(position) ?: return emptyFallbackView()
                buildPanoramaRow(sub, showDivider = position > 0, rowTapIntent = openAppFillIntent())
            }
        }
    }

    private fun buildFocusCard(
        sub: EnrichedSubscription,
        pageIdx: Int,
        totalPages: Int
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_item_focus_card)
        val bodyTapIntent = if (mode == WidgetKinds.MODE_FLIPPER && totalPages > 1) {
            flipNextFillIntent()
        } else {
            openAppFillIntent()
        }

        rv.setInt(R.id.badge_bg, "setColorFilter", sub.entity.colorHex.toInt())
        rv.setTextViewText(R.id.badge_text, sub.preset.badgeChar)
        // Badge always opens the App cleanly even in Flipper mode
        rv.setOnClickFillInIntent(R.id.badge_text, openAppFillIntent())

        bindActionPill(context, rv, sub, bodyTapIntent)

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
            val suffix = if (mode == WidgetKinds.MODE_FLIPPER) " · 轻点翻页" else ""
            rv.setTextViewText(R.id.page_index_label, "$pageIdx/$totalPages$suffix")
        } else {
            rv.setViewVisibility(R.id.page_index_label, View.GONE)
        }

        rv.setTextViewText(R.id.sub_name, sub.entity.name)
        bindUrgencyProgress(rv, sub.urgency, sub.elapsedRatio)

        val dueStr = CadenceFormat.formatMonthDay(sub.effectiveDueDate) + if (sub.isManual) " · 手动" else ""
        rv.setTextViewText(R.id.sub_due, dueStr)
        rv.setTextViewText(R.id.sub_price, CadenceFormat.formatMoney(sub.entity.price, sub.currency, sub.cycle.shortUnit))

        rv.setOnClickFillInIntent(R.id.focus_card_root, bodyTapIntent)
        return rv
    }

    private fun buildPagedCard(
        pageItems: List<EnrichedSubscription>,
        pageIdx: Int,
        totalPages: Int
    ): RemoteViews {
        val pageRv = RemoteViews(context.packageName, R.layout.widget_item_stack_page)
        pageRv.removeAllViews(R.id.page_rows_container)

        val defaultTap = if (mode == WidgetKinds.MODE_FLIPPER && totalPages > 1) {
            flipNextFillIntent()
        } else {
            openAppFillIntent()
        }

        pageItems.forEachIndexed { idx, sub ->
            val rowRv = if (kind == WidgetKinds.COMPACT) {
                buildCompactRow(sub, showDivider = idx > 0, rowTapIntent = defaultTap)
            } else {
                buildPanoramaRow(sub, showDivider = idx > 0, rowTapIntent = defaultTap)
            }
            pageRv.addView(R.id.page_rows_container, rowRv)
        }

        if (totalPages > 1) {
            pageRv.setViewVisibility(R.id.page_indicator, View.VISIBLE)
            val hint = if (mode == WidgetKinds.MODE_FLIPPER) "轻点翻页" else "上滑翻页"
            pageRv.setTextViewText(R.id.page_indicator, "$pageIdx / $totalPages · $hint")
            pageRv.setOnClickFillInIntent(R.id.page_indicator, defaultTap)
        } else {
            pageRv.setViewVisibility(R.id.page_indicator, View.GONE)
        }

        pageRv.setOnClickFillInIntent(R.id.stack_page_root, defaultTap)
        return pageRv
    }

    private fun buildCompactRow(
        sub: EnrichedSubscription,
        showDivider: Boolean,
        rowTapIntent: Intent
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
        bindActionPill(context, rv, sub, rowTapIntent)
        rv.setTextViewText(R.id.sub_price, CadenceFormat.formatMoney(sub.entity.price, sub.currency))

        rv.setOnClickFillInIntent(R.id.row_root, rowTapIntent)
        return rv
    }

    private fun buildPanoramaRow(
        sub: EnrichedSubscription,
        showDivider: Boolean,
        rowTapIntent: Intent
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
        bindActionPill(context, rv, sub, rowTapIntent)
        rv.setTextViewText(R.id.sub_price, CadenceFormat.formatMoney(sub.entity.price, sub.currency))

        rv.setOnClickFillInIntent(R.id.row_root, rowTapIntent)
        return rv
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = when {
        kind == WidgetKinds.FOCUS -> subs.getOrNull(position)?.entity?.id ?: position.toLong()
        isPagedMode -> position.toLong()
        else -> subs.getOrNull(position)?.entity?.id ?: position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
