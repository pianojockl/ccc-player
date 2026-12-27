package org.pianojockl.cccplayer.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.pianojockl.cccplayer.ui.components.EmptyState
import org.pianojockl.cccplayer.ui.components.ErrorState
import org.pianojockl.cccplayer.ui.components.EventCard
import org.pianojockl.cccplayer.ui.components.LoadingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onOpenEvent: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(title = { Text("Suche") })
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                singleLine = true,
                placeholder = { Text("Titel, Stichwort, Konferenz …") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboard?.hide()
                        viewModel.submit()
                    },
                ),
                trailingIcon = {
                    Row {
                        if (state.query.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    if (state.showingSearch) viewModel.clearSearch()
                                    else viewModel.setQuery("")
                                },
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Eingabe löschen")
                            }
                        }
                        IconButton(
                            onClick = {
                                keyboard?.hide()
                                viewModel.submit()
                            },
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Suchen")
                        }
                    }
                },
            )

            val events = if (state.showingSearch) state.results else state.recent
            val error = if (state.showingSearch) state.error else state.recentError

            when {
                state.loading -> LoadingState(if (state.showingSearch) "Suche …" else "Lade neueste Aufzeichnungen …")
                error != null -> ErrorState(
                    message = error,
                    onRetry = {
                        if (state.showingSearch) viewModel.submit() else viewModel.loadRecent()
                    },
                )
                events.isEmpty() && state.showingSearch -> EmptyState(
                    "Keine Treffer für „${state.submittedQuery}“.",
                )
                events.isEmpty() -> EmptyState("Keine neuesten Aufzeichnungen gefunden.")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text(
                            text = if (state.showingSearch) "Treffer für „${state.submittedQuery}“"
                            else "Neueste Aufzeichnungen",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                    items(events, key = { it.slug }) { event ->
                        EventCard(
                            event = event,
                            history = null,
                            onClick = { onOpenEvent(event.slug) },
                        )
                    }
                }
            }
        }
    }
}
