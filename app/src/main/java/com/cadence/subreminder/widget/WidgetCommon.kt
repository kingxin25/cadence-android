package com.cadence.subreminder.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.cadence.subreminder.MainActivity
import com.cadence.subreminder.R
import com.cadence.subreminder.data.CadenceFormat
import com.cadence.subreminder.data.EnrichedSubscription
import com.cadence.subreminder.data.SubscriptionRepository
import com.cadence.subreminder.data.UrgencyLevel
import kotlin.math.roundToInt

enum class WidgetInteractionMode(
    val key: String,
    val shortTitle: String,
    val subtitle: String
) {
    SCROLL("scroll", "A · 平整滑屏", "纯平无堆叠 · 手指上下滑 · 贴边滚动条不压价格"),
    FLIPPER("flipper", "B · 纯平翻页", "纯平无堆叠 · 向上翻页动画 · 轻点翻页 / 矮屏转滚动"),
    STACK("stack", "C · 上滑卡片", "手指上滑翻页 · 去蓝框弱化堆叠 · 矮屏转滚动");

    companion object {
        fun fromKey(key: String?): WidgetInteractionMode =
            entries.firstOrNull { it.key == key } ?: SCROLL
    }
}

object WidgetPrefs {
    private const val PREF_NAME = "cadence_widget_prefs"
    private const val KEY_MODE = "widget_interaction_mode"

    fun getMode(context: Context): WidgetInteractionMode {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return WidgetInteractionMode.fromKey(sp.getString(KEY_MODE, WidgetInteractionMode.SCROLL.key))
    }

    fun setMode(context: Context, mode: WidgetInteractionMode) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODE, mode.key)
            .apply()
    }
}

object WidgetKinds {
    const val FOCUS = "focus"
    const val COMPACT = "compact"
    const val PANORAMA = "panorama"

    const val MODE_STACK = "stack"
    const val MODE_FLIPPER = "flipper"
    const val MODE_SCROLL = "scroll"
}

object WidgetRefreshHelper {
    suspend fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val subs = SubscriptionRepository(context).getEnrichedNow()

