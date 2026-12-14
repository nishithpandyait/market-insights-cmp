package com.marketinsights.feature.insights

import com.marketinsights.core.domain.ValidationResult
import com.marketinsights.core.model.ResearchCall
import com.marketinsights.core.model.Side
import com.marketinsights.core.model.Symbol
import kotlinx.collections.immutable.ImmutableList

sealed interface ResearchState {
    data object Loading : ResearchState
    data class Content(val calls: ImmutableList<ResearchCall>) : ResearchState
    data class Error(val message: String) : ResearchState
}

/** Raw text is kept as typed; parsing happens once, at submit, in the ViewModel. */
data class OrderTicketState(
    val symbol: Symbol? = null,
    val side: Side = Side.BUY,
    val quantity: String = "",
    val limitPrice: String = "",
    val result: ValidationResult? = null,
)
