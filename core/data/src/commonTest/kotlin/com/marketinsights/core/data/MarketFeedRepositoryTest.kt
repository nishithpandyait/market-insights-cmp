package com.marketinsights.core.data

import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MarketFeedRepositoryTest {

    @Test
    fun highFrequencyTicksAreConflatedToTheFrameBudget() = runTest {
        val repository = DefaultMarketFeedRepository(
            source = MockMarketDataSource(tickIntervalMs = 1, random = Random(42)),
            dispatcher = StandardTestDispatcher(testScheduler),
            frameBudgetMs = 50,
        )

        val snapshots = repository.snapshots().take(10).toList()

        assertEquals(10, snapshots.size)
        // ~500 ticks were produced in 500 ms of virtual time, but the UI received only 10 frames.
        assertTrue(testScheduler.currentTime >= 500, "expected ≥500 ms virtual time, was ${testScheduler.currentTime}")
        assertTrue(snapshots.last().values.sumOf { it.sequence } > 0)
    }
}
