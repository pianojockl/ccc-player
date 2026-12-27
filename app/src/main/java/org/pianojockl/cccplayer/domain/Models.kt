package org.pianojockl.cccplayer.domain

data class Conference(
    val acronym: String,
    val title: String,
    val slug: String,
    val description: String = "",
    val lastReleasedAt: String? = null,
    val logoUrl: String? = null,
) {
    val displayTitle: String get() = title.ifBlank { acronym }
}

data class ConferenceDetail(
    val conference: Conference,
    val events: List<Event>,
)

data class Event(
    val slug: String,
    val title: String,
    val subtitle: String? = null,
    val description: String = "",
    val date: String? = null,
    val releaseDate: String? = null,
    val durationSec: Int = 0,
    val originalLanguage: String? = null,
    val thumbUrl: String? = null,
    val posterUrl: String? = null,
    val conferenceTitle: String? = null,
    val persons: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val recordings: List<Recording> = emptyList(),
) {
    val durationMs: Long get() = durationSec.coerceAtLeast(0) * 1000L
    val displayTitle: String get() = title.ifBlank { slug }
}

data class Recording(
    val mimeType: String,
    val language: String,
    val label: String,
    val width: Int? = null,
    val height: Int? = null,
    val lengthSec: Int? = null,
    val url: String,
) {
    val isVideoMp4: Boolean
        get() = mimeType == "video/mp4" && url.isNotBlank()

    val durationMs: Long get() = (lengthSec ?: 0).coerceAtLeast(0) * 1000L
}

data class LiveConference(
    val slug: String,
    val title: String,
    val description: String = "",
    val groups: List<LiveGroup> = emptyList(),
) {
    val rooms: List<LiveRoom> get() = groups.flatMap { it.rooms }
}

data class LiveGroup(
    val name: String,
    val rooms: List<LiveRoom>,
)

data class LiveRoom(
    val slug: String,
    val display: String,
    val stream: String,
    val group: String,
    val thumbUrl: String? = null,
    val posterUrl: String? = null,
    val conferenceSlug: String = "",
    val conferenceTitle: String = "",
    val currentTalk: LiveTalk? = null,
    val nextTalk: LiveTalk? = null,
) {
    val hlsUrl: String get() = "https://cdn.c3voc.de/hls/$stream/native_hd.m3u8"
}

data class LiveTalk(
    val title: String,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val url: String? = null,
)

data class HistoryEntry(
    val id: String,
    val eventSlug: String,
    val language: String,
    val eventTitle: String,
    val conferenceTitle: String,
    val recordingLabel: String,
    val recordingUrl: String,
    val thumbnailUrl: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    val updatedAt: Long = 0L,
) {
    val progressFraction: Float
        get() = when {
            completed -> 1f
            durationMs <= 0L -> 0f
            else -> (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        }
}

data class PlaybackMeta(
    val eventSlug: String,
    val language: String,
    val eventTitle: String,
    val conferenceTitle: String,
    val recordingLabel: String,
    val recordingUrl: String,
    val thumbnailUrl: String? = null,
    val initialDurationMs: Long = 0L,
) {
    val historyId: String get() = historyId(eventSlug, language)
}

fun historyId(eventSlug: String, language: String): String = "$eventSlug::$language"
