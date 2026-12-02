package com.movie.app.best.util

/**
 * Shortens [this] string to at most [maxChars] characters (ellipsis included) for
 * display in the player top bar. Longer text is cut and suffixed with "…".
 */
fun String.truncateForDisplay(maxChars: Int = 45): String {
    val trimmed = trim()
    if (maxChars <= 0 || trimmed.length <= maxChars) return trimmed
    return trimmed.take(maxChars - 1).trimEnd() + "…"
}