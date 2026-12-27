package org.pianojockl.cccplayer

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.pianojockl.cccplayer.data.api.ConferenceDetailDto
import org.pianojockl.cccplayer.data.api.LiveConferenceDto
import org.pianojockl.cccplayer.data.api.toDomain

class ApiMappingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Test
    fun conferenceEventsWithoutRecordingsMapToEmptyList() {
        val payload = """
            {
              "acronym": "40c3",
              "title": "40C3: Model Citizens",
              "slug": "congress/2026",
              "event_last_released_at": "2026-12-27T00:00:00.000+01:00",
              "events": [
                {
                  "guid": "x",
                  "title": "Opening",
                  "slug": "40c3-opening",
                  "date": "2026-12-27T11:00:00.000+01:00",
                  "duration": 1401,
                  "persons": ["A", "B"],
                  "tags": ["40c3"],
                  "thumb_url": "https://example.invalid/thumb.jpg"
                }
              ]
            }
        """.trimIndent()
        val detail = json.decodeFromString<ConferenceDetailDto>(payload).toDomain()
        assertEquals("40C3: Model Citizens", detail.conference.title)
        assertEquals(1, detail.events.size)
        val event = detail.events.first()
        assertEquals("Opening", event.title)
        assertEquals(1401, event.durationSec)
        assertTrue(event.recordings.isEmpty())
        assertEquals(listOf("A", "B"), event.persons)
    }

    @Test
    fun liveStreamsV2JsonMapsRoomsAndCurrentTalk() {
        val payload = """
            [
              {
                "slug": "40c3",
                "conference": "40C3: Model Citizens",
                "isCurrentlyStreaming": true,
                "groups": [
                  {
                    "group": "Main Halls",
                    "rooms": [
                      {
                        "slug": "access",
                        "display": "access",
                        "stream": "s1",
                        "thumb": "https://example.invalid/s1.jpg",
                        "talks": {
                          "current": {
                            "title": "Opening Ceremony",
                            "tstart": "11:00",
                            "tend": "11:25",
                            "url": "https://example.invalid/talk"
                          }
                        }
                      },
                      {
                        "slug": "offline",
                        "display": "Offline",
                        "stream": ""
                      }
                    ]
                  }
                ]
              },
              {
                "slug": "past",
                "conference": "Past",
                "isCurrentlyStreaming": false,
                "groups": []
              }
            ]
        """.trimIndent()
        val conferences = json.decodeFromString<List<LiveConferenceDto>>(payload)
            .filter { it.isCurrentlyStreaming }
            .map { it.toDomain() }
        assertEquals(1, conferences.size)
        val live = conferences.first()
        assertEquals("40c3", live.slug)
        assertEquals(1, live.rooms.size)
        val room = live.rooms.first()
        assertEquals("s1", room.stream)
        assertEquals("Opening Ceremony", room.currentTalk?.title)
        assertEquals("11:00", room.currentTalk?.startTime)
        assertEquals("https://cdn.c3voc.de/hls/s1/native_hd.m3u8", room.hlsUrl)
    }
}
