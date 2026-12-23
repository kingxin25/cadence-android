package com.cadence.subreminder.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CurrencyUnit(
    val code: String,
    val symbol: String,
    val displayPill: String,
    val cnName: String,
    val rateToCny: Double
) {
    CNY("CNY", "¥", "¥ CNY", "人民币", 1.0),
    USD("USD", "$", "$ USD", "美元", 7.25),
    HKD("HKD", "HK$", "HK$ HKD", "港币", 0.93),
    EUR("EUR", "€", "€ EUR", "欧元", 7.85),
    GBP("GBP", "£", "£ GBP", "英镑", 9.15),
    JPY("JPY", "JP¥", "JP¥ JPY", "日元", 0.048),
    TWD("TWD", "NT$", "NT$ TWD", "新台币", 0.225);

    companion object {
        fun fromCode(code: String?): CurrencyUnit =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CNY
    }
}

enum class BillingCycle(
    val key: String,
    val label: String,
    val fullLabel: String,
    val shortUnit: String,
    val approxDays: Int,
    val monthlyFactor: Double
) {
    WEEKLY("weekly", "周付", "按周续费 (周付)", "/周", 7, 4.333),
    MONTHLY("monthly", "月付", "按月续费 (月付)", "/月", 30, 1.0),
    QUARTERLY("quarterly", "季付", "按季续费 (季付)", "/季", 90, 1.0 / 3.0),
    YEARLY("yearly", "年付", "按年续费 (年付)", "/年", 365, 1.0 / 12.0);

    fun advance(date: LocalDate): LocalDate = when (this) {
        WEEKLY -> date.plusWeeks(1)
        MONTHLY -> date.plusMonths(1)
        QUARTERLY -> date.plusMonths(3)
        YEARLY -> date.plusYears(1)
    }

    companion object {
        fun fromKey(key: String?): BillingCycle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: MONTHLY
    }
}

enum class RenewType(val key: String, val label: String) {
    AUTO("auto", "自动续费"),
    MANUAL("manual", "手动续费");

    companion object {
        fun fromKey(key: String?): RenewType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: AUTO
    }
}

enum class UrgencyLevel {
    URGENT, // <= 3 days
    SOON,   // 4..10 days
    CALM    // > 10 days or manually renewed
}

data class ServicePreset(
    val key: String,
    val shortLabel: String,
    val badgeChar: String,
    val defaultName: String,
    val defaultPrice: Double,
    val defaultCurrency: CurrencyUnit,
    val defaultCycle: BillingCycle,
    val defaultCategory: String,
    val colorHex: Long
)

object ServicePresets {
    val CATEGORIES = listOf("效率与AI", "影音娱乐", "云端存储", "生活服务")

    val ALL = listOf(
        ServicePreset("apple", "Apple", "A", "Apple One 家庭版", 68.0, CurrencyUnit.CNY, BillingCycle.MONTHLY, "影音娱乐", 0xFF1F1F22),
        ServicePreset("ai", "AI 工具", "G", "ChatGPT Plus", 20.0, CurrencyUnit.USD, BillingCycle.MONTHLY, "效率与AI", 0xFF159976),
        ServicePreset("icloud", "iCloud+", "C", "iCloud+ 2TB", 68.0, CurrencyUnit.CNY, BillingCycle.MONTHLY, "云端存储", 0xFF2D7FF9),
        ServicePreset("bili", "哔哩哔哩", "B", "哔哩哔哩大会员", 25.0, CurrencyUnit.CNY, BillingCycle.MONTHLY, "影音娱乐", 0xFFFB7299),
        ServicePreset("music", "音乐", "S", "Spotify 个人版", 38.0, CurrencyUnit.CNY, BillingCycle.MONTHLY, "影音娱乐", 0xFF1DB954),
        ServicePreset("notion", "效率办公", "N", "Notion Plus", 10.0, CurrencyUnit.USD, BillingCycle.MONTHLY, "效率与AI", 0xFF32302C),
        ServicePreset("drive", "网盘", "D", "百度网盘 SVIP", 263.0, CurrencyUnit.CNY, BillingCycle.YEARLY, "云端存储", 0xFF2864FF),
        ServicePreset("life", "生活会员", "P", "京东 PLUS 年卡", 99.0, CurrencyUnit.CNY, BillingCycle.YEARLY, "生活服务", 0xFFD97B16)
    )

