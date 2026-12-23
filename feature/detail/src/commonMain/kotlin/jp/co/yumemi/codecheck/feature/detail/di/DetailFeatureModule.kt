package jp.co.yumemi.codecheck.feature.detail.di

import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * `:feature:detail` モジュールの Koin DI 定義。
 * Issue #10 で詳細画面の ViewModel 定義を登録する。
 */
val detailFeatureModule: Module =
    module {
        // ViewModel bindings will be registered in Issue #10
    }
