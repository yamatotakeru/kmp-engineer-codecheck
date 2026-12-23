package jp.co.yumemi.codecheck.core.model

import kotlin.jvm.JvmInline

/**
 * リポジトリ ID を表す型安全な値クラス。
 */
@JvmInline
value class RepositoryId(
    val value: Long,
)
