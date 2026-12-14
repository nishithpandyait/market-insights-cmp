import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * One place that defines what "a KMP library module" means in this repo:
 * the same targets, JVM level, Android SDK levels and baseline test dependencies.
 * Adding a module becomes a one-line `plugins { alias(libs.plugins.marketinsights.kmp.library) }`.
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.multiplatform")
            pluginManager.apply("com.android.library")

            val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
            fun version(alias: String) = libs.findVersion(alias).get().requiredVersion.toInt()

            extensions.configure<KotlinMultiplatformExtension> {
                androidTarget { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
                jvm("desktop") { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
                iosArm64()
                iosSimulatorArm64()

                sourceSets.getByName("commonMain").dependencies {
                    implementation(libs.findLibrary("kotlinx-coroutines-core").get())
                }
                sourceSets.getByName("commonTest").dependencies {
                    implementation(kotlin("test"))
                    implementation(libs.findLibrary("kotlinx-coroutines-test").get())
                }
            }

            extensions.configure<LibraryExtension> {
                namespace = "com.marketinsights." +
                    path.removePrefix(":").replace(':', '.').replace('-', '_')
                compileSdk = version("android-compileSdk")
                defaultConfig { minSdk = version("android-minSdk") }
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
            }
        }
    }
}
