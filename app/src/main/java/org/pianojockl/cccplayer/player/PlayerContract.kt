package org.pianojockl.cccplayer.player

import android.content.Context
import android.content.Intent
import org.pianojockl.cccplayer.domain.PlaybackMeta
import org.pianojockl.cccplayer.domain.RecordingSelector
import org.pianojockl.cccplayer.domain.historyId

data class PlayerSession(
    val live: Boolean,
    val url: String,
    val title: String,
    val subtitle: String = "",
    val eventSlug: String = "",
    val language: String = "",
    val recordingLabel: String = "",
    val conferenceTitle: String = "",
    val thumbnailUrl: String? = null,
    val durationMs: Long = 0L,
) {
    val playbackMeta: PlaybackMeta
        get() = PlaybackMeta(
            eventSlug = eventSlug,
            language = language,
            eventTitle = title,
            conferenceTitle = conferenceTitle,
            recordingLabel = recordingLabel,
            recordingUrl = url,
            thumbnailUrl = thumbnailUrl,
            initialDurationMs = durationMs,
        )

    val historyKey: String get() = historyId(eventSlug, language)

    fun subtitleLine(): String {
        if (subtitle.isNotBlank()) return subtitle
        return if (live) "Live-Stream" else "Aufzeichnung"
    }
}

object PlayerContract {

    private const val EXTRA_LIVE = "live"
    private const val EXTRA_URL = "url"
    private const val EXTRA_TITLE = "title"
    private const val EXTRA_SUBTITLE = "subtitle"
    private const val EXTRA_EVENT_SLUG = "event_slug"
    private const val EXTRA_LANGUAGE = "language"
    private const val EXTRA_RECORDING_LABEL = "recording_label"
    private const val EXTRA_CONFERENCE = "conference"
    private const val EXTRA_THUMBNAIL = "thumbnail"
    private const val EXTRA_DURATION = "duration_ms"

    fun intent(context: Context, session: PlayerSession): Intent =
        Intent(context, PlayerActivity::class.java).apply {
            putExtra(EXTRA_LIVE, session.live)
            putExtra(EXTRA_URL, session.url)
            putExtra(EXTRA_TITLE, session.title)
            putExtra(EXTRA_SUBTITLE, session.subtitle)
            putExtra(EXTRA_EVENT_SLUG, session.eventSlug)
            putExtra(EXTRA_LANGUAGE, session.language)
            putExtra(EXTRA_RECORDING_LABEL, session.recordingLabel)
            putExtra(EXTRA_CONFERENCE, session.conferenceTitle)
            putExtra(EXTRA_THUMBNAIL, session.thumbnailUrl)
            putExtra(EXTRA_DURATION, session.durationMs)
        }

    fun session(intent: Intent): PlayerSession = PlayerSession(
        live = intent.getBooleanExtra(EXTRA_LIVE, false),
        url = intent.getStringExtra(EXTRA_URL).orEmpty(),
        title = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
        subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty(),
        eventSlug = intent.getStringExtra(EXTRA_EVENT_SLUG).orEmpty(),
        language = intent.getStringExtra(EXTRA_LANGUAGE).orEmpty(),
        recordingLabel = intent.getStringExtra(EXTRA_RECORDING_LABEL).orEmpty(),
        conferenceTitle = intent.getStringExtra(EXTRA_CONFERENCE).orEmpty(),
        thumbnailUrl = intent.getStringExtra(EXTRA_THUMBNAIL),
        durationMs = intent.getLongExtra(EXTRA_DURATION, 0L),
    )

    fun subtitleFor(live: Boolean, language: String, quality: String, conference: String): String {
        if (live) return if (conference.isNotBlank()) conference else "Live-Stream"
        val languageLabel = RecordingSelector.languageLabel(language)
        return listOf(languageLabel, quality, conference)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
    }
}
