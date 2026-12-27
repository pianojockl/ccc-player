package org.pianojockl.cccplayer.ui.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.pianojockl.cccplayer.data.CccRepository
import org.pianojockl.cccplayer.domain.Event
import org.pianojockl.cccplayer.domain.HistoryEntry
import org.pianojockl.cccplayer.domain.Recording
import org.pianojockl.cccplayer.domain.RecordingSelector
import org.pianojockl.cccplayer.ui.userMessage

data class EventDetailUiState(
    val event: Event? = null,
    val history: List<HistoryEntry> = emptyList(),
    val selectedLanguage: String? = null,
    val selectedRecordingUrl: String? = null,
    val loading: Boolean = true,
    val error: String? = null,
) {
    val selectedRecording: Recording?
        get() = event?.recordings?.firstOrNull { it.url == selectedRecordingUrl }

    val selectedHistory: HistoryEntry?
        get() = selectedLanguage?.let { language -> history.firstOrNull { it.language == language } }
}

class EventDetailViewModel(
    private val repository: CccRepository,
    private val slug: String,
) : ViewModel() {

    private val _state = MutableStateFlow(EventDetailUiState())
    val state: StateFlow<EventDetailUiState> = _state.asStateFlow()

    init {
        load(force = false)
        viewModelScope.launch {
            repository.historyForEvent(slug).collect { entries ->
                _state.update { it.copy(history = entries) }
            }
        }
    }

    fun load(force: Boolean = false) {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            runCatching { repository.event(slug, force) }
                .onSuccess { event ->
                    val current = _state.value
                    val previousSelection = current.selectedRecording
                    val stillValid = previousSelection?.takeIf { p -> event.recordings.any { it.url == p.url } }
                    val recording = stillValid ?: RecordingSelector.defaultRecording(
                        event.recordings,
                        originalLanguage = event.originalLanguage,
                    )
                    _state.update {
                        it.copy(
                            event = event,
                            loading = false,
                            error = null,
                            selectedLanguage = recording?.language?.ifBlank { "und" },
                            selectedRecordingUrl = recording?.url,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            loading = false,
                            error = error.userMessage("Vortrag konnte nicht geladen werden"),
                        )
                    }
                }
        }
    }

    fun selectLanguage(language: String) {
        val event = _state.value.event ?: return
        val recording = RecordingSelector.qualitiesFor(event.recordings, language).firstOrNull() ?: return
        _state.update {
            it.copy(
                selectedLanguage = language,
                selectedRecordingUrl = recording.url,
            )
        }
    }

    fun selectRecording(recording: Recording) {
        _state.update {
            it.copy(
                selectedLanguage = recording.language.ifBlank { "und" },
                selectedRecordingUrl = recording.url,
            )
        }
    }
}
