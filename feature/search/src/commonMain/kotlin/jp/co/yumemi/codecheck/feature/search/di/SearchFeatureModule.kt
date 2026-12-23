package jp.co.yumemi.codecheck.feature.search.di

import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * `:feature:search` モジュールの Koin DI 定義。
 * Issue #9 で検索画面の ViewModel 定義を登録する。
 */
val searchFeatureModule: Module =
    module {
        // ViewModel bindings will be registered in Issue #9
    }
