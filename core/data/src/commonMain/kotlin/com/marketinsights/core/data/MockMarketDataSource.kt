package com.marketinsights.core.data

import com.marketinsights.core.model.InstrumentType
import com.marketinsights.core.model.Price
import com.marketinsights.core.model.Quote
import com.marketinsights.core.model.Symbol
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.random.Random

data class InstrumentSeed(
    val symbol: Symbol,
    val name: String,
    val type: InstrumentType,
    val open: Price,
    /** Minimum price move in ticks (e.g. ₹0.05 = 500, 0.25 bp of yield = 25). */
    val tickSize: Long,
)

object Watchlist {
    val default = listOf(
        InstrumentSeed(Symbol("GS2033"), "GOI 7.18% 2033", InstrumentType.BOND, Price.parse("7.1200")!!, 25),
        InstrumentSeed(Symbol("GS2034"), "GOI 7.10% 2034", InstrumentType.BOND, Price.parse("7.0950")!!, 25),
        InstrumentSeed(Symbol("GS2053"), "GOI 7.30% 2053", InstrumentType.BOND, Price.parse("7.2875")!!, 25),
        InstrumentSeed(Symbol("SDLMH32"), "Maharashtra SDL 2032", InstrumentType.BOND, Price.parse("7.3400")!!, 25),
        InstrumentSeed(Symbol("AXISBANK"), "Axis Bank", InstrumentType.EQUITY, Price.parse("1180.25")!!, 500),
        InstrumentSeed(Symbol("RELIANCE"), "Reliance Industries", InstrumentType.EQUITY, Price.parse("2945.50")!!, 500),
        InstrumentSeed(Symbol("HDFCBANK"), "HDFC Bank", InstrumentType.EQUITY, Price.parse("1712.40")!!, 500),
        InstrumentSeed(Symbol("INFY"), "Infosys", InstrumentType.EQUITY, Price.parse("1598.75")!!, 500),
        InstrumentSeed(Symbol("TCS"), "Tata Consultancy Services", InstrumentType.EQUITY, Price.parse("4102.10")!!, 500),
        InstrumentSeed(Symbol("ITC"), "ITC", InstrumentType.EQUITY, Price.parse("468.35")!!, 500),
    )
}

/**
 * Simulates an exchange feed: a random walk emitting one tick every [tickIntervalMs]
 * (default ~250 ticks/s across the watchlist, far above display refresh rate).
 * Swap for a WebSocket/Ktor source in production without touching any consumer.
 */
class MockMarketDataSource(
    private val seeds: List<InstrumentSeed> = Watchlist.default,
    private val tickIntervalMs: Long = 4,
    private val random: Random = Random.Default,
) {
    fun ticks(): Flow<Quote> = flow {
        // Primitive array on the hot path: no boxing, no per-tick collection allocations.
        val last = LongArray(seeds.size) { seeds[it].open.ticks }
        var sequence = 0L
        while (true) {
            val i = random.nextInt(seeds.size)
            val seed = seeds[i]
            val step = random.nextInt(1, 4) * if (random.nextBoolean()) 1 else -1
            last[i] = (last[i] + step * seed.tickSize).coerceAtLeast(seed.tickSize)
            emit(
                Quote(
                    symbol = seed.symbol,
                    name = seed.name,
                    type = seed.type,
                    last = Price(last[i]),
                    change = Price(last[i] - seed.open.ticks),
                    sequence = ++sequence,
                )
            )
            delay(tickIntervalMs)
        }
    }
}
