package jp.co.yumemi.codecheck.feature.search.di

import jp.co.yumemi.codecheck.feature.search.SearchViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * `:feature:search` モジュールの Koin DI 定義。
 */
val searchFeatureModule: Module =
    module {
        viewModelOf(::SearchViewModel)
    }
