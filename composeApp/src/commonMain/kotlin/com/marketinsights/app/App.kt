package com.marketinsights.app

import androidx.compose.runtime.Composable
import com.marketinsights.core.designsystem.MarketTheme
import com.marketinsights.feature.insights.MarketInsightsScreen
import com.marketinsights.feature.insights.MarketInsightsViewModel
import org.koin.compose.KoinContext
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun App() {
    KoinContext {
        MarketTheme {
            val viewModel: MarketInsightsViewModel = koinViewModel()
            MarketInsightsScreen(viewModel)
        }
    }
}
