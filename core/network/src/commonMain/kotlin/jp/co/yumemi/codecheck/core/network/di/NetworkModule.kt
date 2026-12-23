package jp.co.yumemi.codecheck.core.network.di

import io.ktor.client.HttpClient
import jp.co.yumemi.codecheck.core.network.ApiEnvironment
import jp.co.yumemi.codecheck.core.network.GitHubApiClient
import jp.co.yumemi.codecheck.core.network.GitHubHttpClientFactory
import jp.co.yumemi.codecheck.core.network.KtorGitHubApiClient
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.dsl.onClose

/**
 * `:core:network` モジュールの Koin DI 定義。
 *
 * [HttpClient] は `onClose` により Koin 終了時に確実にクローズされる。
 */
val networkModule: Module =
    module {
        single<ApiEnvironment> { ApiEnvironment.fromBuildConfig() }
        single<HttpClient> {
            GitHubHttpClientFactory.create(environment = get())
        } onClose { httpClient ->
            httpClient?.close()
        }
        single<GitHubApiClient> { KtorGitHubApiClient(httpClient = get()) }
    }
