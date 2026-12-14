import co.touchlab.skie.configuration.FlowInterop
import co.touchlab.skie.configuration.SealedInterop
import co.touchlab.skie.configuration.SuspendInterop
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.skie) // Swift-friendly API: sealed → Swift enums (onEnum), Flow → AsyncSequence
}

kotlin {
    androidTarget { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    jvm("desktop") { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

    // `./gradlew :composeApp:assembleSharedXCFramework` → XCFramework for SPM distribution.
    val xcf = XCFramework("Shared")
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
            // Only the public contract is exported to Swift; data/UI internals stay hidden.
            export(projects.core.model)
            export(projects.core.domain)
            xcf.add(this)
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(projects.core.domain)
            implementation(projects.core.data)
            implementation(projects.core.designsystem)
            implementation(projects.feature.marketInsights)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.composeViewModel)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.koin.android)
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutines.swing)
            }
        }
        // iosMain inherits model/domain/data/koin/coroutines from commonMain.
        // SKIE injects its coroutines runtime into the framework when coroutinesInterop is on.
        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.koin.test)
            }
        }
    }
}

// Idiomatic Swift for TradeApi: Flow → AsyncSequence, suspend → async, sealed → onEnum.
skie {
    features {
        coroutinesInterop.set(true)
        group("com.marketinsights.app") {
            FlowInterop.Enabled(true)
            SuspendInterop.Enabled(true)
        }
        // ValidationResult / ValidationError live in core:domain and are exported to the framework.
        group("com.marketinsights.core.domain") {
            SealedInterop.Enabled(true)
            SealedInterop.ExportEntireHierarchy(true)
        }
    }
}

android {
    namespace = "com.marketinsights.app"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        applicationId = "com.marketinsights.app"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("compose_stability.conf"))
}

compose.desktop {
    application { mainClass = "com.marketinsights.app.MainKt" }
}
