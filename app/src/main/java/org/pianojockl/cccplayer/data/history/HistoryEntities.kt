package org.pianojockl.cccplayer.data.history

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.pianojockl.cccplayer.domain.HistoryEntry

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val id: String,
    val eventSlug: String,
    val language: String,
    val eventTitle: String,
    val conferenceTitle: String,
    val recordingLabel: String,
    val recordingUrl: String,
    val thumbnailUrl: String?,
    val positionMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val updatedAt: Long,
)

fun HistoryEntity.toDomain(): HistoryEntry = HistoryEntry(
    id = id,
    eventSlug = eventSlug,
    language = language,
    eventTitle = eventTitle,
    conferenceTitle = conferenceTitle,
    recordingLabel = recordingLabel,
    recordingUrl = recordingUrl,
    thumbnailUrl = thumbnailUrl,
    positionMs = positionMs,
    durationMs = durationMs,
    completed = completed,
    updatedAt = updatedAt,
)