        updateProvider(context, manager, FocusWidget2x2Receiver::class.java, WidgetKinds.FOCUS, subs)
        updateProvider(context, manager, CompactWidget4x2Receiver::class.java, WidgetKinds.COMPACT, subs)
        updateProvider(context, manager, PanoramaWidget4x4Receiver::class.java, WidgetKinds.PANORAMA, subs)
    }

    fun updateSingle(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        kind: String,
        subs: List<EnrichedSubscription>
    ) {
        val userMode = WidgetPrefs.getMode(context)
        val options = manager.getAppWidgetOptions(appWidgetId)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)

        val spec = resolveLayoutSpec(kind, userMode, minH)
        val rv = RemoteViews(context.packageName, spec.layoutRes)

        // Header / Hero / Footer text bindings
        when (kind) {
            WidgetKinds.COMPACT -> {
                val next30Rmb = subs.filter { it.daysLeft <= 30 && !it.isManualRenewed }.sumOf { it.priceCny }
                rv.setTextViewText(R.id.header_title, "近期续费清单 · ${subs.size}项")
                rv.setTextViewText(R.id.header_summary, "30天待付 ${CadenceFormat.formatRmb(next30Rmb)}")
            }

            WidgetKinds.PANORAMA -> {
                val monthlyAvgRmb = subs.sumOf { it.monthlyNormCny }
                val yearlyEstRmb = monthlyAvgRmb * 12.0
                val next7Rmb = subs.filter { it.daysLeft <= 7 && !it.isManualRenewed }.sumOf { it.priceCny }
                val nextUnpaid = subs.firstOrNull { !it.isManualRenewed } ?: subs.firstOrNull()

                rv.setTextViewText(R.id.hero_eyebrow, "月均订阅支出 (RMB) · ${subs.size} 项生效")
                rv.setTextViewText(R.id.hero_monthly, "${CadenceFormat.formatRmb(monthlyAvgRmb)}/月")
                rv.setTextViewText(R.id.hero_next7, "未来 7 天待付 ${CadenceFormat.formatRmb(next7Rmb)}")
                rv.setTextViewText(R.id.footer_yearly, "年度预估 ${CadenceFormat.formatRmbInt(yearlyEstRmb)}")

                if (nextUnpaid != null) {
                    rv.setViewVisibility(R.id.hero_next_chip, View.VISIBLE)
                    rv.setTextViewText(R.id.hero_next_chip, "最近：${nextUnpaid.remainText}")
                    rv.setInt(R.id.hero_next_chip, "setBackgroundResource", urgencyPillBgRes(nextUnpaid.urgency))
                    rv.setTextColor(R.id.hero_next_chip, ContextCompat.getColor(context, urgencyColorRes(nextUnpaid.urgency)))
                } else {
                    rv.setViewVisibility(R.id.hero_next_chip, View.GONE)
                }

                val pageCount = if (spec.mode != WidgetKinds.MODE_SCROLL && subs.isNotEmpty()) {
                    (subs.size + spec.rowsPerPage - 1) / spec.rowsPerPage
                } else 1
                val hint = when {
                    spec.mode == WidgetKinds.MODE_SCROLL -> "上下滑动查看全部"
                    spec.mode == WidgetKinds.MODE_FLIPPER && pageCount > 1 -> "轻点列表向上翻页 · 共${pageCount}页"
                    spec.mode == WidgetKinds.MODE_STACK && pageCount > 1 -> "上滑翻页 · 共${pageCount}页"
                    else -> "续律 · 实时同步"
                }
                rv.setTextViewText(R.id.footer_hint, hint)
            }
        }

        // Open App on clicking non-list chrome (header / hero / footer)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPi = PendingIntent.getActivity(
            context,
            appWidgetId * 10,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        rv.setOnClickPendingIntent(R.id.widget_root, openAppPi)

        // Bind RemoteViewsService to the chosen adapter view (ListView / AdapterViewFlipper / StackView)
        val serviceIntent = Intent(context, CadenceWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(CadenceWidgetService.EXTRA_KIND, kind)
            putExtra(CadenceWidgetService.EXTRA_MODE, spec.mode)
            putExtra(CadenceWidgetService.EXTRA_ROWS_PER_PAGE, spec.rowsPerPage)
            putExtra(CadenceWidgetService.EXTRA_LAYOUT_RES, spec.layoutRes)
            data = Uri.parse("cadence://widget/$kind/${spec.mode}/${spec.rowsPerPage}/$appWidgetId")
        }
        @Suppress("DEPRECATION")
        rv.setRemoteAdapter(spec.adapterViewId, serviceIntent)
        rv.setEmptyView(spec.adapterViewId, R.id.widget_empty_view)

        // PendingIntent template for interactive clicks (manual renew, flipper next-page, or open app)
        val templateIntent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = WidgetActionReceiver.ACTION_WIDGET_ITEM_CLICK
        }
        val templatePi = PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 1,
            templateIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        rv.setPendingIntentTemplate(spec.adapterViewId, templatePi)

        manager.updateAppWidget(appWidgetId, rv)
        manager.notifyAppWidgetViewDataChanged(appWidgetId, spec.adapterViewId)
    }

    private fun resolveLayoutSpec(
        kind: String,
        userMode: WidgetInteractionMode,
        minH: Int
    ): WidgetLayoutSpec {
        return when (kind) {
            WidgetKinds.FOCUS -> {
                val h = if (minH > 0) minH else 155
                val canFitPage = h >= 126
                when {
                    userMode == WidgetInteractionMode.SCROLL || !canFitPage ->
                        WidgetLayoutSpec(WidgetKinds.MODE_SCROLL, 1, R.layout.widget_focus_2x2_scroll, R.id.widget_list_view)
                    userMode == WidgetInteractionMode.FLIPPER ->
                        WidgetLayoutSpec(WidgetKinds.MODE_FLIPPER, 1, R.layout.widget_focus_2x2_flipper, R.id.widget_flipper_view)
                    else ->
                        WidgetLayoutSpec(WidgetKinds.MODE_STACK, 1, R.layout.widget_focus_2x2_stack, R.id.widget_stack_view)
                }
            }

            WidgetKinds.COMPACT -> {
                val h = if (minH > 0) minH else 185
                val fit = ((h - 60) / 44)
                val canFitPage = fit >= 2
                when {
                    userMode == WidgetInteractionMode.SCROLL || !canFitPage ->
                        WidgetLayoutSpec(WidgetKinds.MODE_SCROLL, 1, R.layout.widget_compact_4x2_scroll, R.id.widget_list_view)
                    userMode == WidgetInteractionMode.FLIPPER ->
                        WidgetLayoutSpec(WidgetKinds.MODE_FLIPPER, fit.coerceAtMost(6), R.layout.widget_compact_4x2_flipper, R.id.widget_flipper_view)
                    else ->
                        WidgetLayoutSpec(WidgetKinds.MODE_STACK, fit.coerceAtMost(6), R.layout.widget_compact_4x2_stack, R.id.widget_stack_view)
                }
            }

            else -> {
                val h = if (minH > 0) minH else 350
                val fit = ((h - 156) / 48)
                val canFitPage = fit >= 2
                when {
                    userMode == WidgetInteractionMode.SCROLL || !canFitPage ->
                        WidgetLayoutSpec(WidgetKinds.MODE_SCROLL, 1, R.layout.widget_panorama_4x4_scroll, R.id.widget_list_view)
                    userMode == WidgetInteractionMode.FLIPPER ->
                        WidgetLayoutSpec(WidgetKinds.MODE_FLIPPER, fit.coerceAtMost(8), R.layout.widget_panorama_4x4_flipper, R.id.widget_flipper_view)
                    else ->
                        WidgetLayoutSpec(WidgetKinds.MODE_STACK, fit.coerceAtMost(8), R.layout.widget_panorama_4x4_stack, R.id.widget_stack_view)
                }
            }
        }
    }

    private fun updateProvider(
        context: Context,
        manager: AppWidgetManager,
        receiverClass: Class<*>,
        kind: String,
        subs: List<EnrichedSubscription>
    ) {
        val ids = manager.getAppWidgetIds(ComponentName(context, receiverClass))
        ids.forEach { id ->
            updateSingle(context, manager, id, kind, subs)
        }
    }
}

