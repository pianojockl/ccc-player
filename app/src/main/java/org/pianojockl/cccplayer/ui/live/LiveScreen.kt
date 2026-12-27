package org.pianojockl.cccplayer.ui.live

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
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.delay
import org.pianojockl.cccplayer.domain.LiveRoom
import org.pianojockl.cccplayer.player.PlayerContract
import org.pianojockl.cccplayer.player.PlayerSession
import org.pianojockl.cccplayer.ui.components.EmptyState
import org.pianojockl.cccplayer.ui.components.ErrorState
import org.pianojockl.cccplayer.ui.components.LoadingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(viewModel: LiveViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            viewModel.refresh(silent = true)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Live") },
                actions = {
                    IconButton(
                        onClick = { viewModel.refresh(silent = state.conferences.isNotEmpty()) },
                        enabled = !state.refreshing && !state.loading,
                    ) {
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
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> LoadingState("Suche Live-Streams …", modifier = Modifier.align(Alignment.TopCenter))
                state.error != null && state.conferences.isEmpty() -> ErrorState(
                    message = state.error ?: "",
                    onRetry = { viewModel.refresh(silent = false) },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
                state.conferences.isEmpty() -> Column(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EmptyState("Momentan sind keine Live-Streams aktiv.")
                    Button(onClick = { viewModel.refresh(silent = false) }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Aktualisieren")
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    state.conferences.forEach { conference ->
                        item(key = "conference-${conference.slug}") {
                            Column(modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) {
                                Text(
                                    text = conference.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (conference.description.isNotBlank()) {
                                    Text(
                                        text = conference.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        conference.groups.forEach { group ->
                            item(key = "group-${conference.slug}-${group.name}") {
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                            items(group.rooms, key = { "room-${conference.slug}-${it.slug}-${it.stream}" }) { room ->
                                LiveRoomCard(
                                    room = room,
                                    onClick = {
                                        val talk = room.currentTalk
                                        val subtitle = listOfNotNull(
                                            talk?.title,
                                            room.conferenceTitle,
                                        ).filter { it.isNotBlank() }.joinToString(" · ")
                                        val session = PlayerSession(
                                            live = true,
                                            url = room.hlsUrl,
                                            title = room.display,
                                            subtitle = subtitle.ifBlank { room.conferenceTitle },
                                            conferenceTitle = room.conferenceTitle,
                                            thumbnailUrl = room.thumbUrl,
                                        )
                                        context.startActivity(PlayerContract.intent(context, session))
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveRoomCard(room: LiveRoom, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.width(126.dp).height(72.dp).clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (!room.thumbUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = room.thumbUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                SurfaceLabel(
                    text = "LIVE",
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LiveTv,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = room.display,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val talk = room.currentTalk
                if (talk != null) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = talk.title,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val times = listOfNotNull(
                        talk.startTime?.takeIf { it.isNotBlank() },
                        talk.endTime?.takeIf { it.isNotBlank() },
                    ).joinToString("–")
                    if (times.isNotBlank()) {
                        Text(
                            text = times,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Stream läuft",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SurfaceLabel(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 5.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.Bold,
        )
    }
}
