plugins {
    alias(libs.plugins.marketinsights.kmp.library)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.core.model)
    }
}
