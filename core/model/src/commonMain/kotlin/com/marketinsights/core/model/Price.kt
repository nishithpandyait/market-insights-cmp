package com.marketinsights.core.model

import kotlin.jvm.JvmInline
import kotlin.math.abs

/**
 * Fixed-point price/yield in 1/10_000 units.
 *
 * Capital-markets values must never pass through floating point: 0.1 + 0.2 != 0.3 in Double,
 * and a drifting last digit is a real business defect. A Long also avoids boxing on the hot
 * path (value class), which matters for allocation pressure on Kotlin/Native.
 */
@JvmInline
value class Price(val ticks: Long) : Comparable<Price> {

    override fun compareTo(other: Price): Int = ticks.compareTo(other.ticks)

    /** Display only (truncates). Never used for computation. */
    fun format(decimals: Int = 2): String {
        require(decimals in 0..4)
        val sign = if (ticks < 0) "-" else ""
        val absolute = abs(ticks)
        val whole = absolute / SCALE
        if (decimals == 0) return "$sign$whole"
        val fraction = (absolute % SCALE).toString().padStart(4, '0').take(decimals)
        return "$sign$whole.$fraction"
    }

    companion object {
        const val SCALE: Long = 10_000

        /** Parses "1180.25", "7.12", "-0.5". Returns null for anything malformed or > 4 decimals. */
        fun parse(text: String): Price? {
            val trimmed = text.trim().removePrefix("₹").removeSuffix("%").trim()
            if (trimmed.isEmpty()) return null
            val negative = trimmed.startsWith("-")
            val parts = trimmed.removePrefix("-").split('.')
            if (parts.size > 2) return null
            val whole = parts[0].ifEmpty { "0" }.toLongOrNull() ?: return null
            val fractionText = parts.getOrElse(1) { "" }
            if (fractionText.length > 4 || fractionText.any { !it.isDigit() }) return null
            val ticks = whole * SCALE + fractionText.padEnd(4, '0').toLong()
            return Price(if (negative) -ticks else ticks)
        }
    }
}
