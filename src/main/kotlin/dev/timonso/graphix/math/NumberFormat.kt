package dev.timonso.graphix.math

import java.math.BigDecimal
import java.math.RoundingMode

fun formatNumber(value: Double, maxDecimals: Int = 4): String {
    if (value.isNaN()) return "–"
    if (value.isInfinite()) return if (value > 0) "∞" else "-∞"
    val rounded = BigDecimal(value).setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros()
    val text = if (rounded.signum() == 0) "0" else rounded.toPlainString()
    return text.replace('.', ',')
}

fun formatPoint(x: Double, y: Double, maxDecimals: Int = 4): String =
    "(${formatNumber(x, maxDecimals)} | ${formatNumber(y, maxDecimals)})"

fun parseNumber(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()
