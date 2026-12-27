package org.pianojockl.cccplayer.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.pianojockl.cccplayer.data.CccRepository
import org.pianojockl.cccplayer.domain.HistoryEntry

data class HistoryUiState(
    val entries: List<HistoryEntry> = emptyList(),
    val loaded: Boolean = false,
)

class HistoryViewModel(private val repository: CccRepository) : ViewModel() {

    val state: StateFlow<HistoryUiState> = repository.history
        .map { HistoryUiState(entries = it, loaded = true) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun delete(id: String) {
        viewModelScope.launch { runCatching { repository.deleteHistory(id) } }
    }

    fun clearAll() {
        viewModelScope.launch { runCatching { repository.clearHistory() } }
    }
}
