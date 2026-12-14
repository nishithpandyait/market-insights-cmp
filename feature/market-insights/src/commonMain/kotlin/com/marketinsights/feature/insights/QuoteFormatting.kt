package com.marketinsights.feature.insights

import com.marketinsights.core.model.InstrumentType
import com.marketinsights.core.model.Price
import com.marketinsights.core.model.Quote
import kotlin.math.abs

internal fun Quote.displayPrice(): String = when (type) {
    InstrumentType.BOND -> last.format(4) + "%"
    InstrumentType.EQUITY -> "₹" + last.format(2)
}

internal fun Quote.directionArrow(): String = when {
    change.ticks > 0 -> "▲"
    change.ticks < 0 -> "▼"
    else -> "–"
}

/** Bonds: change in basis points (1 bp = 100 ticks). Equities: change in rupees. */
internal fun Quote.displayChange(): String {
    val sign = if (change.ticks > 0) "+" else ""
    val body = when (type) {
        InstrumentType.BOND -> sign + Price(change.ticks * 100).format(2) + " bp"
        InstrumentType.EQUITY -> sign + change.format(2)
    }
    return "${directionArrow()} $body"
}

/** Spoken / screen-reader description; direction is not colour-only. */
internal fun Quote.changeDescription(): String = when {
    change.ticks == 0L -> "Unchanged"
    change.ticks > 0 -> when (type) {
        InstrumentType.BOND -> "Up ${Price(change.ticks * 100).format(2)} basis points"
        InstrumentType.EQUITY -> "Up ${change.format(2)} rupees"
    }
    else -> when (type) {
        InstrumentType.BOND -> "Down ${Price(abs(change.ticks) * 100).format(2)} basis points"
        InstrumentType.EQUITY -> "Down ${Price(abs(change.ticks)).format(2)} rupees"
    }
}
