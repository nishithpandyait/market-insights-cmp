plugins {
    alias(libs.plugins.marketinsights.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    sourceSets.commonMain.dependencies {
        implementation(projects.core.model)
        implementation(projects.core.domain)
        implementation(projects.core.data)
        implementation(projects.core.designsystem)
        implementation(libs.lifecycle.viewmodel)
        implementation(libs.lifecycle.viewmodel.compose)
        implementation(libs.lifecycle.runtime.compose)
        implementation(libs.koin.core)
        implementation(libs.koin.composeViewModel)
    }
    sourceSets.commonTest.dependencies {
        implementation(libs.turbine)
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("compose_stability.conf"))
    // `./gradlew :feature:market-insights:assembleRelease` writes stability reports here — evidence for reviewers.
    reportsDestination = layout.buildDirectory.dir("compose_compiler")
    metricsDestination = layout.buildDirectory.dir("compose_compiler")
}
