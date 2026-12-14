package com.marketinsights.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marketinsights.core.data.MarketFeedRepository
import com.marketinsights.core.data.ResearchRepository
import com.marketinsights.core.domain.TradeValidator
import com.marketinsights.core.model.Price
import com.marketinsights.core.model.Quote
import com.marketinsights.core.model.ResearchCall
import com.marketinsights.core.model.Side
import com.marketinsights.core.model.Symbol
import com.marketinsights.core.model.TradeOrder
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVVM with unidirectional data flow. State is split into three independent streams on purpose:
 * the high-frequency [quotes] stream must never cause the research list or the order ticket
 * to recompose.
 */
class MarketInsightsViewModel(
    marketFeed: MarketFeedRepository,
    private val researchRepository: ResearchRepository,
    private val tradeValidator: TradeValidator,
) : ViewModel() {

    val watchlist: ImmutableList<Symbol> = marketFeed.watchlist

    /**
     * WhileSubscribed(5s): survives configuration changes (rotation) without restarting the feed,
     * but stops collecting when the app is backgrounded, saving battery and data.
     */
    val quotes: StateFlow<ImmutableMap<Symbol, Quote>> = marketFeed.snapshots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), persistentMapOf())

    private val _research = MutableStateFlow<ResearchState>(ResearchState.Loading)
    val research: StateFlow<ResearchState> = _research.asStateFlow()

    private val _ticket = MutableStateFlow(OrderTicketState())
    val ticket: StateFlow<OrderTicketState> = _ticket.asStateFlow()

    /** Non-null while the research overview + trade bottom sheet is open. */
    private val _activeCall = MutableStateFlow<ResearchCall?>(null)
    val activeCall: StateFlow<ResearchCall?> = _activeCall.asStateFlow()

    init {
        loadResearch()
    }

    fun loadResearch() {
        viewModelScope.launch {
            _research.value = ResearchState.Loading
            _research.value = try {
                ResearchState.Content(researchRepository.getCalls().toImmutableList())
            } catch (e: CancellationException) {
                throw e // never swallow cancellation — it breaks structured concurrency
            } catch (e: Exception) {
                ResearchState.Error(e.message ?: "Couldn't load research calls")
            }
        }
    }

    /** Opens the trade drawer for a watchlist row (no research overview). */
    fun onSelect(symbol: Symbol) {
        _activeCall.value = null
        _ticket.update { OrderTicketState(symbol = symbol, side = it.side) }
    }

    /** Opens the trade drawer with research overview for that call. */
    fun onResearchCallClick(call: ResearchCall) {
        _activeCall.value = call
        _ticket.update { OrderTicketState(symbol = call.symbol, side = it.side) }
    }

    fun onDismissSheet() {
        _activeCall.value = null
        _ticket.update { OrderTicketState(side = it.side) }
    }

    fun onSideChange(side: Side) = _ticket.update { it.copy(side = side, result = null) }
    fun onQuantityChange(text: String) = _ticket.update { it.copy(quantity = text.filter(Char::isDigit), result = null) }
    fun onLimitPriceChange(text: String) = _ticket.update { it.copy(limitPrice = text, result = null) }

    fun onSubmit() {
        val ticket = _ticket.value
        val symbol = ticket.symbol ?: return
        val order = TradeOrder(
            symbol = symbol,
            side = ticket.side,
            quantity = ticket.quantity.toLongOrNull() ?: 0,
            limitPrice = Price.parse(ticket.limitPrice),
        )
        // Validate against the freshest price, not the last one that happened to be drawn.
        val result = tradeValidator.validate(order, quotes.value[symbol]?.last)
        _ticket.update { it.copy(result = result) }
        // Valid → hand off to an OrderRepository / OMS (out of scope for this exercise).
    }
}
