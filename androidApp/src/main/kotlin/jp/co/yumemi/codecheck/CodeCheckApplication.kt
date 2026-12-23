package jp.co.yumemi.codecheck

import android.app.Application
import jp.co.yumemi.codecheck.composeapp.di.initKoin
import org.koin.android.ext.koin.androidContext

/**
 * Android アプリケーションクラス。
 * プロセス起動時に Koin DI コンテナを初期化する。
 */
class CodeCheckApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@CodeCheckApplication)
        }
    }
}
