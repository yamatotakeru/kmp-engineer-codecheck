package jp.co.yumemi.codecheck.core.data.di

import jp.co.yumemi.codecheck.core.data.repository.DefaultGitHubRepoRepository
import jp.co.yumemi.codecheck.core.data.repository.GitHubRepoRepository
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * `:core:data` モジュールの Koin DI 定義。
 */
val dataModule: Module =
    module {
        single<GitHubRepoRepository> { DefaultGitHubRepoRepository(apiClient = get()) }
    }
