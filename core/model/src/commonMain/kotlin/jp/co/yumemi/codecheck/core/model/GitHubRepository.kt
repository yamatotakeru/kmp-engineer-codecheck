package jp.co.yumemi.codecheck.core.model

/**
 * GitHub リポジトリを表すドメインモデル。
 *
 * GitHub REST API の仕様上、`GET /search/repositories` の `watchers_count` は
 * `stargazers_count` と同一の値が返却される。
 * 詳細画面表示時は `GET /repos/{owner}/{repo}` の `subscribers_count` を用いて
 * 正確な Watcher 数を補完する設計とする。
 *
 * @property id リポジトリの一意識別子
 * @property name リポジトリ名（例: `kotlin`）
 * @property fullName オーナー名を含むフルネーム（例: `JetBrains/kotlin`）
 * @property ownerName オーナーのログイン名（例: `JetBrains`）
 * @property ownerAvatarUrl オーナーアイコン画像の URL
 * @property description リポジトリ概要説明（未設定時は `null`）
 * @property language 主要プログラミング言語（未設定時は `null`）
 * @property stargazersCount Star 数
 * @property watchersCount Watcher 数（詳細取得後は `subscribers_count`）
 * @property forksCount Fork 数
 * @property openIssuesCount Open Issue 数
 * @property htmlUrl GitHub 上のリポジトリページ URL
 */
data class GitHubRepository(
    val id: RepositoryId,
    val name: String,
    val fullName: String,
    val ownerName: String,
    val ownerAvatarUrl: String,
    val description: String?,
    val language: String?,
    val stargazersCount: Int,
    val watchersCount: Int,
    val forksCount: Int,
    val openIssuesCount: Int,
    val htmlUrl: String,
)
