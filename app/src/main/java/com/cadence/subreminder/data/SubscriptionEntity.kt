package com.cadence.subreminder.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val price: Double,
    val currencyCode: String = CurrencyUnit.CNY.code,
    val cycleKey: String = BillingCycle.MONTHLY.key,
    val dueDateIso: String,
    val category: String = "效率与AI",
    val presetKey: String = "apple",
    val colorHex: Long = 0xFF1F1F22,
    val remindDays: Int = 3,
    val renewTypeKey: String = RenewType.AUTO.key,
    val manualRenewed: Boolean = false
)
