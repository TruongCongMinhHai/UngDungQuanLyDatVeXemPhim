package com.ute.cinenow.network

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class GenreDto(
    val maTheLoai: Int,
    val maCodeTheLoai: String,
    val tenTheLoai: String
)

data class MovieListItemDto(
    val maPhim: Int,
    val tenPhim: String,
    val tenGoc: String?,
    val phanLoaiTuoi: String,
    val thoiLuongPhut: Int,
    val ngayKhoiChieu: String?,
    val ngonNguChinh: String,
    val duongDanPoster: String?,
    val diemDanhGiaTB: Double,
    val tyLeKhuyenNghi: Int,
    val trangThaiChieu: String,
    val theLoais: List<String> = emptyList(),
    val dinhDangs: List<String> = emptyList(),
    val daBatNhacNho: Boolean = false
)

data class MovieArtistDto(
    val maNgheSi: Int,
    val hoTen: String,
    val anhDaiDien: String?,
    val vaiTro: String
)

data class MovieReviewDto(
    val maDanhGia: Int,
    val tenNguoiDung: String,
    val tenRap: String,
    val diemSo: Double,
    val coKhuyenNghi: Boolean,
    val noiDung: String,
    val ngayDanhGia: String
)

data class MovieDetailDto(
    val maPhim: Int,
    val tenPhim: String,
    val tenGoc: String?,
    val phanLoaiTuoi: String,
    val thoiLuongPhut: Int,
    val ngayKhoiChieu: String?,
    val ngonNguChinh: String,
    val moTaNoiDung: String?,
    val duongDanPoster: String?,
    val duongDanBanner: String?,
    val duongDanTrailer: String?,
    val diemDanhGiaTB: Double,
    val tyLeKhuyenNghi: Int,
    val trangThaiChieu: String,
    val theLoais: List<String> = emptyList(),
    val dinhDangs: List<String> = emptyList(),
    val daBatNhacNho: Boolean = false,
    val giaThapNhat: Double? = null,
    val tongLuotDanhGia: Int = 0,
    val ngheSis: List<MovieArtistDto> = emptyList(),
    val danhGias: List<MovieReviewDto> = emptyList()
)

data class CinemaDto(
    val maRapChieu: Int,
    val maKhuVuc: Int,
    val tenKhuVuc: String,
    val tenRap: String,
    val tenNgan: String,
    val nhanBadge: String?,
    val diaChi: String,
    val trangThai: String
)

data class RoomDto(
    val maPhongChieu: Int,
    val maRapChieu: Int,
    val maDinhDang: Int,
    val tenDinhDang: String,
    val phuThuDinhDang: Double,
    val tenPhong: String,
    val tang: String?,
    val trangThai: String
)

data class ShowtimeDto(
    val maSuatChieu: Int,
    val maPhim: Int,
    val tenPhim: String,
    val maRapChieu: Int,
    val tenRap: String,
    val maPhongChieu: Int,
    val tenPhong: String,
    val tenDinhDang: String,
    val ngayChieu: String,
    val gioBatDau: String,
    val gioKetThuc: String?,
    val ngonNguChieu: String,
    val giaVeCoBan: Double,
    val ghiChu: String?,
    val trangThai: String
)

interface CatalogApiService {
    @GET("api/movies")
    suspend fun getMovies(
        @Query("status") status: String? = null,
        @Query("genreId") genreId: Int? = null,
        @Query("search") search: String? = null
    ): Response<ApiResponse<List<MovieListItemDto>>>

    @GET("api/movies/{id}")
    suspend fun getMovieById(@Path("id") movieId: Int): Response<ApiResponse<MovieDetailDto>>

    @GET("api/genres")
    suspend fun getGenres(): Response<ApiResponse<List<GenreDto>>>

    @GET("api/cinemas")
    suspend fun getCinemas(@Query("khuVucId") khuVucId: Int? = null): Response<ApiResponse<List<CinemaDto>>>

    @GET("api/cinemas/{id}/rooms")
    suspend fun getRoomsByCinema(@Path("id") cinemaId: Int): Response<ApiResponse<List<RoomDto>>>

    @GET("api/showtimes")
    suspend fun getShowtimes(
        @Query("movieId") movieId: Int? = null,
        @Query("cinemaId") cinemaId: Int? = null,
        @Query("date") date: String? = null
    ): Response<ApiResponse<List<ShowtimeDto>>>
}