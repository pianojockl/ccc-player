package org.pianojockl.cccplayer.ui.event

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import org.pianojockl.cccplayer.domain.HistoryEntry
import org.pianojockl.cccplayer.domain.Recording
import org.pianojockl.cccplayer.domain.RecordingSelector
import org.pianojockl.cccplayer.player.PlayerContract
import org.pianojockl.cccplayer.player.PlayerSession
import org.pianojockl.cccplayer.ui.formatDate
import org.pianojockl.cccplayer.ui.formatDuration
import org.pianojockl.cccplayer.ui.formatSeconds
import org.pianojockl.cccplayer.ui.historyStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(
    viewModel: EventDetailViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val event = state.event
    val selectedRecording = state.selectedRecording
    val selectedHistory = state.selectedHistory

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Vortrag",
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
            )
        },
        bottomBar = {
            if (event != null && selectedRecording != null) {
                Surface(tonalElevation = 4.dp, shadowElevation = 8.dp) {
                    Box(
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Button(
                            onClick = {
                                val language = state.selectedLanguage ?: "und"
                                val quality = RecordingSelector.qualityLabel(selectedRecording)
                                val session = PlayerSession(
                                    live = false,
                                    url = selectedRecording.url,
                                    title = event.displayTitle,
                                    subtitle = PlayerContract.subtitleFor(
                                        live = false,
                                        language = language,
                                        quality = quality,
                                        conference = event.conferenceTitle.orEmpty(),
                                    ),
                                    eventSlug = event.slug,
                                    language = language,
                                    recordingLabel = selectedRecording.label.ifBlank { quality },
                                    conferenceTitle = event.conferenceTitle.orEmpty(),
                                    thumbnailUrl = event.thumbUrl,
                                    durationMs = selectedRecording.durationMs.takeIf { it > 0L }
                                        ?: event.durationMs,
                                )
                                context.startActivity(PlayerContract.intent(context, session))
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                        ) {
                            Icon(
                                imageVector = if (selectedHistory?.completed == true) Icons.Filled.Replay
                                else Icons.Filled.PlayArrow,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(primaryActionLabel(selectedHistory))
                        }
                    }
                }
            }
        },
    ) { padding ->
        when {
            event == null && state.loading -> Box(Modifier.fillMaxSize().padding(padding)) {
                org.pianojockl.cccplayer.ui.components.LoadingState("Lade Vortrag …")
            }
            event == null -> Box(Modifier.fillMaxSize().padding(padding)) {
                org.pianojockl.cccplayer.ui.components.ErrorState(
                    message = state.error ?: "Vortrag konnte nicht geladen werden.",
                    onRetry = { viewModel.load(force = true) },
                )
            }
            else -> EventDetailContent(
                state = state,
                onSelectLanguage = viewModel::selectLanguage,
                onSelectRecording = viewModel::selectRecording,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        }
    }
}

@Composable
private fun EventDetailContent(
    state: EventDetailUiState,
    onSelectLanguage: (String) -> Unit,
    onSelectRecording: (Recording) -> Unit,
    modifier: Modifier = Modifier,
) {
    val event = state.event ?: return
    val videos = RecordingSelector.videoRecordings(event.recordings)
    val languages = RecordingSelector.languages(event.recordings, originalLanguage = event.originalLanguage)
    val selectedLanguage = state.selectedLanguage
    val qualities = selectedLanguage?.let { RecordingSelector.qualitiesFor(event.recordings, it) }.orEmpty()
    val history = state.selectedHistory

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            val url = event.thumbUrl ?: event.posterUrl
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    .aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (!url.isNullOrBlank()) {
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
        }
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = event.displayTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (!event.subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = event.subtitle ?: "",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(8.dp))
                val meta = listOfNotNull(
                    formatDate(event.date ?: event.releaseDate).takeIf { it.isNotBlank() },
                    event.conferenceTitle,
                    formatSeconds(event.durationSec).takeIf { event.durationSec > 0 },
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (event.persons.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = event.persons.joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
        if (history != null) {
            item {
                val status = historyStatus(history)
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = status ?: "",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (history.completed) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.primary,
                        )
                        if (!history.completed && history.progressFraction > 0f) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { history.progressFraction },
                                modifier = Modifier.fillMaxWidth().height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${formatDuration(history.positionMs)} von " +
                                    formatDuration(history.durationMs),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (videos.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Text(
                        text = "Für diesen Vortrag gibt es noch keine Video-Aufzeichnung.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            item {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    SelectionHeader("Sprache")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(languages, key = { it }) { language ->
                            FilterChip(
                                selected = language == selectedLanguage,
                                onClick = { onSelectLanguage(language) },
                                label = { Text(RecordingSelector.languageLabel(language)) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SelectionHeader("Qualität")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(qualities, key = { it.url }) { recording ->
                            FilterChip(
                                selected = recording.url == state.selectedRecordingUrl,
                                onClick = { onSelectRecording(recording) },
                                label = { Text(RecordingSelector.qualityLabel(recording)) },
                            )
                        }
                    }
                }
            }
        }
        if (event.description.isNotBlank()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = "Beschreibung",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = event.description.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (event.tags.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Text(
                        text = "Tags: " + event.tags.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun primaryActionLabel(history: HistoryEntry?): String = when {
    history == null -> "Abspielen"
    history.completed -> "Erneut ansehen"
    history.positionMs > 1_000L -> "Weiterschauen ab ${formatDuration(history.positionMs)}"
    else -> "Abspielen"
}
