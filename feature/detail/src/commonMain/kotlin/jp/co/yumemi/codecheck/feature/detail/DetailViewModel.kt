package jp.co.yumemi.codecheck.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import jp.co.yumemi.codecheck.core.data.repository.GitHubRepoRepository
import jp.co.yumemi.codecheck.core.model.AppResult
import jp.co.yumemi.codecheck.core.model.GitHubRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * リポジトリ詳細画面の状態管理を担う ViewModel。
 *
 * 検索一覧から選択された [GitHubRepository] を即座に表示しつつ、
 * GitHub Search API の `watchers_count` 仕様（Star 数と同値になる問題）を補完するため
 * `GET /repos/{owner}/{repo}` をバックグラウンドで取得して正確な Watcher 数（`subscribers_count`）へ更新する。
 * 補完に失敗した場合も画面をクラッシュさせず、検索時の情報と再試行導線を安全に表示する。
 */
class DetailViewModel(
    private val repository: GitHubRepoRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = mutableUiState.asStateFlow()

    private var refreshJob: Job? = null
    private var latestRequestId: Long = 0L

    /**
     * 表示対象のリポジトリを選択し、可能な場合は最新詳細情報を非同期補完する。
     */
    fun selectRepository(selected: GitHubRepository) {
        val current = mutableUiState.value
        if (current.repository?.id == selected.id && current.refreshError == null) {
            return
        }

        val requestId = ++latestRequestId
        refreshJob?.cancel()

        val canFetchDetail = selected.ownerName.isNotBlank() && selected.name.isNotBlank()
        mutableUiState.value =
            DetailUiState(
                repository = selected,
                isRefreshingDetail = canFetchDetail,
                refreshError = null,
            )

        if (canFetchDetail) {
            fetchDetail(
                owner = selected.ownerName,
                name = selected.name,
                requestId = requestId,
            )
        }
    }

    /**
     * 現在選択中のリポジトリの詳細補完を再試行する。
     */
    fun retryRefresh() {
        val current = mutableUiState.value
        if (current.isRefreshingDetail) return
        val currentRepo = current.repository ?: return
        if (currentRepo.ownerName.isBlank() || currentRepo.name.isBlank()) return

        val requestId = ++latestRequestId
        refreshJob?.cancel()
        mutableUiState.update {
            it.copy(
                isRefreshingDetail = true,
                refreshError = null,
            )
        }
        fetchDetail(
            owner = currentRepo.ownerName,
            name = currentRepo.name,
            requestId = requestId,
        )
    }

    /**
     * 選択状態を解除し、進行中の詳細取得をキャンセルする。
     */
    fun clearSelection() {
        latestRequestId++
        refreshJob?.cancel()
        refreshJob = null
        mutableUiState.value = DetailUiState()
    }

    private fun fetchDetail(
        owner: String,
        name: String,
        requestId: Long,
    ) {
        refreshJob =
            viewModelScope.launch {
                val result = repository.getRepositoryDetail(owner = owner, name = name)
                if (!isActive || requestId != latestRequestId) return@launch

                when (result) {
                    is AppResult.Success -> {
                        mutableUiState.update {
                            it.copy(
                                repository = result.data,
                                isRefreshingDetail = false,
                                refreshError = null,
                            )
                        }
                    }

                    is AppResult.Failure -> {
                        mutableUiState.update {
                            it.copy(
                                isRefreshingDetail = false,
                                refreshError = result.error,
                            )
                        }
                    }
                }
            }
    }
}
