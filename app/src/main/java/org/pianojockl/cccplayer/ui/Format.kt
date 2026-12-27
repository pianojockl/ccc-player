package org.pianojockl.cccplayer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import org.pianojockl.cccplayer.domain.HistoryEntry
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

fun formatDuration(ms: Long): String {
    val totalSeconds = max(0L, ms / 1000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

fun formatSeconds(seconds: Int): String = formatDuration(seconds.coerceAtLeast(0) * 1000L)

fun formatDate(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    return runCatching {
        OffsetDateTime.parse(iso)
            .atZoneSameInstant(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMAN))
    }.getOrElse { iso.take(10) }
}

fun formatDateTime(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.GERMAN)
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(epochMs))
}

fun formatClock(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return DateTimeFormatter.ofPattern("HH:mm", Locale.GERMAN)
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(epochMs))
}

fun historyStatus(entry: HistoryEntry?): String? {
    if (entry == null) return null
    if (entry.completed) return "Gesehen"
    if (entry.positionMs > 0L) return "Weiterschauen ab ${formatDuration(entry.positionMs)}"
    return "In Verlauf"
}

fun bestHistoryEntry(entries: List<HistoryEntry>): HistoryEntry? =
    entries.maxByOrNull { it.updatedAt }

fun <V : ViewModel> simpleViewModelFactory(create: () -> V): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = create() as T
    }
