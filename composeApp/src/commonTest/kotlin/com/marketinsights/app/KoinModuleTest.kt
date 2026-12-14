package com.marketinsights.app

import com.marketinsights.core.data.MockMarketDataSource
import com.marketinsights.core.data.dataModule
import com.marketinsights.core.domain.TradeLimits
import com.marketinsights.core.domain.TradeValidator
import com.marketinsights.feature.insights.insightsModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.test.check.checkModules
import org.koin.test.verify.definition
import org.koin.test.verify.injectedParameters
import org.koin.test.verify.verify
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KoinModuleTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun verifyKoinModules() {
        val allModules = module {
            includes(appModule, dataModule, insightsModule)
        }
        allModules.verify(
            injections = injectedParameters(
                definition<MockMarketDataSource>(List::class, Random::class),
                definition<TradeValidator>(TradeLimits::class)
            )
        )
    }

    @Test
    fun checkKoinModulesConfiguration() {
        koinApplication {
            modules(appModule, dataModule, insightsModule)
        }.checkModules()
    }
}
