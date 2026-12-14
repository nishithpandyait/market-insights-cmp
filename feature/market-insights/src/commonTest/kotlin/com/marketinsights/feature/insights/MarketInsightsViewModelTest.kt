package com.marketinsights.feature.insights

import app.cash.turbine.test
import com.marketinsights.core.data.MarketFeedRepository
import com.marketinsights.core.data.ResearchRepository
import com.marketinsights.core.domain.ValidationError
import com.marketinsights.core.domain.ValidationResult
import com.marketinsights.core.domain.TradeValidator
import com.marketinsights.core.model.InsightScores
import com.marketinsights.core.model.Price
import com.marketinsights.core.model.Rating
import com.marketinsights.core.model.ResearchCall
import com.marketinsights.core.model.Symbol
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MarketInsightsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private val emptyFeed = object : MarketFeedRepository {
        override val watchlist = persistentListOf(Symbol("AXISBANK"))
        override fun snapshots() = emptyFlow<kotlinx.collections.immutable.ImmutableMap<Symbol, com.marketinsights.core.model.Quote>>()
    }

    private fun research(result: Result<List<ResearchCall>>) = object : ResearchRepository {
        override suspend fun getCalls() = result.getOrThrow()
    }

    private val sampleCall = ResearchCall(
        id = "1",
        analyst = "Analyst",
        symbol = Symbol("AXISBANK"),
        rating = Rating.BUY,
        target = Price.parse("1350")!!,
        headline = "Headline",
        rationale = "Rationale",
        verdict = "Strong performer, Getting Expensive",
        scores = InsightScores(financialStrength = 76, valuation = 25, technical = 36),
    )

    @Test
    fun researchMovesFromLoadingToContent() = runTest(dispatcher) {
        val vm = MarketInsightsViewModel(emptyFeed, research(Result.success(listOf(sampleCall))), TradeValidator())
        vm.research.test {
            assertEquals(ResearchState.Loading, awaitItem())
            assertEquals(listOf(sampleCall), assertIs<ResearchState.Content>(awaitItem()).calls)
        }
    }

    @Test
    fun researchFailureBecomesErrorState() = runTest(dispatcher) {
        val vm = MarketInsightsViewModel(emptyFeed, research(Result.failure(IllegalStateException("Timeout"))), TradeValidator())
        vm.research.test {
            assertEquals(ResearchState.Loading, awaitItem())
            assertEquals("Timeout", assertIs<ResearchState.Error>(awaitItem()).message)
        }
    }

    @Test
    fun submitWithoutQuantityProducesValidationErrors() = runTest(dispatcher) {
        val vm = MarketInsightsViewModel(emptyFeed, research(Result.success(emptyList())), TradeValidator())
        vm.onSelect(Symbol("AXISBANK"))
        vm.onSubmit()
        val result = assertIs<ValidationResult.Invalid>(vm.ticket.value.result)
        assertTrue(ValidationError.NonPositiveQuantity in result.errors)
    }

    @Test
    fun watchlistSelectOpensTradeSheetWithoutResearch() = runTest(dispatcher) {
        val vm = MarketInsightsViewModel(emptyFeed, research(Result.success(listOf(sampleCall))), TradeValidator())
        dispatcher.scheduler.advanceUntilIdle()
        vm.onSelect(Symbol("AXISBANK"))
        assertEquals(Symbol("AXISBANK"), vm.ticket.value.symbol)
        assertNull(vm.activeCall.value)
    }

    @Test
    fun researchCallClickOpensSheetAndSelectsSymbol() = runTest(dispatcher) {
        val vm = MarketInsightsViewModel(emptyFeed, research(Result.success(listOf(sampleCall))), TradeValidator())
        dispatcher.scheduler.advanceUntilIdle()
        vm.onResearchCallClick(sampleCall)
        assertEquals(sampleCall, vm.activeCall.value)
        assertEquals(Symbol("AXISBANK"), vm.ticket.value.symbol)
    }

    @Test
    fun dismissSheetClearsCallAndTicketSymbol() = runTest(dispatcher) {
        val vm = MarketInsightsViewModel(emptyFeed, research(Result.success(listOf(sampleCall))), TradeValidator())
        dispatcher.scheduler.advanceUntilIdle()
        vm.onResearchCallClick(sampleCall)
        vm.onDismissSheet()
        assertNull(vm.activeCall.value)
        assertNull(vm.ticket.value.symbol)
    }
}
