package com.marketinsights.feature.insights

import com.marketinsights.core.model.InstrumentType
import com.marketinsights.core.model.Price
import com.marketinsights.core.model.Quote
import com.marketinsights.core.model.Symbol
import kotlin.test.Test
import kotlin.test.assertEquals

class QuoteFormattingTest {

    private fun bond(change: Price) = Quote(
        symbol = Symbol("GS2033"),
        name = "Govt Bond 2033",
        type = InstrumentType.BOND,
        last = Price.parse("7.1200")!!,
        change = change,
        sequence = 1L,
    )

    private fun equity(change: Price) = Quote(
        symbol = Symbol("AXISBANK"),
        name = "Axis Bank",
        type = InstrumentType.EQUITY,
        last = Price.parse("1180.25")!!,
        change = change,
        sequence = 1L,
    )

    @Test
    fun bondUpDisplayAndDescription() {
        // 25 ticks × 100 = 0.25 bp
        val quote = bond(Price(25))
        assertEquals("▲", quote.directionArrow())
        assertEquals("▲ +0.25 bp", quote.displayChange())
        assertEquals("Up 0.25 basis points", quote.changeDescription())
    }

    @Test
    fun bondDownDisplayAndDescription() {
        val quote = bond(Price(-25))
        assertEquals("▼", quote.directionArrow())
        assertEquals("▼ -0.25 bp", quote.displayChange())
        assertEquals("Down 0.25 basis points", quote.changeDescription())
    }

    @Test
    fun bondUnchangedDisplayAndDescription() {
        val quote = bond(Price(0))
        assertEquals("–", quote.directionArrow())
        assertEquals("– 0.00 bp", quote.displayChange())
        assertEquals("Unchanged", quote.changeDescription())
    }

    @Test
    fun equityUpDisplayAndDescription() {
        val quote = equity(Price.parse("2.50")!!)
        assertEquals("▲", quote.directionArrow())
        assertEquals("▲ +2.50", quote.displayChange())
        assertEquals("Up 2.50 rupees", quote.changeDescription())
    }

    @Test
    fun equityDownDisplayAndDescription() {
        val quote = equity(Price.parse("-2.50")!!)
        assertEquals("▼", quote.directionArrow())
        assertEquals("▼ -2.50", quote.displayChange())
        assertEquals("Down 2.50 rupees", quote.changeDescription())
    }

    @Test
    fun equityUnchangedDisplayAndDescription() {
        val quote = equity(Price(0))
        assertEquals("–", quote.directionArrow())
        assertEquals("– 0.00", quote.displayChange())
        assertEquals("Unchanged", quote.changeDescription())
    }
}
