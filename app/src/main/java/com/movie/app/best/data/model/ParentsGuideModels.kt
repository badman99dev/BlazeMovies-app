package com.movie.app.best.data.model

import com.google.gson.annotations.SerializedName

/** Response of GET titles/{id}/parentsGuide */
data class ParentsGuideResponse(
    @SerializedName("parentsGuide") val parentsGuide: List<ParentsGuideCategory> = emptyList()
)

data class ParentsGuideCategory(
    @SerializedName("category") val category: String = "",
    @SerializedName("severityBreakdowns") val severityBreakdowns: List<SeverityBreakdown> = emptyList(),
    @SerializedName("reviews") val reviews: List<ParentsGuideReview> = emptyList()
)

data class SeverityBreakdown(
    @SerializedName("severityLevel") val severityLevel: String = "",
    @SerializedName("voteCount") val voteCount: Int = 0
)

data class ParentsGuideReview(
    @SerializedName("text") val text: String = "",
    @SerializedName("isSpoiler") val isSpoiler: Boolean = false
)

/** Response of GET titles/{id}/certificates */
data class CertificatesResponse(
    @SerializedName("certificates") val certificates: List<CertificateEntry> = emptyList()
)

data class CertificateEntry(
    @SerializedName("rating") val rating: String = "",
    @SerializedName("country") val country: CertificateCountry? = null,
    @SerializedName("attributes") val attributes: List<String>? = null
)

data class CertificateCountry(
    @SerializedName("code") val code: String = "",
    @SerializedName("name") val name: String = ""
)