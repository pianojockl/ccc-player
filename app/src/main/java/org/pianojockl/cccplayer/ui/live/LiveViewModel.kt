package org.pianojockl.cccplayer.ui.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.pianojockl.cccplayer.data.CccRepository
import org.pianojockl.cccplayer.domain.LiveConference
import org.pianojockl.cccplayer.ui.userMessage

data class LiveUiState(
    val conferences: List<LiveConference> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
)

class LiveViewModel(private val repository: CccRepository) : ViewModel() {

    private val _state = MutableStateFlow(LiveUiState())
    val state: StateFlow<LiveUiState> = _state.asStateFlow()

    init {
        refresh(silent = false)
    }

    fun refresh(silent: Boolean) {
        _state.update {
            if (silent) it.copy(refreshing = true) else it.copy(loading = true, error = null)
        }
        viewModelScope.launch {
            runCatching { repository.live() }
                .onSuccess { conferences ->
                    _state.update {
                        it.copy(
                            conferences = conferences,
                            loading = false,
                            refreshing = false,
                            error = null,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        if (it.conferences.isNotEmpty()) {
                            it.copy(loading = false, refreshing = false)
                        } else {
                            it.copy(
                                loading = false,
                                refreshing = false,
                                error = error.userMessage("Live-Streams konnten nicht geladen werden"),
                            )
                        }
                    }
                }
        }
    }
}
