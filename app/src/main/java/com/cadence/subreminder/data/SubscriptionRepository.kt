package com.cadence.subreminder.data

import android.content.Context
import com.cadence.subreminder.widget.WidgetRefreshHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class SubscriptionRepository(private val context: Context) {
    private val dao = CadenceDatabase.getInstance(context).subscriptionDao()

    fun observeEnriched(): Flow<List<EnrichedSubscription>> =
        dao.observeAll().map { list ->
            val today = LocalDate.now()
            list.map { CadenceFormat.enrich(it, today) }
                .sortedWith(compareBy<EnrichedSubscription> { it.daysLeft }.thenByDescending { it.priceCny })
        }

    suspend fun getEnrichedNow(): List<EnrichedSubscription> {
        ensureSeeded()
        val today = LocalDate.now()
        return dao.getAllNow()
            .map { CadenceFormat.enrich(it, today) }
            .sortedWith(compareBy<EnrichedSubscription> { it.daysLeft }.thenByDescending { it.priceCny })
    }

    suspend fun ensureSeeded() {
        if (dao.count() > 0) return
        val today = LocalDate.now()
        val seed = listOf(
            SubscriptionEntity(
                name = "Apple One 家庭版",
                price = 68.0,
                currencyCode = CurrencyUnit.CNY.code,
                cycleKey = BillingCycle.MONTHLY.key,
                dueDateIso = today.plusDays(2).toString(),
                category = "影音娱乐",
                presetKey = "apple",
                colorHex = 0xFF1F1F22,
                remindDays = 3,
                renewTypeKey = RenewType.AUTO.key,
                manualRenewed = false
            ),
            SubscriptionEntity(
                name = "ChatGPT Plus",
                price = 20.0,
                currencyCode = CurrencyUnit.USD.code,
                cycleKey = BillingCycle.MONTHLY.key,
                dueDateIso = today.plusDays(5).toString(),
                category = "效率与AI",
                presetKey = "ai",
                colorHex = 0xFF159976,
                remindDays = 3,
                renewTypeKey = RenewType.MANUAL.key,
                manualRenewed = false
            ),
            SubscriptionEntity(
                name = "哔哩哔哩大会员",
                price = 25.0,
                currencyCode = CurrencyUnit.CNY.code,
                cycleKey = BillingCycle.MONTHLY.key,
                dueDateIso = today.plusDays(8).toString(),
                category = "影音娱乐",
                presetKey = "bili",
                colorHex = 0xFFFB7299,
                remindDays = 1,
                renewTypeKey = RenewType.MANUAL.key,
                manualRenewed = false
            ),
            SubscriptionEntity(
                name = "iCloud+ 2TB",
                price = 68.0,
                currencyCode = CurrencyUnit.CNY.code,
                cycleKey = BillingCycle.MONTHLY.key,
                dueDateIso = today.plusDays(13).toString(),
                category = "云端存储",
                presetKey = "icloud",
                colorHex = 0xFF2D7FF9,
                remindDays = 3,
                renewTypeKey = RenewType.AUTO.key,
                manualRenewed = false
            ),
            SubscriptionEntity(
                name = "Spotify 个人版",
                price = 38.0,
                currencyCode = CurrencyUnit.CNY.code,
                cycleKey = BillingCycle.MONTHLY.key,
                dueDateIso = today.plusDays(18).toString(),
                category = "影音娱乐",
                presetKey = "music",
                colorHex = 0xFF1DB954,
                remindDays = 3,
                renewTypeKey = RenewType.AUTO.key,
                manualRenewed = false
            ),
            SubscriptionEntity(
                name = "Notion Plus",
                price = 10.0,
                currencyCode = CurrencyUnit.USD.code,
                cycleKey = BillingCycle.MONTHLY.key,
                dueDateIso = today.plusDays(24).toString(),
                category = "效率与AI",
                presetKey = "notion",
                colorHex = 0xFF32302C,
                remindDays = 7,
                renewTypeKey = RenewType.AUTO.key,
                manualRenewed = false
            ),
            SubscriptionEntity(
                name = "百度网盘 SVIP",
                price = 263.0,
                currencyCode = CurrencyUnit.CNY.code,
                cycleKey = BillingCycle.YEARLY.key,
                dueDateIso = today.plusDays(58).toString(),
                category = "云端存储",
                presetKey = "drive",
                colorHex = 0xFF2864FF,
                remindDays = 7,
                renewTypeKey = RenewType.MANUAL.key,
                manualRenewed = false
            )
        )
        dao.insertAll(seed)
    }

    suspend fun upsert(entity: SubscriptionEntity) {
        if (entity.id == 0L) {
            dao.insert(entity)
        } else {
            dao.update(entity)
        }
        WidgetRefreshHelper.updateAll(context)
    }

    suspend fun delete(entity: SubscriptionEntity) {
        dao.delete(entity)
        WidgetRefreshHelper.updateAll(context)
    }

    suspend fun toggleManualRenew(id: Long): SubscriptionEntity? {
        val current = dao.getById(id) ?: return null
        val updated = current.copy(manualRenewed = !current.manualRenewed)
        dao.update(updated)
        WidgetRefreshHelper.updateAll(context)
        return updated
    }

    suspend fun advanceOneCycle(id: Long): SubscriptionEntity? {
        val current = dao.getById(id) ?: return null
        val cycle = BillingCycle.fromKey(current.cycleKey)
        val curDate = runCatching { LocalDate.parse(current.dueDateIso) }.getOrDefault(LocalDate.now())
        val nextDate = cycle.advance(curDate)
        val updated = current.copy(
            dueDateIso = nextDate.toString(),
            manualRenewed = false
        )
        dao.update(updated)
        WidgetRefreshHelper.updateAll(context)
        return updated
    }
}
