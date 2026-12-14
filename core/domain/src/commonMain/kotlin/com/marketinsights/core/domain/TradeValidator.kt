package com.marketinsights.core.domain

import com.marketinsights.core.model.Price
import com.marketinsights.core.model.TradeOrder
import kotlin.math.abs

data class TradeLimits(
    val maxQuantity: Long,
    val lotSize: Long,
    /** Allowed distance of a limit price from the last traded price, in percent (circuit band). */
    val priceBandPercent: Long,
    val maxNotional: Price,
) {
    companion object {
        val Default = TradeLimits(
            maxQuantity = 100_000,
            lotSize = 1,
            priceBandPercent = 10,
            maxNotional = Price(50_000_000L * Price.SCALE), // ₹5 crore
        )
    }
}

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(val errors: List<ValidationError>) : ValidationResult
}

sealed interface ValidationError {
    val message: String

    data object NonPositiveQuantity : ValidationError {
        override val message = "Quantity must be greater than zero"
    }
    data class QuantityAboveLimit(val max: Long) : ValidationError {
        override val message = "Quantity exceeds the per-order limit of $max"
    }
    data class NotMultipleOfLot(val lotSize: Long) : ValidationError {
        override val message = "Quantity must be a multiple of the lot size ($lotSize)"
    }
    data object NonPositivePrice : ValidationError {
        override val message = "Limit price must be greater than zero"
    }
    data class OutsidePriceBand(val lower: Price, val upper: Price) : ValidationError {
        override val message = "Limit price must be between ${lower.format()} and ${upper.format()}"
    }
    data class NotionalAboveLimit(val max: Price) : ValidationError {
        override val message = "Order value exceeds the limit of ${max.format(0)}"
    }
    data object NoReferencePrice : ValidationError {
        override val message = "No live price yet; place a limit order instead"
    }
}

/**
 * Pure, synchronous, platform-agnostic pre-trade checks. Shared by Android, iOS and Desktop,
 * so every platform rejects exactly the same orders with exactly the same messages.
 * All arithmetic is integer (fixed-point) and overflow-safe.
 */
class TradeValidator(private val limits: TradeLimits = TradeLimits.Default) {

    fun validate(order: TradeOrder, lastTradedPrice: Price?): ValidationResult {
        val errors = buildList {
            if (order.quantity <= 0) {
                add(ValidationError.NonPositiveQuantity)
            } else {
                if (order.quantity > limits.maxQuantity) add(ValidationError.QuantityAboveLimit(limits.maxQuantity))
                if (order.quantity % limits.lotSize != 0L) add(ValidationError.NotMultipleOfLot(limits.lotSize))
            }

            val limit = order.limitPrice
            if (limit != null) {
                if (limit.ticks <= 0) {
                    add(ValidationError.NonPositivePrice)
                } else if (lastTradedPrice != null) {
                    val band = lastTradedPrice.ticks * limits.priceBandPercent / 100
                    if (abs(limit.ticks - lastTradedPrice.ticks) > band) {
                        add(
                            ValidationError.OutsidePriceBand(
                                lower = Price(lastTradedPrice.ticks - band),
                                upper = Price(lastTradedPrice.ticks + band),
                            )
                        )
                    }
                }
            } else if (lastTradedPrice == null) {
                add(ValidationError.NoReferencePrice)
            }

            val reference = limit ?: lastTradedPrice
            if (reference != null && reference.ticks > 0 && order.quantity > 0) {
                val overflows = order.quantity > Long.MAX_VALUE / reference.ticks
                if (overflows || order.quantity * reference.ticks > limits.maxNotional.ticks) {
                    add(ValidationError.NotionalAboveLimit(limits.maxNotional))
                }
            }
        }
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }
}
