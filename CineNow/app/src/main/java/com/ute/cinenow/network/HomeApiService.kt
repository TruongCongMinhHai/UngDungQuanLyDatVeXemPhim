package com.ute.cinenow.network

import retrofit2.Response
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class HomeAreaDto(
    val maKhuVuc: Int,
    val tenKhuVuc: String
)

data class HomeCineMatchMovieDto(
    val maPhim: Int,
    val tenPhim: String,
    val moTaGoiY: String,
    val diemKhopPhanTram: Int,
    val diemDanhGiaTB: Double,
    val thoiLuongPhut: Int,
    val dinhDangNoiBat: String,
    val giaThapNhat: Double?,
    val phanLoaiTuoi: String,
    val duongDanPoster: String?,
    val noiBat: Boolean
)

data class HomeHotMovieDto(
    val maPhim: Int,
    val tenPhim: String,
    val theLoais: List<String>,
    val thoiLuongPhut: Int,
    val diemDanhGiaTB: Double,
    val phanLoaiTuoi: String,
    val duongDanPoster: String?
)

data class HomeUpcomingMovieDto(
    val maPhim: Int,
    val tenPhim: String,
    val theLoais: List<String>,
    val ngayKhoiChieu: String?,
    val duongDanPoster: String?,
    val daBatNhacNho: Boolean
)

data class HomeResponseDto(
    val selectedKhuVucId: Int?,
    val selectedKhuVucTen: String,
    val areas: List<HomeAreaDto>,
    val unreadNotificationCount: Int,
    val cineMatchMovies: List<HomeCineMatchMovieDto>,
    val hotMovies: List<HomeHotMovieDto>,
    val upcomingMovies: List<HomeUpcomingMovieDto>
)

data class ReminderStatusDto(
    val maPhim: Int,
    val daBatNhacNho: Boolean
)

interface HomeApiService {
    @GET("api/home")
    suspend fun getHome(@Query("khuVucId") khuVucId: Int? = null): Response<ApiResponse<HomeResponseDto>>

    @POST("api/home/reminders/{movieId}")
    suspend fun enableReminder(@Path("movieId") movieId: Int): Response<ApiResponse<ReminderStatusDto>>

    @DELETE("api/home/reminders/{movieId}")
    suspend fun disableReminder(@Path("movieId") movieId: Int): Response<ApiResponse<ReminderStatusDto>>
}
