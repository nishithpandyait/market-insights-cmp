package com.marketinsights.app

import androidx.compose.ui.window.ComposeUIViewController

/**
 * Hosted inside SwiftUI [ContentView], which respects the top safe area (only keyboard
 * ignoresSafeArea). Combined with [MarketInsightsScreen]'s root [Modifier.statusBarsPadding],
 * the title stays clear of the status bar / notch.
 */
fun MainViewController() = ComposeUIViewController { App() }
