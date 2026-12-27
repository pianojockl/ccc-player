package org.pianojockl.cccplayer.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.pianojockl.cccplayer.data.CccRepository
import org.pianojockl.cccplayer.domain.Event
import org.pianojockl.cccplayer.ui.userMessage

data class SearchUiState(
    val query: String = "",
    val submittedQuery: String = "",
    val recent: List<Event> = emptyList(),
    val results: List<Event> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val recentError: String? = null,
) {
    val showingSearch: Boolean get() = submittedQuery.isNotBlank()
}

class SearchViewModel(private val repository: CccRepository) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    init {
        loadRecent()
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun loadRecent() {
        _state.update { it.copy(loading = true, recentError = null, error = null, submittedQuery = "") }
        viewModelScope.launch {
            runCatching { repository.recent() }
                .onSuccess { events ->
                    _state.update { it.copy(recent = events, loading = false, recentError = null) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            loading = false,
                            recentError = error.userMessage("Neueste Aufzeichnungen konnten nicht geladen werden"),
                        )
                    }
                }
        }
    }

    fun submit() {
        val query = _state.value.query.trim()
        if (query.isBlank()) {
            _state.update { it.copy(query = "", submittedQuery = "", results = emptyList(), error = null) }
            if (_state.value.recent.isEmpty()) loadRecent()
            return
        }
        _state.update {
            it.copy(query = query, submittedQuery = query, loading = true, error = null, results = emptyList())
        }
        viewModelScope.launch {
            runCatching { repository.search(query) }
                .onSuccess { events ->
                    _state.update { it.copy(results = events, loading = false, error = null) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            loading = false,
                            error = error.userMessage("Suche fehlgeschlagen"),
                        )
                    }
                }
        }
    }

    fun clearSearch() {
        _state.update {
            it.copy(query = "", submittedQuery = "", results = emptyList(), error = null)
        }
    }
}
