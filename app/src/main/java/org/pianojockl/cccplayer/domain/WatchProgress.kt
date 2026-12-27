package org.pianojockl.cccplayer.domain

object WatchProgress {

    const val COMPLETION_FRACTION = 0.95
    const val MIN_SAVE_POSITION_MS = 1_000L
    const val RESUME_THRESHOLD_MS = 1_000L
    const val END_GUARD_MS = 500L

    data class Outcome(
        val completed: Boolean,
        val positionMs: Long,
        val durationMs: Long,
    )

    fun outcome(positionMs: Long, durationMs: Long, ended: Boolean): Outcome {
        val duration = durationMs.coerceAtLeast(0L)
        val position = positionMs.coerceAtLeast(0L).let { if (duration > 0L) it.coerceAtMost(duration) else it }
        val reachedEnd = ended || (duration > 0L && position >= duration * COMPLETION_FRACTION)
        return if (reachedEnd) {
            Outcome(completed = true, positionMs = 0L, durationMs = duration)
        } else {
            Outcome(completed = false, positionMs = position, durationMs = duration)
        }
    }

    /**
     * Guards against the initial 0–1 s of playback (or a failed resume seek) wiping a
     * saved position. Once an entry exists, deliberate rewinds may save 0.
     */
    fun shouldSave(
        positionMs: Long,
        durationMs: Long,
        ended: Boolean,
        entryExists: Boolean,
    ): Boolean = ended || positionMs >= MIN_SAVE_POSITION_MS || (entryExists && durationMs > 0L)

    fun resumePosition(entry: HistoryEntry?): Long =
        if (entry == null || entry.completed) 0L else entry.positionMs.coerceAtLeast(0L)

    fun clampResume(positionMs: Long, durationMs: Long): Long {
        if (positionMs < RESUME_THRESHOLD_MS) return 0L
        if (durationMs <= 0L) return positionMs
        val latestSafe = (durationMs - END_GUARD_MS).coerceAtLeast(0L)
        return positionMs.coerceAtMost(latestSafe)
    }
}
