package com.cadence.subreminder.widget

import android.content.Context
import android.content.Intent
import android.os.Binder
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.cadence.subreminder.R
import com.cadence.subreminder.data.SubscriptionRepository
import kotlinx.coroutines.runBlocking

/**
 * Legacy RemoteViewsService fallback for Android 8-11 (API 26-30).
 * On Android 12+ (API 31+), WidgetCommon embeds RemoteCollectionItems directly in RemoteViews
 * so OEM background kills can never blank out the widget.
 */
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

    private var entries: List<Pair<Long, RemoteViews>> = emptyList()

    override fun onCreate() {
        reload()
    }

    override fun onDataSetChanged() {
        reload()
    }

    private fun reload() {
        val identity = Binder.clearCallingIdentity()
        try {
            val subs = runBlocking {
                runCatching { SubscriptionRepository(context).getEnrichedNow() }.getOrDefault(emptyList())
            }
            entries = WidgetPageBuilder.buildCollectionEntries(
                context = context,
                kind = kind,
                mode = mode,
                rowsPerPage = rowsPerPage,
                subs = subs
            )
        } finally {
            Binder.restoreCallingIdentity(identity)
        }
    }

    override fun onDestroy() {
        entries = emptyList()
    }

    override fun getCount(): Int = entries.size

    override fun getViewAt(position: Int): RemoteViews =
        entries.getOrNull(position)?.second
            ?: RemoteViews(context.packageName, R.layout.widget_item_focus_card)

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long =
        entries.getOrNull(position)?.first ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
