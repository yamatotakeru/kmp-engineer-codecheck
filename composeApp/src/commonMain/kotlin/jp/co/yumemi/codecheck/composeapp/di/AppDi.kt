package jp.co.yumemi.codecheck.composeapp.di

import jp.co.yumemi.codecheck.core.data.di.dataModule
import jp.co.yumemi.codecheck.core.network.di.networkModule
import jp.co.yumemi.codecheck.feature.detail.di.detailFeatureModule
import jp.co.yumemi.codecheck.feature.search.di.searchFeatureModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.error.KoinApplicationAlreadyStartedException
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.mp.KoinPlatform

/**
 * 全モジュール共通の Koin モジュール一覧を返す。
 * テスト時は後続のオーバーライドモジュールを追加することで Fake 差し替えが可能。
 */
fun appModules(): List<Module> =
    listOf(
        networkModule,
        dataModule,
        searchFeatureModule,
        detailFeatureModule,
    )

/**
 * マルチプラットフォーム共通の Koin 初期化エントリポイント。
 *
 * すでに Koin が起動済みの場合（例: 画面再生成や SwiftUI プレビュー、複数スレッド競合）でも
 * 例外を送出せず安全に既存インスタンスを再利用する。
 *
 * @param additionalModules テスト用 Fake やプラットフォーム固有の追加モジュール
 * @param appDeclaration プラットフォーム固有設定（Android の `androidContext(...)` 等）
 */
fun initKoin(
    additionalModules: List<Module> = emptyList(),
    appDeclaration: KoinAppDeclaration = {},
): KoinApplication? {
    if (KoinPlatform.getKoinOrNull() != null) {
        return null
    }
    return try {
        startKoin {
            appDeclaration()
            modules(appModules() + additionalModules)
        }
    } catch (_: KoinApplicationAlreadyStartedException) {
        null
    }
}
