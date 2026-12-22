package com.pulseroutines.app.engine

/**
 * Pure Kotlin semantic version comparator for GitHub release update checks.
 */
object VersionComparator {

    fun parse(tag: String): List<Int> {
        return tag.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .split('.')
            .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    }

    /**
     * Returns true when [latestTag] is strictly newer than [currentVersion].
     */
    fun isNewer(currentVersion: String, latestTag: String): Boolean {
        val cur = parse(currentVersion)
        val lat = parse(latestTag)
        val maxLen = maxOf(cur.size, lat.size)
        for (i in 0 until maxLen) {
            val c = cur.getOrElse(i) { 0 }
            val l = lat.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }
}
