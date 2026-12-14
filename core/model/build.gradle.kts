plugins {
    alias(libs.plugins.marketinsights.kmp.library)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(libs.kotlinx.collections.immutable)
    }
}
