package com.marketinsights.core.data

import com.marketinsights.core.model.Quote
import com.marketinsights.core.model.Symbol
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.scan

interface MarketFeedRepository {
    /** Fixed display order. Kept separate from prices so list structure never changes on a tick. */
    val watchlist: ImmutableList<Symbol>

    /** Latest quote per symbol, emitted at most once per [frame budget]. */
    fun snapshots(): Flow<ImmutableMap<Symbol, Quote>>
}

/**
 * The backpressure boundary of the app.
 *
 * 1. `scan` folds individual ticks into a PersistentMap (structural sharing: O(log n) per tick,
 *    no full-map copy).
 * 2. `sample(frameBudgetMs)` hands the UI at most one snapshot per window. Intermediate ticks are
 *    merged, never queued, so the UI can't fall behind the feed.
 * 3. `flowOn(Default)` keeps all of this off the main thread.
 *
 * Display is "latest wins"; order execution always validates against the current snapshot.
 */
class DefaultMarketFeedRepository(
    private val source: MockMarketDataSource = MockMarketDataSource(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val frameBudgetMs: Long = 50,
) : MarketFeedRepository {

    override val watchlist: ImmutableList<Symbol> = Watchlist.default.map { it.symbol }.toImmutableList()

    override fun snapshots(): Flow<ImmutableMap<Symbol, Quote>> =
        source.ticks()
            .scan(persistentMapOf<Symbol, Quote>()) { acc, quote -> acc.put(quote.symbol, quote) }
            .drop(1)
            .sample(frameBudgetMs)
            .flowOn(dispatcher)
}
