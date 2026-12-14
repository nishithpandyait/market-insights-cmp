package com.marketinsights.core.data

import org.koin.dsl.module

val dataModule = module {
    single { MockMarketDataSource() }
    single<MarketFeedRepository> { DefaultMarketFeedRepository(source = get()) }
    single<ResearchRepository> { FakeResearchRepository() }
}
