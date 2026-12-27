package org.pianojockl.cccplayer.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.pianojockl.cccplayer.data.api.CccApi
import org.pianojockl.cccplayer.data.api.toDomain
import org.pianojockl.cccplayer.data.history.HistoryDao
import org.pianojockl.cccplayer.data.history.HistoryEntity
import org.pianojockl.cccplayer.data.history.toDomain
import org.pianojockl.cccplayer.data.settings.UserSettings
import org.pianojockl.cccplayer.domain.Conference
import org.pianojockl.cccplayer.domain.ConferenceDetail
import org.pianojockl.cccplayer.domain.Event
import org.pianojockl.cccplayer.domain.HistoryEntry
import org.pianojockl.cccplayer.domain.LiveConference
import org.pianojockl.cccplayer.domain.PlaybackMeta
import org.pianojockl.cccplayer.domain.WatchProgress
import java.time.OffsetDateTime
import java.util.concurrent.ConcurrentHashMap

class CccRepository(
    private val api: CccApi,
    private val historyDao: HistoryDao,
    private val settings: UserSettings,
) {

    private val conferenceCache = ConcurrentHashMap<String, ConferenceDetail>()
    private val eventCache = ConcurrentHashMap<String, Event>()

    @Volatile
    private var conferencesCache: List<Conference>? = null

    val history: Flow<List<HistoryEntry>> =
        historyDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    fun historyForEvent(slug: String): Flow<List<HistoryEntry>> =
        historyDao.observeForEvent(slug).map { entities -> entities.map { it.toDomain() } }

    suspend fun historyEntry(eventSlug: String, language: String): HistoryEntry? =
        historyDao.getById("$eventSlug::$language")?.toDomain()

    suspend fun conferences(force: Boolean = false): List<Conference> {
        if (!force) conferencesCache?.let { return it }
        val loaded = api.conferences()
            .map { it.toDomain() }
            .filter { it.acronym.isNotBlank() }
            .sortedByDescending { parseTimeOrZero(it.lastReleasedAt) }
        conferencesCache = loaded
        return loaded
    }

    suspend fun conference(acronym: String, force: Boolean = false): ConferenceDetail {
        if (!force) conferenceCache[acronym]?.let { return it }
        val loaded = api.conference(acronym).toDomain()
        val sorted = loaded.copy(
            events = loaded.events.sortedByDescending { parseTimeOrZero(it.date ?: it.releaseDate) },
        )
        conferenceCache[acronym] = sorted
        return sorted
    }

    suspend fun event(slug: String, force: Boolean = false): Event {
        if (!force) eventCache[slug]?.let { return it }
        val loaded = api.event(slug).toDomain()
        eventCache[slug] = loaded
        return loaded
    }

    suspend fun recent(force: Boolean = false): List<Event> =
        api.recent().map { it.toDomain() }.sortedByDescending { parseTimeOrZero(it.releaseDate ?: it.date) }

    suspend fun search(query: String): List<Event> =
        api.search(query).map { it.toDomain() }

    suspend fun live(): List<LiveConference> =
        api.live()
            .filter { it.isCurrentlyStreaming }
            .map { it.toDomain() }
            .filter { it.rooms.isNotEmpty() }

    suspend fun defaultConferenceAcronym(): String {
        val liveSlug = runCatching { live().firstOrNull()?.slug }.getOrNull()
        if (!liveSlug.isNullOrBlank()) return liveSlug
        return runCatching { conferences().firstOrNull()?.acronym }.getOrNull() ?: FALLBACK_CONFERENCE
    }

    suspend fun recordProgress(
        meta: PlaybackMeta,
        positionMs: Long,
        durationMs: Long,
        ended: Boolean,
    ): HistoryEntry? {
        val existing = historyDao.getById(meta.historyId)?.toDomain()
        if (!WatchProgress.shouldSave(positionMs, durationMs, ended, existing != null)) {
            return existing
        }
        val outcome = WatchProgress.outcome(positionMs, durationMs, ended)
        val effectiveDuration = when {
            outcome.durationMs > 0L -> outcome.durationMs
            existing != null && existing.durationMs > 0L -> existing.durationMs
            else -> meta.initialDurationMs
        }
        val entry = HistoryEntity(
            id = meta.historyId,
            eventSlug = meta.eventSlug,
            language = meta.language,
            eventTitle = meta.eventTitle.ifBlank { existing?.eventTitle.orEmpty() },
            conferenceTitle = meta.conferenceTitle.ifBlank { existing?.conferenceTitle.orEmpty() },
            recordingLabel = meta.recordingLabel.ifBlank { existing?.recordingLabel.orEmpty() },
            recordingUrl = meta.recordingUrl.ifBlank { existing?.recordingUrl.orEmpty() },
            thumbnailUrl = meta.thumbnailUrl ?: existing?.thumbnailUrl,
            positionMs = outcome.positionMs,
            durationMs = effectiveDuration,
            completed = outcome.completed,
            updatedAt = System.currentTimeMillis(),
        )
        historyDao.upsert(entry)
        historyDao.prune(MAX_HISTORY)
        return entry.toDomain()
    }

    suspend fun deleteHistory(id: String) {
        historyDao.deleteById(id)
    }

    suspend fun clearHistory() {
        historyDao.clear()
    }

    suspend fun setSelectedConference(acronym: String) {
        settings.setSelectedConference(acronym)
    }

    private fun parseTimeOrZero(value: String?): Long {
        if (value.isNullOrBlank()) return 0L
        return runCatching { OffsetDateTime.parse(value).toInstant().toEpochMilli() }.getOrDefault(0L)
    }

    companion object {
        const val FALLBACK_CONFERENCE = "40c3"
        private const val MAX_HISTORY = 300
    }
}
