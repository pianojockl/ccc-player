package org.pianojockl.cccplayer.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import org.pianojockl.cccplayer.domain.RecordingSelector
import org.pianojockl.cccplayer.player.PlayerContract
import org.pianojockl.cccplayer.player.PlayerSession
import org.pianojockl.cccplayer.ui.components.EmptyState
import org.pianojockl.cccplayer.ui.components.LoadingState
import org.pianojockl.cccplayer.ui.formatDateTime
import org.pianojockl.cccplayer.ui.formatDuration
import org.pianojockl.cccplayer.ui.historyStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(viewModel: HistoryViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Verlauf löschen?") },
            text = { Text("Alle Fortschritte und gesehenen Vorträge werden aus dem Verlauf entfernt.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAll()
                        confirmClear = false
                    },
                ) { Text("Leeren") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Abbrechen") }
            },
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Verlauf") },
                actions = {
                    if (state.entries.isNotEmpty()) {
                        TextButton(onClick = { confirmClear = true }) { Text("Leeren") }
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                !state.loaded -> LoadingState("Lade Verlauf …")
                state.entries.isEmpty() -> EmptyState(
                    "Noch nichts gesehen. Öffne eine Aufzeichnung, dann erscheint sie hier – " +
                        "inklusive der Stelle, an der du weiterschauen kannst.",
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.entries, key = { it.id }) { entry ->
                        HistoryCard(
                            entry = entry,
                            onOpen = {
                                val quality = entry.recordingLabel.ifBlank { "Video" }
                                val session = PlayerSession(
                                    live = false,
                                    url = entry.recordingUrl,
                                    title = entry.eventTitle,
                                    subtitle = PlayerContract.subtitleFor(
                                        live = false,
                                        language = entry.language,
                                        quality = quality,
                                        conference = entry.conferenceTitle,
                                    ),
                                    eventSlug = entry.eventSlug,
                                    language = entry.language,
                                    recordingLabel = entry.recordingLabel,
                                    conferenceTitle = entry.conferenceTitle,
                                    thumbnailUrl = entry.thumbnailUrl,
                                    durationMs = entry.durationMs,
                                )
                                context.startActivity(PlayerContract.intent(context, session))
                            },
                            onDelete = { viewModel.delete(entry.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    entry: HistoryEntry,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier.width(112.dp).height(64.dp).clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (!entry.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = entry.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.eventTitle.ifBlank { entry.eventSlug },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val meta = listOfNotNull(
                    entry.conferenceTitle.takeIf { it.isNotBlank() },
                    RecordingSelector.languageLabel(entry.language),
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = historyStatus(entry) ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (entry.completed) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.primary,
                )
                if (!entry.completed && entry.durationMs > 0L) {
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { entry.progressFraction },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${formatDuration(entry.positionMs)} / ${formatDuration(entry.durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val updated = formatDateTime(entry.updatedAt)
                if (updated.isNotBlank()) {
                    Text(
                        text = "zuletzt $updated",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Aus Verlauf entfernen")
            }
        }
    }
}
