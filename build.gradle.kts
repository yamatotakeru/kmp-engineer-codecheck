import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.jlleitschuh.gradle.ktlint.KtlintExtension

plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.buildKonfig) apply false
}

val ktlintCliVersion = libs.versions.ktlintCli.get()
val detektPluginId = libs.plugins.detekt.get().pluginId
val ktlintPluginId = libs.plugins.ktlint.get().pluginId

subprojects {
    // Apply ktlint and detekt to all leaf modules (skip container directories like :core, :feature)
    if (subprojects.isEmpty()) {
        apply(plugin = ktlintPluginId)
        apply(plugin = detektPluginId)

        extensions.configure<KtlintExtension> {
            version.set(ktlintCliVersion)
            android.set(false)
            ignoreFailures.set(false)
            filter {
                exclude { element ->
                    val path = element.file.path.replace('\\', '/')
                    path.contains("/build/generated/") || path.contains("/generated/")
                }
            }
        }

        extensions.configure<DetektExtension> {
            buildUponDefaultConfig = true
            allRules = false
            config.setFrom(rootProject.files("config/detekt/detekt.yml"))
            source.setFrom(
                files(
                    "src/commonMain/kotlin",
                    "src/androidMain/kotlin",
                    "src/iosMain/kotlin",
                    "src/wasmJsMain/kotlin",
                    "src/main/kotlin",
                    "src/commonTest/kotlin",
                    "src/iosTest/kotlin",
                    "src/wasmJsTest/kotlin",
                    "src/test/kotlin",
                ),
            )
        }
    }
}
