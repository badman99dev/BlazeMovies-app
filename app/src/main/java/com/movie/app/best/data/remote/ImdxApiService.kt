package com.movie.app.best.data.remote

import com.movie.app.best.data.model.CertificatesResponse
import com.movie.app.best.data.model.ImdbNameDetails
import com.movie.app.best.data.model.ImdbRelationshipsResponse
import com.movie.app.best.data.model.ImdbVideosResponse
import com.movie.app.best.data.model.ParentsGuideResponse
import retrofit2.http.GET
import retrofit2.http.Path

interface ImdxApiService {

    @GET("names/{nameId}")
    suspend fun getNameDetails(
        @Path("nameId") nameId: String
    ): ImdbNameDetails

    @GET("names/{nameId}/relationships")
    suspend fun getRelationships(
        @Path("nameId") nameId: String
    ): ImdbRelationshipsResponse

    @GET("titles/{titleId}/videos")
    suspend fun getVideos(
        @Path("titleId") titleId: String
    ): ImdbVideosResponse

    @GET("titles/{titleId}/parentsGuide")
    suspend fun getParentsGuide(
        @Path("titleId") titleId: String
    ): ParentsGuideResponse

    @GET("titles/{titleId}/certificates")
    suspend fun getCertificates(
        @Path("titleId") titleId: String
    ): CertificatesResponse
}
