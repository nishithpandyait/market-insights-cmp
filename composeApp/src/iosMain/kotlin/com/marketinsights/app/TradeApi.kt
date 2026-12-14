package com.marketinsights.app

import com.marketinsights.core.data.MarketFeedRepository
import com.marketinsights.core.data.ResearchRepository
import com.marketinsights.core.domain.TradeValidator
import com.marketinsights.core.domain.ValidationResult
import com.marketinsights.core.model.InstrumentType
import com.marketinsights.core.model.Price
import com.marketinsights.core.model.Quote
import com.marketinsights.core.model.ResearchCall
import com.marketinsights.core.model.Side
import com.marketinsights.core.model.Symbol
import com.marketinsights.core.model.TradeOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Swift-facing facade for market insights + pre-trade validation.
 *
 * SKIE turns [Flow] returns into Swift `AsyncSequence` and sealed [ValidationResult] into
 * exhaustive `onEnum(of:)` switches. Call [InitKoinKt.initKoin] once before using this API.
 */
object TradeApi : KoinComponent {

    private val tradeValidator: TradeValidator by inject()
    private val marketFeed: MarketFeedRepository by inject()
    private val researchRepository: ResearchRepository by inject()

    /** Stable watchlist order as plain Strings (matches the Compose screen). */
    fun watchlistSymbols(): List<String> = marketFeed.watchlist.map { it.value }

    /**
     * Continuous market snapshots, already conflated by the repository (~50 ms).
     * Ordered like [watchlistSymbols]; symbols without a tick yet are omitted.
     */
    fun quotes(): Flow<List<MarketQuoteDto>> =
        marketFeed.snapshots()
            .map { snapshot ->
                marketFeed.watchlist.mapNotNull { symbol ->
                    snapshot[symbol]?.toDto()
                }
            }
            .distinctUntilChanged()

    /** Single-symbol price stream for SwiftUI tickets. Cancelling the Swift Task cancels collection. */
    fun lastPrice(symbol: String): Flow<String> =
        marketFeed.snapshots()
            .mapNotNull { it[Symbol(symbol)]?.toDto()?.last }
            .distinctUntilChanged()

    /** Static analyst research list (suspend → Swift async via SKIE). */
    suspend fun researchCalls(): List<ResearchCallDto> =
        researchRepository.getCalls().map { it.toDto() }

    fun limitOrder(symbol: String, side: Side, quantity: Long, limitPrice: String): TradeOrder? =
        Price.parse(limitPrice)?.let { TradeOrder(Symbol(symbol), side, quantity, it) }

    fun marketOrder(symbol: String, side: Side, quantity: Long): TradeOrder =
        TradeOrder(Symbol(symbol), side, quantity, limitPrice = null)

    fun validate(order: TradeOrder, lastTradedPrice: String?): ValidationResult =
        tradeValidator.validate(order, lastTradedPrice?.let(Price::parse))

    /**
     * One-shot validation without constructing a [TradeOrder] on the Swift side.
     * Pass an empty [limitPrice] for a market order. Errors are plain Strings for SwiftUI.
     */
    fun validateOrder(
        symbol: String,
        side: Side,
        quantity: Long,
        limitPrice: String,
        lastTradedPrice: String?,
    ): ValidationOutcomeDto {
        val order = if (limitPrice.isBlank()) {
            marketOrder(symbol, side, quantity)
        } else {
            limitOrder(symbol, side, quantity, limitPrice)
                ?: return ValidationOutcomeDto(
                    isValid = false,
                    errors = listOf("Enter a valid limit price (max 4 decimals)"),
                )
        }
        return when (val result = validate(order, lastTradedPrice)) {
            ValidationResult.Valid -> ValidationOutcomeDto(isValid = true, errors = emptyList())
            is ValidationResult.Invalid -> ValidationOutcomeDto(
                isValid = false,
                errors = result.errors.map { it.message },
            )
        }
    }
}

private fun Quote.toDto(): MarketQuoteDto {
    val lastText = when (type) {
        InstrumentType.BOND -> last.format(4) + "%"
        InstrumentType.EQUITY -> "₹" + last.format(2)
    }
    val sign = if (change.ticks > 0) "+" else ""
    val changeText = when (type) {
        InstrumentType.BOND -> sign + Price(change.ticks * 100).format(2) + " bp"
        InstrumentType.EQUITY -> sign + change.format(2)
    }
    return MarketQuoteDto(
        symbol = symbol.value,
        name = name,
        instrumentType = type.name,
        last = lastText,
        change = changeText,
        sequence = sequence,
    )
}

private fun ResearchCall.toDto(): ResearchCallDto = ResearchCallDto(
    id = id,
    analyst = analyst,
    symbol = symbol.value,
    rating = rating.name,
    target = target.format(2),
    headline = headline,
    rationale = rationale,
    verdict = verdict,
    financialStrength = scores.financialStrength,
    valuation = scores.valuation,
    technical = scores.technical,
)
