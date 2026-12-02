package com.billingpro.admin.utils

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {
    fun format(amount: Double, currencySymbol: String = "₹", currencyCode: String = "INR"): String {
        val locale = if (currencyCode.equals("INR", ignoreCase = true)) {
            Locale("en", "IN")
        } else {
            Locale.US
        }
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val sign = if (amount < 0) "-" else ""
        return "$sign$currencySymbol${formatter.format(abs(amount))}"
    }

    fun formatCompact(amount: Double, currencySymbol: String = "₹"): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 10_000_000 -> String.format(Locale.US, "%s%s%.2fCr", sign, currencySymbol, absVal / 10_000_000.0)
            absVal >= 100_000 -> String.format(Locale.US, "%s%s%.2fL", sign, currencySymbol, absVal / 100_000.0)
            absVal >= 1_000 -> String.format(Locale.US, "%s%s%.1fK", sign, currencySymbol, absVal / 1_000.0)
            else -> String.format(Locale.US, "%s%s%.0f", sign, currencySymbol, absVal)
        }
    }
}
