package com.movie.app.best.data.model

/** Response of GET titles/{id}/parentsGuide */
data class ParentsGuideResponse(
    val parentsGuide: List<ParentsGuideCategory> = emptyList()
)

data class ParentsGuideCategory(
    val category: String = "",
    val severityBreakdowns: List<SeverityBreakdown> = emptyList(),
    val reviews: List<ParentsGuideReview> = emptyList()
)

data class SeverityBreakdown(
    val severityLevel: String = "",
    val voteCount: Int = 0
)

data class ParentsGuideReview(
    val text: String = "",
    val isSpoiler: Boolean = false
)

/** Response of GET titles/{id}/certificates */
data class CertificatesResponse(
    val certificates: List<CertificateEntry> = emptyList()
)

data class CertificateEntry(
    val rating: String = "",
    val country: CertificateCountry? = null,
    val attributes: List<String>? = null
)

data class CertificateCountry(
    val code: String = "",
    val name: String = ""
)