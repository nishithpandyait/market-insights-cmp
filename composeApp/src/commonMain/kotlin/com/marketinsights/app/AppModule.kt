package com.marketinsights.app

import com.marketinsights.core.data.dataModule
import com.marketinsights.core.domain.TradeValidator
import com.marketinsights.feature.insights.insightsModule
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

val appModule = module {
    single { TradeValidator() }
}

fun initKoin(appDeclaration: KoinAppDeclaration = {}) =
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        startKoin {
            appDeclaration()
            modules(appModule, dataModule, insightsModule)
        }
    } else {
        KoinPlatformTools.defaultContext()
    }
