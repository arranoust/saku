package com.saku.finance.util

import com.saku.finance.data.model.CurrencyCode
import com.saku.finance.data.model.RecurringFrequency
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {
    private val currencyFormatters = ConcurrentHashMap<CurrencyCode, NumberFormat>()

    private fun getFormatter(currency: CurrencyCode): NumberFormat {
        return currencyFormatters.getOrPut(currency) {
            val locale = Locale.forLanguageTag(currency.languageTag)
            NumberFormat.getCurrencyInstance(locale).apply {
                this.currency = java.util.Currency.getInstance(currency.name)
                minimumFractionDigits = currency.decimals
                maximumFractionDigits = currency.decimals
            }
        }
    }

    fun formatMoney(amount: Double, currency: CurrencyCode, masked: Boolean = false): String {
        if (masked) return "${currency.symbol} ••••••"
        val safe = if (amount.isFinite()) amount else 0.0
        val formatter = getFormatter(currency)
        return synchronized(formatter) { formatter.format(safe) }
    }

    fun formatCompactMoney(amount: Double, currency: CurrencyCode): String {
        val safe = if (amount.isFinite()) amount else 0.0
        val absVal = abs(safe)
        val sign = if (safe < 0) "-" else ""
        val sym = currency.symbol
        return when {
            absVal >= 1_000_000_000 -> String.format(Locale.US, "%s%s%.1fM", sign, sym, absVal / 1_000_000_000)
            absVal >= 1_000_000 -> String.format(Locale.US, "%s%s%.1fjt", sign, sym, absVal / 1_000_000)
            absVal >= 1_000 -> "$sign$sym${(absVal / 1_000).roundToLong()}rb"
            else -> "$sign$sym${absVal.roundToLong()}"
        }
    }

    fun formatAmountInput(amount: Double): String {
        if (!amount.isFinite() || amount == 0.0) return ""
        return if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()
    }

    fun formatQuickPreset(value: Long): String {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(value)
    }

    fun todayIso(): String = LocalDate.now().toString()

    fun currentMonthKey(): String = YearMonth.now().toString()

    fun shiftMonthKey(monthKey: String, deltaMonths: Long): String {
        return runCatching {
            YearMonth.parse(monthKey).plusMonths(deltaMonths).toString()
        }.getOrDefault(currentMonthKey())
    }

    fun formatMonthLabel(monthKey: String): String {
        return runCatching {
            val ym = YearMonth.parse(monthKey)
            "${FinanceConstants.MONTH_NAMES_ID[(ym.monthValue - 1).coerceIn(0, 11)]} ${ym.year}"
        }.getOrDefault(monthKey)
    }

    fun formatMonthShort(monthKey: String): String {
        return runCatching {
            val ym = YearMonth.parse(monthKey)
            FinanceConstants.MONTH_SHORT_ID[(ym.monthValue - 1).coerceIn(0, 11)]
        }.getOrDefault(monthKey)
    }

    fun formatDateId(isoDate: String): String {
        return runCatching {
            val d = LocalDate.parse(isoDate)
            "${d.dayOfMonth} ${FinanceConstants.MONTH_SHORT_ID[(d.monthValue - 1).coerceIn(0, 11)]} ${d.year}"
        }.getOrDefault(isoDate)
    }

    fun advanceDate(isoDate: String, frequency: RecurringFrequency): String {
        val date = runCatching { LocalDate.parse(isoDate) }.getOrDefault(LocalDate.now())
        val next = when (frequency) {
            RecurringFrequency.DAILY -> date.plusDays(1)
            RecurringFrequency.WEEKLY -> date.plusWeeks(1)
            RecurringFrequency.MONTHLY -> date.plusMonths(1)
            RecurringFrequency.YEARLY -> date.plusYears(1)
        }
        return next.toString()
    }

    fun sanitizeIsoDate(date: String?): String {
        if (date.isNullOrBlank()) return todayIso()
        return runCatching { LocalDate.parse(date.trim()).toString() }.getOrDefault(todayIso())
    }

    fun sanitizeMonthKey(monthKey: String?): String {
        if (monthKey.isNullOrBlank()) return currentMonthKey()
        return runCatching { YearMonth.parse(monthKey.trim()).toString() }.getOrDefault(currentMonthKey())
    }

    fun generateId(prefix: String): String {
        val short = UUID.randomUUID().toString().replace("-", "").take(12)
        return "${prefix}_${short}"
    }
}
