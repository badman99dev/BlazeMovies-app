package com.movie.app.best.data.util

import com.movie.app.best.data.model.CertificatesResponse
import com.movie.app.best.data.model.ParentsGuideResponse
import com.movie.app.best.data.model.SeverityBreakdown

/**
 * Blur/moderation signals derived from IMDb data (parents guide + age certificate).
 * Every field here is an "allow blur" signal; none of them vetoes another source.
 * Backend (content_moderation) and TMDB (adult) are combined at the call site so
 * that a single signal from ANY source still triggers blur.
 */
data class TitleSafety(
    val ageRating: String = "",
    val ratingCountry: String = "",
    val adultRating: Boolean = false,
    val pgSexualAboveMild: Boolean = false,
    val pgSexualMildOrLess: Boolean = false
)

private enum class SexualLevel(val rank: Int) {
    UNKNOWN(-1), NONE(0), MILD(1), MODERATE(2), SEVERE(3)
}

private fun levelOf(label: String): SexualLevel = when (label.trim().lowercase()) {
    "none" -> SexualLevel.NONE
    "mild" -> SexualLevel.MILD
    "moderate" -> SexualLevel.MODERATE
    "severe" -> SexualLevel.SEVERE
    else -> SexualLevel.UNKNOWN
}

private fun sexualLevel(guide: ParentsGuideResponse?): SexualLevel {
    val category = guide?.parentsGuide?.firstOrNull { c ->
        c.category.equals("SEXUAL_CONTENT", ignoreCase = true) ||
            c.category.replace("_", "").equals("sexualcontent", ignoreCase = true)
    } ?: return SexualLevel.UNKNOWN
    val breakdowns = category.severityBreakdowns.filter { it.voteCount > 0 }
    if (breakdowns.isEmpty()) return SexualLevel.UNKNOWN
    val top = breakdowns.maxWithOrNull(
        compareBy<SeverityBreakdown>({ it.voteCount }, { levelOf(it.severityLevel).rank })
    ) ?: return SexualLevel.UNKNOWN
    return levelOf(top.severityLevel)
}

/** India first, then UK (BBFC). Returns (raw rating, country code). */
fun pickAgeRating(certs: CertificatesResponse?): Pair<String, String>? {
    val entries = certs?.certificates.orEmpty().filter { it.rating.isNotBlank() }
    fun pick(code: String) = entries.firstOrNull { it.country?.code.equals(code, ignoreCase = true) }
    val chosen = pick("IN") ?: pick("GB") ?: return null
    return chosen.rating.trim() to (chosen.country?.code ?: "").uppercase()
}

/**
 * Adult-equivalent ratings: India "A", and UK "18" or above (BBFC 18 / R18).
 */
fun isAdultRating(rating: String, country: String): Boolean {
    val r = rating.trim().uppercase()
    return when (country.trim().uppercase()) {
        "IN" -> r == "A"
        "GB" -> r == "18" || r == "R18"
        else -> false
    }
}

fun evaluateTitleSafety(guide: ParentsGuideResponse?, certs: CertificatesResponse?): TitleSafety {
    val level = sexualLevel(guide)
    val pick = pickAgeRating(certs)
    val country = pick?.second ?: ""
    val rating = pick?.first ?: ""
    return TitleSafety(
        ageRating = rating,
        ratingCountry = country,
        adultRating = pick != null && isAdultRating(pick.first, country),
        pgSexualAboveMild = level == SexualLevel.MODERATE || level == SexualLevel.SEVERE,
        pgSexualMildOrLess = level == SexualLevel.NONE || level == SexualLevel.MILD
    )
}
