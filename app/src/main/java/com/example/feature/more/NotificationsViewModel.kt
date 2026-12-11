package com.example.feature.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.formatCleanSupabaseError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val items: List<NotificationItem> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isMarkingAll: Boolean = false,
    val errorMessage: String? = null,
    val actionErrorMessage: String? = null,
) {
    val unreadCount: Int
        get() = items.count { it.isUnread }
}

class NotificationsViewModel(
    private val repository: NotificationsRepository = NotificationsRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private var requestSeq: Long = 0L

    init {
        loadNotifications(isRefresh = false)
    }

    fun loadNotifications(isRefresh: Boolean = false) {
        val seq = ++requestSeq
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isLoading = !isRefresh && state.items.isEmpty(),
                    isRefreshing = isRefresh,
                    errorMessage = if (isRefresh) state.errorMessage else null,
                    actionErrorMessage = null,
                )
            }

            val result = repository.fetchRecentNotifications()
            if (seq != requestSeq) return@launch

            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            items = list,
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    fun refresh() {
        loadNotifications(isRefresh = true)
    }

    fun markItemAsRead(item: NotificationItem) {
        val id = item.id?.trim()?.takeIf { it.isNotEmpty() } ?: return
        if (!item.isUnread) return

        val optimisticReadAt = currentUtcIsoTimestamp()
        _uiState.update { state ->
            state.copy(
                items = state.items.map { existing ->
                    if (existing.id == id && existing.isUnread) {
                        existing.copy(readAt = optimisticReadAt)
                    } else {
                        existing
                    }
                },
                actionErrorMessage = null,
            )
        }

        viewModelScope.launch {
            val result = repository.markAsRead(id)
            result.fold(
                onSuccess = { persistedReadAt ->
                    _uiState.update { state ->
                        state.copy(
                            items = state.items.map { existing ->
                                if (existing.id == id) existing.copy(readAt = persistedReadAt) else existing
                            },
                        )
                    }
                },
                onFailure = { error ->
                    // Revert unread state on failure and surface real error
                    _uiState.update { state ->
                        state.copy(
                            items = state.items.map { existing ->
                                if (existing.id == id) existing.copy(readAt = null) else existing
                            },
                            actionErrorMessage = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    fun markAllAsRead() {
        val stateSnapshot = _uiState.value
        if (stateSnapshot.isMarkingAll) return
        val unreadIds = stateSnapshot.items
            .filter { it.isUnread }
            .mapNotNull { it.id?.trim()?.takeIf { id -> id.isNotEmpty() } }
        if (unreadIds.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isMarkingAll = true, actionErrorMessage = null) }
            val result = repository.markAllAsRead(unreadIds)
            result.fold(
                onSuccess = { persistedReadAt ->
                    val unreadSet = unreadIds.toSet()
                    _uiState.update { state ->
                        state.copy(
                            items = state.items.map { item ->
                                if (item.id != null && item.id in unreadSet && item.isUnread) {
                                    item.copy(readAt = persistedReadAt)
                                } else {
                                    item
                                }
                            },
                            isMarkingAll = false,
                            actionErrorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isMarkingAll = false,
                            actionErrorMessage = error.toDisplayMessage(),
                        )
                    }
                },
            )
        }
    }

    private fun Throwable.toDisplayMessage(): String =
        formatCleanSupabaseError(this)
}
