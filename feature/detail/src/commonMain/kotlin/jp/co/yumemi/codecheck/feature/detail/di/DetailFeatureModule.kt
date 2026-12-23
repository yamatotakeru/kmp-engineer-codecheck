package jp.co.yumemi.codecheck.feature.detail.di

import jp.co.yumemi.codecheck.feature.detail.DetailViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * `:feature:detail` モジュールの Koin DI 定義。
 */
val detailFeatureModule: Module =
    module {
        viewModelOf(::DetailViewModel)
    }
