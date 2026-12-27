package org.pianojockl.cccplayer.domain

object RecordingSelector {

    fun videoRecordings(recordings: List<Recording>): List<Recording> =
        recordings.filter { it.isVideoMp4 }

    fun languages(
        recordings: List<Recording>,
        preferredLanguage: String? = null,
        originalLanguage: String? = null,
    ): List<String> {
        val available = videoRecordings(recordings).map { it.language.ifBlank { "und" } }.distinct()
        return available.sortedWith(
            compareBy<String> { languageRank(it, preferredLanguage, originalLanguage) }.thenBy { it },
        )
    }

    fun qualitiesFor(recordings: List<Recording>, language: String): List<Recording> =
        videoRecordings(recordings)
            .filter { it.language.ifBlank { "und" } == language }
            .sortedWith(
                compareByDescending<Recording> { it.height ?: 0 }
                    .thenByDescending { it.width ?: 0 }
                    .thenByDescending { it.lengthSec ?: 0 },
            )

    fun defaultRecording(
        recordings: List<Recording>,
        preferredLanguage: String? = null,
        originalLanguage: String? = null,
    ): Recording? {
        val videos = videoRecordings(recordings)
        if (videos.isEmpty()) return null
        val language = languages(videos, preferredLanguage, originalLanguage).firstOrNull() ?: return null
        return qualitiesFor(videos, language).firstOrNull()
    }

    fun languageLabel(code: String): String = when (code) {
        "deu" -> "Deutsch"
        "eng" -> "English"
        "fra" -> "Français"
        "spa" -> "Español"
        "ita" -> "Italiano"
        "rus" -> "Русский"
        "por" -> "Português"
        "deu-eng-fra" -> "Deutsch / English / Français"
        "und" -> "Ohne Sprache"
        else -> code.replace('-', '/')
    }

    fun qualityLabel(recording: Recording): String {
        val height = recording.height ?: 0
        return when {
            height >= 1080 -> "1080p"
            height >= 720 -> "720p"
            height >= 576 -> "576p"
            height >= 480 -> "480p"
            height > 0 -> "${height}p"
            recording.label.isNotBlank() -> recording.label
            else -> "Video"
        }
    }

    private fun languageRank(language: String, preferred: String?, original: String?): Int = when {
        preferred != null && language == preferred -> 0
        language == "deu" -> 1
        original != null && language == original -> 2
        language == "deu-eng-fra" -> 3
        language == "eng" -> 4
        else -> 5
    }
}
