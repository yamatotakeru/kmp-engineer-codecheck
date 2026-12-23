package jp.co.yumemi.codecheck.core.designsystem.theme

/**
 * アプリ内のテーマモード設定。
 */
enum class ThemeMode {
    /** OS のシステム設定に自動追従する。 */
    SYSTEM,

    /** ライトテーマを強制適用する。 */
    LIGHT,

    /** ダークテーマを強制適用する。 */
    DARK,
    ;

    /**
     * 次のテーマモードへ順に切り替える（SYSTEM → LIGHT → DARK → SYSTEM）。
     */
    fun next(): ThemeMode =
        when (this) {
            SYSTEM -> LIGHT
            LIGHT -> DARK
            DARK -> SYSTEM
        }
}
