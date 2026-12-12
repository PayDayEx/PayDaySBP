package xyz.paydaywebapp.sbp

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

object Money {

    fun rubles(kopecks: Long, locale: Locale = Locale.getDefault()): String {
        val format = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = if (kopecks % 100 == 0L) 0 else 2
            maximumFractionDigits = 2
            isGroupingUsed = true
        }
        return format.format(BigDecimal.valueOf(kopecks, 2)) + " ₽"
    }
}
