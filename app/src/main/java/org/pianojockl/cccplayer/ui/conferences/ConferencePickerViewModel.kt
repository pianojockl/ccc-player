package org.pianojockl.cccplayer.ui.conferences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.pianojockl.cccplayer.data.CccRepository
import org.pianojockl.cccplayer.data.settings.UserSettings
import org.pianojockl.cccplayer.domain.Conference
import org.pianojockl.cccplayer.ui.userMessage

data class ConferencePickerUiState(
    val conferences: List<Conference> = emptyList(),
    val currentAcronym: String? = null,
    val query: String = "",
    val loading: Boolean = true,
    val error: String? = null,
) {
    val filtered: List<Conference>
        get() {
            val needle = query.trim()
            if (needle.isBlank()) return conferences
            return conferences.filter { conference ->
                conference.title.contains(needle, ignoreCase = true) ||
                    conference.acronym.contains(needle, ignoreCase = true) ||
                    conference.slug.contains(needle, ignoreCase = true)
            }
        }
}

class ConferencePickerViewModel(
    private val repository: CccRepository,
    private val settings: UserSettings,
) : ViewModel() {

    private val _state = MutableStateFlow(ConferencePickerUiState())
    val state: StateFlow<ConferencePickerUiState> = _state.asStateFlow()

    init {
        load(force = true)
        viewModelScope.launch {
            settings.selectedConference.collect { acronym ->
                _state.update { it.copy(currentAcronym = acronym) }
            }
        }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun load(force: Boolean = false) {
        if (_state.value.loading && !force) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            runCatching { repository.conferences(force) }
                .onSuccess { conferences ->
                    _state.update { it.copy(conferences = conferences, loading = false, error = null) }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            loading = false,
                            error = error.userMessage("Konferenzen konnten nicht geladen werden"),
                        )
                    }
                }
        }
    }

    fun select(acronym: String, onSaved: () -> Unit) {
        _state.update { it.copy(currentAcronym = acronym) }
        viewModelScope.launch {
            // Keep the ViewModel (and its scope) alive until the write is done;
            // popping the picker immediately would otherwise cancel this job.
            runCatching { settings.setSelectedConference(acronym) }
            onSaved()
        }
    }
}
