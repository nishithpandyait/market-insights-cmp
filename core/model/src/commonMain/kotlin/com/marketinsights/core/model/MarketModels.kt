package com.marketinsights.core.model

import kotlin.jvm.JvmInline

@JvmInline
value class Symbol(val value: String)

enum class InstrumentType { BOND, EQUITY }

/**
 * One immutable market snapshot for an instrument.
 * For BOND, [last] is the yield (%); for EQUITY it is the last traded price.
 * [sequence] is a monotonic counter from the feed, useful for detecting out-of-order ticks.
 */
data class Quote(
    val symbol: Symbol,
    val name: String,
    val type: InstrumentType,
    val last: Price,
    val change: Price,
    val sequence: Long,
)

enum class Rating { BUY, HOLD, SELL }

/**
 * Quant-style overview scores (0–100) shown on the research sheet.
 * Lower [valuation] means more expensive, matching common research-desk framing.
 */
data class InsightScores(
    val financialStrength: Int,
    val valuation: Int,
    val technical: Int,
)

data class ResearchCall(
    val id: String,
    val analyst: String,
    val symbol: Symbol,
    val rating: Rating,
    val target: Price,
    val headline: String,
    val rationale: String,
    /** Short desk verdict, e.g. "Strong performer, Getting Expensive". */
    val verdict: String,
    val scores: InsightScores,
)

enum class Side { BUY, SELL }

/** [limitPrice] == null means a market order. */
data class TradeOrder(
    val symbol: Symbol,
    val side: Side,
    val quantity: Long,
    val limitPrice: Price?,
)