    fun byKey(key: String?): ServicePreset =
        ALL.firstOrNull { it.key == key } ?: ALL.first()
}

data class EnrichedSubscription(
    val entity: SubscriptionEntity,
    val currency: CurrencyUnit,
    val cycle: BillingCycle,
    val renewType: RenewType,
    val effectiveDueDate: LocalDate,
    val daysLeft: Int,
    val urgency: UrgencyLevel,
    val priceCny: Double,
    val monthlyNormCny: Double,
    val elapsedRatio: Float,
    val remainText: String
) {
    val isManual: Boolean get() = renewType == RenewType.MANUAL
    val isManualRenewed: Boolean get() = isManual && entity.manualRenewed
    val preset: ServicePreset get() = ServicePresets.byKey(entity.presetKey)
}

object CadenceFormat {
    fun formatPriceNumber(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (abs(rounded - rounded.toLong().toDouble()) < 0.001) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }

    fun formatMoney(value: Double, currency: CurrencyUnit, includeUnit: String = ""): String =
        "${currency.symbol}${formatPriceNumber(value)}$includeUnit"

    fun formatRmb(value: Double, includeUnit: String = ""): String =
        "¥${formatPriceNumber(value)}$includeUnit"

    fun formatRmbInt(value: Double): String =
        String.format(Locale.US, "¥%,d", value.roundToInt())

    fun formatMonthDay(date: LocalDate): String =
        "${date.monthValue}月${date.dayOfMonth}日"

    fun formatWeekdayCn(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.MONDAY -> "周一"
        DayOfWeek.TUESDAY -> "周二"
        DayOfWeek.WEDNESDAY -> "周三"
        DayOfWeek.THURSDAY -> "周四"
        DayOfWeek.FRIDAY -> "周五"
        DayOfWeek.SATURDAY -> "周六"
        DayOfWeek.SUNDAY -> "周日"
    }

    fun formatMonthDayWeekday(date: LocalDate): String =
        "${formatMonthDay(date)} ${formatWeekdayCn(date.dayOfWeek)}"

    fun enrich(entity: SubscriptionEntity, today: LocalDate = LocalDate.now()): EnrichedSubscription {
        val currency = CurrencyUnit.fromCode(entity.currencyCode)
        val cycle = BillingCycle.fromKey(entity.cycleKey)
        val renewType = RenewType.fromKey(entity.renewTypeKey)

        var due = runCatching { LocalDate.parse(entity.dueDateIso) }.getOrDefault(today)
        var guard = 0
        // Auto-roll past dates for auto-renewal subscriptions so countdowns stay current
        while (ChronoUnit.DAYS.between(today, due) < 0 && guard < 36) {
            due = cycle.advance(due)
            guard++
        }

        val daysLeft = ChronoUnit.DAYS.between(today, due).toInt().coerceAtLeast(0)
        val isManualRenewed = renewType == RenewType.MANUAL && entity.manualRenewed
        val urgency = when {
            isManualRenewed -> UrgencyLevel.CALM
            daysLeft <= 3 -> UrgencyLevel.URGENT
            daysLeft <= 10 -> UrgencyLevel.SOON
            else -> UrgencyLevel.CALM
        }

        val priceCny = entity.price * currency.rateToCny
        val monthlyNormCny = priceCny * cycle.monthlyFactor
        val elapsed = max(0.08f, min(1f, 1f - daysLeft.toFloat() / cycle.approxDays.toFloat()))
        val remainText = when (daysLeft) {
            0 -> "今天到期"
            1 -> "明天到期"
            else -> "剩 $daysLeft 天"
        }

        return EnrichedSubscription(
            entity = entity,
            currency = currency,
            cycle = cycle,
            renewType = renewType,
            effectiveDueDate = due,
            daysLeft = daysLeft,
            urgency = urgency,
            priceCny = priceCny,
            monthlyNormCny = monthlyNormCny,
            elapsedRatio = elapsed,
            remainText = remainText
        )
    }
}
