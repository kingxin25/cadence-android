package com.cadence.subreminder.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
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

object WidgetKinds {
    const val FOCUS = "focus"
    const val COMPACT = "compact"
    const val PANORAMA = "panorama"

    const val MODE_STACK = "stack"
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
        val options = manager.getAppWidgetOptions(appWidgetId)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)

        val spec = resolveLayoutSpec(kind, minH)
        val rv = RemoteViews(context.packageName, spec.layoutRes)

        if (spec.mode == WidgetKinds.MODE_SCROLL) {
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
                    rv.setTextViewText(R.id.footer_hint, "滑动查看全部")

                    if (nextUnpaid != null) {
                        rv.setViewVisibility(R.id.hero_next_chip, View.VISIBLE)
                        rv.setTextViewText(R.id.hero_next_chip, "最近：${nextUnpaid.remainText}")
                        rv.setInt(R.id.hero_next_chip, "setBackgroundResource", urgencyPillBgRes(nextUnpaid.urgency))
                        rv.setTextColor(R.id.hero_next_chip, ContextCompat.getColor(context, urgencyColorRes(nextUnpaid.urgency)))
                    } else {
                        rv.setViewVisibility(R.id.hero_next_chip, View.GONE)
                    }
                }
            }
        }

        // Open App on clicking empty/outer chrome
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

        // PendingIntent template for item clicks & direct manual-renew button taps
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
        rv.setEmptyView(spec.adapterViewId, R.id.widget_empty_view)

        // Tap-to-recover on empty/fallback card so even after an aggressive launcher cache wipe, one tap heals all pages!
        val recoverIntent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = WidgetActionReceiver.ACTION_WIDGET_ITEM_CLICK
            putExtra(WidgetActionReceiver.EXTRA_CMD, WidgetActionReceiver.CMD_FORCE_REFRESH)
        }
        val recoverPi = PendingIntent.getBroadcast(
            context,
            appWidgetId * 10 + 2,
            recoverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        rv.setOnClickPendingIntent(R.id.widget_empty_view, recoverPi)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+ RemoteCollectionItems: embeds all pages directly inside the launcher's RemoteViews!
            // Completely immune to OEM background process kills / RemoteViewsService disconnection blanks!
            val entries = WidgetPageBuilder.buildCollectionEntries(
                context = context,
                kind = kind,
                mode = spec.mode,
                rowsPerPage = spec.rowsPerPage,
                subs = subs
            )
            val builder = RemoteViews.RemoteCollectionItems.Builder()
                .setHasStableIds(true)
                .setViewTypeCount(1)
            entries.forEach { (itemId, itemRv) ->
                builder.addItem(itemId, itemRv)
            }
            rv.setRemoteAdapter(spec.adapterViewId, builder.build())
            manager.updateAppWidget(appWidgetId, rv)
        } else {
            // Android 8-11 legacy RemoteViewsService fallback
            val serviceIntent = Intent(context, CadenceWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(CadenceWidgetService.EXTRA_KIND, kind)
                putExtra(CadenceWidgetService.EXTRA_MODE, spec.mode)
                putExtra(CadenceWidgetService.EXTRA_ROWS_PER_PAGE, spec.rowsPerPage)
                data = Uri.parse("cadence://widget/$kind/${spec.mode}/${spec.rowsPerPage}/$appWidgetId")
            }
            @Suppress("DEPRECATION")
            rv.setRemoteAdapter(spec.adapterViewId, serviceIntent)
            manager.updateAppWidget(appWidgetId, rv)
            manager.notifyAppWidgetViewDataChanged(appWidgetId, spec.adapterViewId)
        }
    }

    private fun resolveLayoutSpec(kind: String, minH: Int): WidgetLayoutSpec {
        return when (kind) {
            WidgetKinds.FOCUS -> {
                val h = if (minH > 0) minH else 155
                if (h >= 126) {
                    WidgetLayoutSpec(WidgetKinds.MODE_STACK, 1, R.layout.widget_focus_2x2_stack, R.id.widget_stack_view)
                } else {
                    WidgetLayoutSpec(WidgetKinds.MODE_SCROLL, 1, R.layout.widget_focus_2x2_scroll, R.id.widget_list_view)
                }
            }

            WidgetKinds.COMPACT -> {
                val h = if (minH > 0) minH else 190
                val usable = (h * 0.90f - 44f).toInt()
                val fit = usable / 44
                if (fit >= 2) {
                    WidgetLayoutSpec(WidgetKinds.MODE_STACK, fit.coerceAtMost(5), R.layout.widget_compact_4x2_stack, R.id.widget_stack_view)
                } else {
                    WidgetLayoutSpec(WidgetKinds.MODE_SCROLL, 1, R.layout.widget_compact_4x2_scroll, R.id.widget_list_view)
                }
            }

            else -> {
                val h = if (minH > 0) minH else 360
                val usable = (h * 0.90f - 140f).toInt()
                val fit = usable / 48
                if (fit >= 2) {
                    WidgetLayoutSpec(WidgetKinds.MODE_STACK, fit.coerceAtMost(7), R.layout.widget_panorama_4x4_stack, R.id.widget_stack_view)
                } else {
                    WidgetLayoutSpec(WidgetKinds.MODE_SCROLL, 1, R.layout.widget_panorama_4x4_scroll, R.id.widget_list_view)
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

fun bindActionPill(context: Context, rv: RemoteViews, sub: EnrichedSubscription) {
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
        rv.setOnClickFillInIntent(
            R.id.action_pill,
            Intent().apply {
                putExtra(WidgetActionReceiver.EXTRA_CMD, WidgetActionReceiver.CMD_OPEN_APP)
            }
        )
    }
}
