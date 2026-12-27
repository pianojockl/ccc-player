package org.pianojockl.cccplayer.ui.conferences

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.pianojockl.cccplayer.ui.components.EmptyState
import org.pianojockl.cccplayer.ui.components.ErrorState
import org.pianojockl.cccplayer.ui.components.LoadingState
import org.pianojockl.cccplayer.ui.formatDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConferencePickerScreen(
    viewModel: ConferencePickerViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filtered = state.filtered

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Konferenz wählen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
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
                            Icon(Icons.Filled.Close, contentDescription = "Suche löschen")
                        }
                    }
                },
                placeholder = { Text("Konferenz, Kürzel oder Slug suchen") },
            )

            when {
                state.loading -> LoadingState("Lade Konferenzen …")
                state.error != null -> ErrorState(
                    message = state.error ?: "",
                    onRetry = { viewModel.load(force = true) },
                )
                filtered.isEmpty() -> EmptyState("Keine Konferenz gefunden.")
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filtered, key = { it.acronym }) { conference ->
                        val selected = conference.acronym == state.currentAcronym
                        ListItem(
                            modifier = Modifier.clickable {
                                viewModel.select(conference.acronym)
                                onBack()
                            },
                            headlineContent = {
                                Text(
                                    text = conference.displayTitle,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            supportingContent = {
                                val meta = listOfNotNull(
                                    conference.acronym,
                                    formatDate(conference.lastReleasedAt).takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                Text(meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            trailingContent = if (selected) {
                                {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Ausgewählt",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            } else {
                                null
                            },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
