package org.pianojockl.cccplayer.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ConferencesResponseDto(
    val conferences: List<ConferenceDto> = emptyList(),
)

@Serializable
data class ConferenceDto(
    val acronym: String = "",
    val title: String = "",
    val slug: String = "",
    val description: String? = null,
    @SerialName("event_last_released_at") val eventLastReleasedAt: String? = null,
    val url: String? = null,
    @SerialName("logo_url") val logoUrl: String? = null,
)

@Serializable
data class ConferenceDetailDto(
    val acronym: String = "",
    val title: String = "",
    val slug: String = "",
    val description: String? = null,
    @SerialName("event_last_released_at") val eventLastReleasedAt: String? = null,
    val url: String? = null,
    @SerialName("logo_url") val logoUrl: String? = null,
    val events: List<EventDto> = emptyList(),
)

@Serializable
data class EventsResponseDto(
    val events: List<EventDto> = emptyList(),
)

@Serializable
data class EventDto(
    val guid: String? = null,
    val title: String = "",
    val subtitle: String? = null,
    val slug: String = "",
    val description: String? = null,
    val date: String? = null,
    @SerialName("release_date") val releaseDate: String? = null,
    val length: Int? = null,
    val duration: Int? = null,
    @SerialName("original_language") val originalLanguage: String? = null,
    @SerialName("thumb_url") val thumbUrl: String? = null,
    @SerialName("poster_url") val posterUrl: String? = null,
    @SerialName("conference_title") val conferenceTitle: String? = null,
    val persons: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val recordings: List<RecordingDto> = emptyList(),
    @SerialName("view_count") val viewCount: Int? = null,
    @SerialName("frontend_link") val frontendLink: String? = null,
)

@Serializable
data class RecordingDto(
    @SerialName("mime_type") val mimeType: String = "",
    val language: String = "",
    val label: String = "",
    val width: Int? = null,
    val height: Int? = null,
    val length: Int? = null,
    @SerialName("recording_url") val recordingUrl: String = "",
)

@Serializable
data class LiveConferenceDto(
    val slug: String = "",
    val conference: String = "",
    val description: String? = null,
    val isCurrentlyStreaming: Boolean = false,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val groups: List<LiveGroupDto> = emptyList(),
)

@Serializable
data class LiveGroupDto(
    val group: String = "",
    val rooms: List<LiveRoomDto> = emptyList(),
)

@Serializable
data class LiveRoomDto(
    val slug: String = "",
    val display: String = "",
    val stream: String = "",
    val link: String? = null,
    val thumb: String? = null,
    val poster: String? = null,
    val talks: LiveTalksDto? = null,
)

@Serializable
data class LiveTalksDto(
    val current: LiveTalkDto? = null,
    val next: LiveTalkDto? = null,
)

@Serializable
data class LiveTalkDto(
    val title: String? = null,
    val start: Long? = null,
    val fstart: String? = null,
    val fend: String? = null,
    val tstart: String? = null,
    val tend: String? = null,
    val url: String? = null,
)
