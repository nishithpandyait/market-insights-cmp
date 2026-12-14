package com.marketinsights.feature.insights

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val insightsModule = module {
    viewModelOf(::MarketInsightsViewModel)
}
