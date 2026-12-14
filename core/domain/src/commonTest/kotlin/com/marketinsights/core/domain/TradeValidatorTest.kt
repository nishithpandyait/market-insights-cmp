package com.marketinsights.core.domain

import com.marketinsights.core.model.Price
import com.marketinsights.core.model.Side
import com.marketinsights.core.model.Symbol
import com.marketinsights.core.model.TradeOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class TradeValidatorTest {

    private val validator = TradeValidator(TradeLimits.Default.copy(lotSize = 5))
    private val ltp = Price.parse("1000.00")!!

    private fun order(qty: Long, limit: String? = "1000.00") =
        TradeOrder(Symbol("AXISBANK"), Side.BUY, qty, limit?.let { Price.parse(it)!! })

    @Test fun validLimitOrderPasses() {
        assertEquals(ValidationResult.Valid, validator.validate(order(10), ltp))
    }

    @Test fun zeroQuantityIsRejected() {
        val result = assertIs<ValidationResult.Invalid>(validator.validate(order(0), ltp))
        assertTrue(ValidationError.NonPositiveQuantity in result.errors)
    }

    @Test fun quantityMustRespectLotSize() {
        val result = assertIs<ValidationResult.Invalid>(validator.validate(order(7), ltp))
        assertTrue(result.errors.any { it is ValidationError.NotMultipleOfLot })
    }

    @Test fun limitOutsideCircuitBandIsRejected() {
        val result = assertIs<ValidationResult.Invalid>(validator.validate(order(10, "1100.05"), ltp))
        assertTrue(result.errors.any { it is ValidationError.OutsidePriceBand })
    }

    @Test fun marketOrderWithoutLivePriceIsRejected() {
        val result = assertIs<ValidationResult.Invalid>(validator.validate(order(10, limit = null), null))
        assertTrue(ValidationError.NoReferencePrice in result.errors)
    }

    @Test fun notionalOverflowIsCaughtNotWrapped() {
        val huge = TradeValidator(TradeLimits.Default.copy(maxQuantity = Long.MAX_VALUE))
        val result = assertIs<ValidationResult.Invalid>(huge.validate(order(Long.MAX_VALUE / 2), ltp))
        assertTrue(result.errors.any { it is ValidationError.NotionalAboveLimit })
    }

    @Test fun fixedPointParsingHasNoFloatingPointDrift() {
        assertEquals(Price(3_000), Price(Price.parse("0.1")!!.ticks + Price.parse("0.2")!!.ticks))
        assertEquals("1180.25", Price.parse("1180.25")!!.format(2))
    }
}
