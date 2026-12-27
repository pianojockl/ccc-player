package org.pianojockl.cccplayer.ui.recordings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.pianojockl.cccplayer.domain.Event
import org.pianojockl.cccplayer.ui.bestHistoryEntry
import org.pianojockl.cccplayer.ui.components.EmptyState
import org.pianojockl.cccplayer.ui.components.ErrorState
import org.pianojockl.cccplayer.ui.components.EventCard
import org.pianojockl.cccplayer.ui.components.LoadingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingsScreen(
    viewModel: RecordingsViewModel,
    onOpenConference: () -> Unit,
    onOpenEvent: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val filtered = remember(state.events, state.query) {
        val needle = state.query.trim()
        if (needle.isBlank()) {
            state.events
        } else {
            state.events.filter { event ->
                event.displayTitle.contains(needle, ignoreCase = true) ||
                    event.persons.any { it.contains(needle, ignoreCase = true) } ||
                    event.tags.any { it.contains(needle, ignoreCase = true) } ||
                    event.description.contains(needle, ignoreCase = true)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column(
                        modifier = Modifier.clickable(onClick = onOpenConference),
                    ) {
                        Text(
                            text = "Aufzeichnungen",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = state.conferenceTitle.ifBlank { "Konferenz wählen" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh, enabled = !state.refreshing && !state.loading) {
                        if (state.refreshing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = "Aktualisieren")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Filter löschen")
                        }
                    }
                },
                placeholder = {
                    Text(
                        text = if (state.conferenceTitle.isBlank()) "In Konferenz filtern"
                        else "In ${state.conferenceTitle} filtern",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )

            when {
                state.loading -> LoadingState("Lade Aufzeichnungen …")
                state.error != null -> ErrorState(message = state.error ?: "", onRetry = viewModel::refresh)
                state.events.isEmpty() -> EmptyState(
                    "Für diese Konferenz sind noch keine Aufzeichnungen veröffentlicht. " +
                        "Während des Congress erscheinen neue Vorträge laufend – tippe oben auf Aktualisieren.",
                )
                filtered.isEmpty() -> EmptyState("Keine Vorträge passen zu „${state.query.trim()}“.")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.slug }) { event: Event ->
                        EventCard(
                            event = event,
                            history = bestHistoryEntry(state.historyByEvent[event.slug].orEmpty()),
                            onClick = { onOpenEvent(event.slug) },
                        )
                    }
                }
            }
        }
    }
}
