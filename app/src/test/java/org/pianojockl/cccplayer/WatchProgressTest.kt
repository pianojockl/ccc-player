package org.pianojockl.cccplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.pianojockl.cccplayer.domain.HistoryEntry
import org.pianojockl.cccplayer.domain.WatchProgress

class WatchProgressTest {

    @Test
    fun belowThresholdKeepsResumePosition() {
        val outcome = WatchProgress.outcome(positionMs = 60_000L, durationMs = 600_000L, ended = false)
        assertFalse(outcome.completed)
        assertEquals(60_000L, outcome.positionMs)
        assertEquals(600_000L, outcome.durationMs)
    }

    @Test
    fun ninetyFivePercentMarksWatchedAndResetsPosition() {
        val outcome = WatchProgress.outcome(positionMs = 570_000L, durationMs = 600_000L, ended = false)
        assertTrue(outcome.completed)
        assertEquals(0L, outcome.positionMs)
    }

    @Test
    fun playedToEndMarksWatchedEvenWithoutDuration() {
        val outcome = WatchProgress.outcome(positionMs = 0L, durationMs = 0L, ended = true)
        assertTrue(outcome.completed)
        assertEquals(0L, outcome.positionMs)
    }

    @Test
    fun initialTickDoesNotWipeExistingProgress() {
        assertFalse(WatchProgress.shouldSave(0L, 0L, ended = false, entryExists = true))
        assertFalse(WatchProgress.shouldSave(500L, 600_000L, ended = false, entryExists = false))
        assertTrue(WatchProgress.shouldSave(1_200L, 600_000L, ended = false, entryExists = false))
        assertTrue(WatchProgress.shouldSave(600_000L, 600_000L, ended = true, entryExists = true))
    }

    @Test
    fun completedEntryRestartsFromZero() {
        val completed = HistoryEntry(
            id = "slug::deu",
            eventSlug = "slug",
            language = "deu",
            eventTitle = "Titel",
            conferenceTitle = "40C3",
            recordingLabel = "deu 1080p",
            recordingUrl = "https://example.invalid/video.mp4",
            completed = true,
            positionMs = 0L,
            durationMs = 600_000L,
        )
        val partial = completed.copy(completed = false, positionMs = 42_000L)
        assertEquals(0L, WatchProgress.resumePosition(completed))
        assertEquals(42_000L, WatchProgress.resumePosition(partial))
        assertEquals(0L, WatchProgress.resumePosition(null))
    }

    @Test
    fun resumeIsClampedBeforeTheEndAndIgnoresTinyPositions() {
        assertEquals(0L, WatchProgress.clampResume(500L, 600_000L))
        assertEquals(599_500L, WatchProgress.clampResume(600_000L, 600_000L))
        assertEquals(300_000L, WatchProgress.clampResume(300_000L, 600_000L))
    }
}
