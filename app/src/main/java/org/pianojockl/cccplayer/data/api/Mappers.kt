package org.pianojockl.cccplayer.data.api

import org.pianojockl.cccplayer.domain.Conference
import org.pianojockl.cccplayer.domain.ConferenceDetail
import org.pianojockl.cccplayer.domain.Event
import org.pianojockl.cccplayer.domain.LiveConference
import org.pianojockl.cccplayer.domain.LiveGroup
import org.pianojockl.cccplayer.domain.LiveRoom
import org.pianojockl.cccplayer.domain.LiveTalk
import org.pianojockl.cccplayer.domain.Recording

fun ConferenceDto.toDomain(): Conference = Conference(
    acronym = acronym,
    title = title,
    slug = slug,
    description = description.orEmpty(),
    lastReleasedAt = eventLastReleasedAt,
    logoUrl = logoUrl,
)

fun ConferenceDetailDto.toDomain(): ConferenceDetail = ConferenceDetail(
    conference = Conference(
        acronym = acronym,
        title = title,
        slug = slug,
        description = description.orEmpty(),
        lastReleasedAt = eventLastReleasedAt,
        logoUrl = logoUrl,
    ),
    events = events.map { it.toDomain() },
)

fun EventDto.toDomain(): Event = Event(
    slug = slug,
    title = title,
    subtitle = subtitle,
    description = description.orEmpty(),
    date = date,
    releaseDate = releaseDate,
    durationSec = duration ?: length ?: 0,
    originalLanguage = originalLanguage,
    thumbUrl = thumbUrl,
    posterUrl = posterUrl,
    conferenceTitle = conferenceTitle,
    persons = persons.filter { it.isNotBlank() },
    tags = tags.filter { it.isNotBlank() },
    recordings = recordings.map { it.toDomain() }.filter { it.url.isNotBlank() },
)

fun RecordingDto.toDomain(): Recording = Recording(
    mimeType = mimeType,
    language = language,
    label = label,
    width = width,
    height = height,
    lengthSec = length,
    url = recordingUrl,
)

fun LiveConferenceDto.toDomain(): LiveConference = LiveConference(
    slug = slug,
    title = conference.ifBlank { slug },
    description = description.orEmpty(),
    groups = groups.map { group ->
        LiveGroup(
            name = group.group.ifBlank { "Rooms" },
            rooms = group.rooms
                .filter { it.stream.isNotBlank() }
                .map { room ->
                    LiveRoom(
                        slug = room.slug,
                        display = room.display.ifBlank { room.slug },
                        stream = room.stream,
                        group = group.group.ifBlank { "Rooms" },
                        thumbUrl = room.thumb,
                        posterUrl = room.poster,
                        conferenceSlug = slug,
                        conferenceTitle = conference.ifBlank { slug },
                        currentTalk = room.talks?.current?.toDomain(),
                        nextTalk = room.talks?.next?.toDomain(),
                    )
                },
        ).filter { it.rooms.isNotEmpty() }
    }.filter { it.rooms.isNotEmpty() },
)

fun LiveTalkDto.toDomain(): LiveTalk? {
    val talkTitle = title?.takeIf { it.isNotBlank() } ?: return null
    return LiveTalk(
        title = talkTitle,
        startsAt = fstart,
        endsAt = fend,
        startTime = tstart,
        endTime = tend,
        url = url,
    )
}
