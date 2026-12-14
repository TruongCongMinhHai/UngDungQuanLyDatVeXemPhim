package com.ute.cinenow.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

data class CineMatchPreferencesDto(
    val hasSaved: Boolean,
    val genreCodes: List<String> = emptyList(),
    val moodCode: String?,
    val groupCode: String?
)

data class SaveCineMatchPreferencesRequest(
    val genreCodes: List<String>,
    val moodCode: String,
    val groupCode: String
)

data class CineMatchRecommendRequest(
    val genreCodes: List<String>,
    val moodCode: String?,
    val groupCode: String?
)

data class CineMatchReasonDto(
    val title: String,
    val detail: String
)

data class CineMatchMovieResultDto(
    val maPhim: Int,
    val tenPhim: String,
    val tenGoc: String?,
    val phanLoaiTuoi: String,
    val thoiLuongPhut: Int,
    val diemDanhGiaTB: Double,
    val duongDanPoster: String?,
    val theLoaiHienThi: String,
    val tag: String,
    val percent: Int,
    val reasons: List<CineMatchReasonDto> = emptyList()
)

data class CineMatchRecommendResponseDto(
    val summary: String,
    val genreNotice: String?,
    val results: List<CineMatchMovieResultDto> = emptyList()
)

interface CineMatchApiService {
    @GET("api/cinematch/preferences")
    suspend fun getPreferences(): Response<ApiResponse<CineMatchPreferencesDto>>

    @PUT("api/cinematch/preferences")
    suspend fun savePreferences(@Body request: SaveCineMatchPreferencesRequest): Response<ApiResponse<CineMatchPreferencesDto>>

    @POST("api/cinematch/recommend")
    suspend fun recommend(@Body request: CineMatchRecommendRequest): Response<ApiResponse<CineMatchRecommendResponseDto>>
}