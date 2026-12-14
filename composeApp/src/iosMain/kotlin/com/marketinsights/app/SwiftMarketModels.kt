package com.marketinsights.app

/**
 * Plain Swift-friendly snapshots. Value classes ([com.marketinsights.core.model.Price],
 * [com.marketinsights.core.model.Symbol]) do not bridge cleanly through Obj-C, so the facade
 * maps everything to Strings / primitives at the Kotlin→Swift boundary.
 */
data class MarketQuoteDto(
    val symbol: String,
    val name: String,
    /** "BOND" or "EQUITY". */
    val instrumentType: String,
    /** Yield (bond) or last traded price (equity), already formatted for display. */
    val last: String,
    /** Signed change string for display (basis points or currency). */
    val change: String,
    val sequence: Long,
)

data class ResearchCallDto(
    val id: String,
    val analyst: String,
    val symbol: String,
    /** "BUY", "HOLD", or "SELL". */
    val rating: String,
    val target: String,
    val headline: String,
    val rationale: String,
    val verdict: String,
    val financialStrength: Int,
    val valuation: Int,
    val technical: Int,
)

/** Flattened validation result so SwiftUI can bind without sealed-hierarchy bridging. */
data class ValidationOutcomeDto(
    val isValid: Boolean,
    val errors: List<String>,
)
