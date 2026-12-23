package com.pulseroutines.app.focusin.domain

data class TimeAnchor(
    val anchorWallMillis: Long,
    val anchorElapsedMillis: Long,
    val anchorBootCount: Int,
    val lockedUntilWallMillis: Long
)

object TimeTamperGuard {

    private const val DRIFT_TOLERANCE_MILLIS = 60_000L

    fun effectiveNowMillis(
        wallNowMillis: Long,
        elapsedNowMillis: Long,
        bootCount: Int,
        anchor: TimeAnchor?
    ): Long {
        if (anchor == null || anchor.lockedUntilWallMillis <= 0L) return wallNowMillis

        val sameBoot = anchor.anchorBootCount >= 0 &&
            bootCount >= 0 &&
            bootCount == anchor.anchorBootCount &&
            elapsedNowMillis >= anchor.anchorElapsedMillis

        if (sameBoot) {
            val expectedWallMillis =
                anchor.anchorWallMillis + (elapsedNowMillis - anchor.anchorElapsedMillis)
            val drift = kotlin.math.abs(wallNowMillis - expectedWallMillis)
            if (drift > DRIFT_TOLERANCE_MILLIS) return expectedWallMillis
            return wallNowMillis
        }

        return if (wallNowMillis < anchor.anchorWallMillis) anchor.anchorWallMillis else wallNowMillis
    }

    fun isClockTampered(
        wallNowMillis: Long,
        elapsedNowMillis: Long,
        bootCount: Int,
        anchor: TimeAnchor?
    ): Boolean {
        if (anchor == null || anchor.lockedUntilWallMillis <= 0L) return false
        val sameBoot = anchor.anchorBootCount >= 0 &&
            bootCount >= 0 &&
            bootCount == anchor.anchorBootCount &&
            elapsedNowMillis >= anchor.anchorElapsedMillis
        if (!sameBoot) {
            return wallNowMillis + DRIFT_TOLERANCE_MILLIS < anchor.anchorWallMillis
        }
        val expectedWall =
            anchor.anchorWallMillis + (elapsedNowMillis - anchor.anchorElapsedMillis)
        return kotlin.math.abs(wallNowMillis - expectedWall) > DRIFT_TOLERANCE_MILLIS
    }
}
