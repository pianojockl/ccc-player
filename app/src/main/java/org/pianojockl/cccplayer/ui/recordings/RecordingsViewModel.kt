package org.pianojockl.cccplayer.ui.recordings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.pianojockl.cccplayer.data.CccRepository
import org.pianojockl.cccplayer.data.settings.UserSettings
import org.pianojockl.cccplayer.domain.Event
import org.pianojockl.cccplayer.domain.HistoryEntry
import org.pianojockl.cccplayer.ui.userMessage

data class RecordingsUiState(
    val selectedAcronym: String? = null,
    val conferenceTitle: String = "",
    val events: List<Event> = emptyList(),
    val query: String = "",
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val historyByEvent: Map<String, List<HistoryEntry>> = emptyMap(),
)

class RecordingsViewModel(
    private val repository: CccRepository,
    private val settings: UserSettings,
) : ViewModel() {

    private val _state = MutableStateFlow(RecordingsUiState())
    val state: StateFlow<RecordingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = settings.selectedConference.first()
            val acronym = saved ?: runCatching { repository.defaultConferenceAcronym() }
                .getOrElse { CccRepository.FALLBACK_CONFERENCE }
            if (saved == null) {
                runCatching { settings.setSelectedConference(acronym) }
            }
            load(acronym, force = false, fullLoading = true)
            settings.selectedConference
                .filterNotNull()
                .distinctUntilChanged()
                .collect { selected ->
                    // The initial emission is usually the acronym we just loaded.
                    // If the picker changed it while the first request was running,
                    // this still picks that newer selection up.
                    if (selected != _state.value.selectedAcronym) {
                        load(selected, force = false, fullLoading = true)
                    }
                }
        }
        viewModelScope.launch {
            repository.history.collect { entries ->
                _state.update { it.copy(historyByEvent = entries.groupBy { entry -> entry.eventSlug }) }
            }
        }
    }

    fun refresh() {
        val acronym = _state.value.selectedAcronym ?: return
        val hasEvents = _state.value.events.isNotEmpty()
        viewModelScope.launch { load(acronym, force = true, fullLoading = !hasEvents) }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    private suspend fun load(acronym: String, force: Boolean, fullLoading: Boolean) {
        _state.update {
            if (fullLoading) {
                it.copy(
                    selectedAcronym = acronym,
                    conferenceTitle = "",
                    events = emptyList(),
                    query = "",
                    loading = true,
                    refreshing = false,
                    error = null,
                )
            } else {
                it.copy(refreshing = true, error = null)
            }
        }
        runCatching { repository.conference(acronym, force) }
            .onSuccess { detail ->
                _state.update {
                    it.copy(
                        selectedAcronym = acronym,
                        conferenceTitle = detail.conference.displayTitle,
                        events = detail.events,
                        loading = false,
                        refreshing = false,
                        error = null,
                    )
                }
            }
            .onFailure { error ->
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = error.userMessage("Aufzeichnungen konnten nicht geladen werden"),
                    )
                }
            }
    }
}