private data class WidgetLayoutSpec(
    val mode: String,
    val rowsPerPage: Int,
    val layoutRes: Int,
    val adapterViewId: Int
)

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

fun bindUrgencyProgress(rv: RemoteViews, urgency: UrgencyLevel, elapsedRatio: Float) {
    val pct = (elapsedRatio * 100f).roundToInt().coerceIn(4, 100)
    rv.setViewVisibility(R.id.progress_urgent, if (urgency == UrgencyLevel.URGENT) View.VISIBLE else View.GONE)
    rv.setViewVisibility(R.id.progress_soon, if (urgency == UrgencyLevel.SOON) View.VISIBLE else View.GONE)
    rv.setViewVisibility(R.id.progress_calm, if (urgency == UrgencyLevel.CALM) View.VISIBLE else View.GONE)
    val activeId = when (urgency) {
        UrgencyLevel.URGENT -> R.id.progress_urgent
        UrgencyLevel.SOON -> R.id.progress_soon
        UrgencyLevel.CALM -> R.id.progress_calm
    }
    rv.setProgressBar(activeId, 100, pct, false)
}

fun bindActionPill(
    context: Context,
    rv: RemoteViews,
    sub: EnrichedSubscription,
    defaultTapIntent: Intent
) {
    if (sub.isManual) {
        val bgRes = if (sub.isManualRenewed) R.drawable.widget_pill_calm else R.drawable.widget_pill_action
        val textColor = if (sub.isManualRenewed) ContextCompat.getColor(context, R.color.widget_calm) else Color.WHITE
        val label = if (sub.isManualRenewed) "✓ 已续费" else "续费"
        rv.setInt(R.id.action_pill, "setBackgroundResource", bgRes)
        rv.setTextColor(R.id.action_pill, textColor)
        rv.setTextViewText(R.id.action_pill, label)
        rv.setOnClickFillInIntent(
            R.id.action_pill,
            Intent().apply {
                putExtra(WidgetActionReceiver.EXTRA_CMD, WidgetActionReceiver.CMD_TOGGLE_RENEW)
                putExtra(WidgetActionReceiver.EXTRA_SUB_ID, sub.entity.id)
            }
        )
    } else {
        rv.setInt(R.id.action_pill, "setBackgroundResource", urgencyPillBgRes(sub.urgency))
        rv.setTextColor(R.id.action_pill, ContextCompat.getColor(context, urgencyColorRes(sub.urgency)))
        rv.setTextViewText(R.id.action_pill, sub.remainText)
        rv.setOnClickFillInIntent(R.id.action_pill, defaultTapIntent)
    }
}
