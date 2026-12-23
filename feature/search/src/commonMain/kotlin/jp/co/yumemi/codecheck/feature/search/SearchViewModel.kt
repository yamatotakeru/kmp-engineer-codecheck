package jp.co.yumemi.codecheck.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import jp.co.yumemi.codecheck.core.data.repository.GitHubRepoRepository
import jp.co.yumemi.codecheck.core.model.AppResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * GitHub リポジトリ検索画面の状態管理を担う ViewModel。
 *
 * 新規検索時に進行中のリクエストを自動キャンセルし、さらに単調増加するリクエスト世代 ID で
 * 検証することで、キャンセルに伴う遅延結果やエラーが最新状態を上書きする競合を防ぐ。
 */
class SearchViewModel(
    private val repository: GitHubRepoRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = mutableUiState.asStateFlow()

    private var searchJob: Job? = null
    private var latestRequestId: Long = 0L

    /**
     * 入力テキスト変更時に呼び出す。
     */
    fun onQueryChange(newQuery: String) {
        mutableUiState.update { it.copy(query = newQuery) }
    }

    /**
     * 入力テキストと検索状態を初期状態へリセットする。
     */
    fun onClearQuery() {
        latestRequestId++
        searchJob?.cancel()
        searchJob = null
        mutableUiState.value = SearchUiState()
    }

    /**
     * 現在の入力キーワードでリポジトリ検索を実行する。
     * 空白のみの場合は API を呼ばず初期状態へ戻す。
     */
    fun onSearch() {
        val trimmed = mutableUiState.value.query.trim()
        if (trimmed.isEmpty()) {
            latestRequestId++
            searchJob?.cancel()
            searchJob = null
            mutableUiState.update {
                it.copy(
                    submittedQuery = "",
                    content = SearchContent.Initial,
                )
            }
            return
        }
        executeSearch(trimmed)
    }

    /**
     * 直近の検索キーワード（未確定時は現在の入力値）で再検索し、入力欄表示とも同期する。
     */
    fun onRetry() {
        val targetQuery =
            mutableUiState.value.submittedQuery
                .ifBlank { mutableUiState.value.query }
                .trim()
        if (targetQuery.isNotEmpty()) {
            mutableUiState.update { it.copy(query = targetQuery) }
            executeSearch(targetQuery)
        }
    }

    private fun executeSearch(query: String) {
        val requestId = ++latestRequestId
        searchJob?.cancel()
        mutableUiState.update {
            it.copy(
                submittedQuery = query,
                content = SearchContent.Loading,
            )
        }

        searchJob =
            viewModelScope.launch {
                val result = repository.searchRepositories(query)
                if (!isActive || requestId != latestRequestId) return@launch

                when (result) {
                    is AppResult.Success -> {
                        val nextContent =
                            if (result.data.items.isEmpty()) {
                                SearchContent.Empty
                            } else {
                                SearchContent.Success(
                                    totalCount = result.data.totalCount,
                                    items = result.data.items,
                                )
                            }
                        mutableUiState.update { it.copy(content = nextContent) }
                    }

                    is AppResult.Failure -> {
                        mutableUiState.update {
                            it.copy(content = SearchContent.Error(result.error))
                        }
                    }
                }
            }
    }
}
