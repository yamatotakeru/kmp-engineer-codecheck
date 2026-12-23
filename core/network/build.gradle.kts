import com.codingfeline.buildkonfig.compiler.FieldSpec
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.buildKonfig)
}

val localProperties =
    Properties().apply {
        val localFile = rootProject.file("local.properties")
        if (localFile.exists()) {
            localFile.inputStream().use { load(it) }
        }
    }

val githubApiToken: String =
    providers
        .environmentVariable("GITHUB_TOKEN")
        .orElse(localProperties.getProperty("github.token", ""))
        .get()

buildkonfig {
    packageName = "jp.co.yumemi.codecheck.core.network"
    objectName = "NetworkBuildConfig"

    defaultConfigs {
        buildConfigField(FieldSpec.Type.STRING, "APP_ENV", "prod")
        buildConfigField(FieldSpec.Type.STRING, "GITHUB_API_BASE_URL", "https://api.github.com")
        buildConfigField(FieldSpec.Type.BOOLEAN, "ENABLE_HTTP_LOGGING", "false")
        buildConfigField(FieldSpec.Type.STRING, "GITHUB_API_TOKEN", githubApiToken)
    }

    defaultConfigs("dev") {
        buildConfigField(FieldSpec.Type.STRING, "APP_ENV", "dev")
        buildConfigField(FieldSpec.Type.STRING, "GITHUB_API_BASE_URL", "https://api.github.com")
        buildConfigField(FieldSpec.Type.BOOLEAN, "ENABLE_HTTP_LOGGING", "true")
        buildConfigField(FieldSpec.Type.STRING, "GITHUB_API_TOKEN", githubApiToken)
    }
}

kotlin {
    android {
        namespace = "jp.co.yumemi.codecheck.core.network"
        compileSdk {
            version =
                release(
                    libs.versions.androidCompileSdk
                        .get()
                        .toInt(),
                ) {
                    minorApiLevel =
                        libs.versions.androidCompileSdkMinor
                            .get()
                            .toInt()
                }
        }
        minSdk =
            libs.versions.androidMinSdk
                .get()
                .toInt()
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        withHostTest {}
    }

    iosArm64()
    iosSimulatorArm64()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.model)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.koin.core)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
    }
}
