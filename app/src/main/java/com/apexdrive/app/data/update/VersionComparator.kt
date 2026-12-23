package com.apexdrive.app.data.update

/**
 * Pure semantic version comparator for GitHub Release tags (e.g. "v1.0.2" vs "1.0.1").
 */
object VersionComparator {

    fun normalize(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore("-").trim()

    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseSegments(remoteVersion)
        val currentParts = parseSegments(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseSegments(version: String): List<Int> =
        normalize(version)
            .split(".")
            .map { part -> part.filter(Char::isDigit).toIntOrNull() ?: 0 }
}
