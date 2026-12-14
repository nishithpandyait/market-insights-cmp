plugins {
    alias(libs.plugins.marketinsights.kmp.library)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.core.model)
        implementation(libs.koin.core)
    }
    sourceSets.all {
        languageSettings.optIn("kotlinx.coroutines.FlowPreview")
    }
}
