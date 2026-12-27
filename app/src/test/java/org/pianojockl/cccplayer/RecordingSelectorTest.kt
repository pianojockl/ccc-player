package org.pianojockl.cccplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.pianojockl.cccplayer.domain.Recording
import org.pianojockl.cccplayer.domain.RecordingSelector

class RecordingSelectorTest {

    private val recordings = listOf(
        Recording("video/mp4", "eng", "eng 1080p", 1920, 1080, 1401, "https://example.invalid/eng-1080.mp4"),
        Recording("video/mp4", "deu", "deu 576p", 720, 576, 1401, "https://example.invalid/deu-576.mp4"),
        Recording("video/mp4", "deu", "deu 1080p", 1920, 1080, 1401, "https://example.invalid/deu-1080.mp4"),
        Recording("video/webm", "deu", "deu 1080p webm", 1920, 1080, 1401, "https://example.invalid/deu.webm"),
        Recording("audio/mpeg", "deu", "deu", 0, 0, 1401, "https://example.invalid/deu.mp3"),
        Recording("video/mp4", "deu-eng-fra", "deu-eng-fra 1080p", 1920, 1080, 1401, "https://example.invalid/multi.mp4"),
        Recording("video/mp4", "fra", "fra 1080p", 1920, 1080, 1401, "https://example.invalid/fra.mp4"),
    )

    @Test
    fun onlyMp4VideosAreSelectable() {
        val videos = RecordingSelector.videoRecordings(recordings)
        assertEquals(5, videos.size)
        assertTrue(videos.all { it.mimeType == "video/mp4" })
        assertFalse(videos.any { it.url.endsWith(".mp3") || it.url.endsWith(".webm") })
    }

    @Test
    fun germanIsPreferredThenHighestQuality() {
        val selected = RecordingSelector.defaultRecording(recordings)
        assertNotNull(selected)
        assertEquals("deu", selected?.language)
        assertEquals("https://example.invalid/deu-1080.mp4", selected?.url)
        assertEquals("1080p", selected?.let { RecordingSelector.qualityLabel(it) })
    }

    @Test
    fun preferredLanguageWinsWhenAvailable() {
        val selected = RecordingSelector.defaultRecording(recordings, preferredLanguage = "eng")
        assertEquals("eng", selected?.language)
    }

    @Test
    fun originalLanguageIsUsedAsFallbackBeforeEnglish() {
        assertEquals(
            listOf("deu", "fra", "deu-eng-fra", "eng"),
            RecordingSelector.languages(recordings, originalLanguage = "fra"),
        )
    }

    @Test
    fun qualitiesForLanguageAreSortedAndOnlyContainThatLanguage() {
        val deu = RecordingSelector.qualitiesFor(recordings, "deu")
        assertEquals(listOf("deu 1080p", "deu 576p"), deu.map { it.label })
        assertTrue(deu.all { it.language == "deu" && it.mimeType == "video/mp4" })
    }

    @Test
    fun noVideoReturnsNull() {
        val audioOnly = recordings.filter { it.mimeType.startsWith("audio/") }
        assertEquals(null, RecordingSelector.defaultRecording(audioOnly))
    }
}
