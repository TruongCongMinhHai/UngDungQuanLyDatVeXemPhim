package com.ute.cinenow.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

data class FavoriteGenreDto(
    val maTheLoai: Int,
    val maCodeTheLoai: String,
    val tenTheLoai: String
)

data class ProfileResponseDto(
    val maNguoiDung: Int,
    val maDinhDanh: String,
    val hoTen: String,
    val soDienThoai: String,
    val email: String,
    val tenTaiKhoan: String?,
    val anhDaiDien: String?,
    val ngaySinh: String?,
    val mssv: String?,
    val tieuSu: String?,
    val vaiTro: String,
    val diemCinePoint: Int,
    val tongChiTieu: Double,
    val tenHang: String,
    val tyLeGiamGia: Double,
    val tongVeDaDat: Int,
    val soThichTheLoais: List<FavoriteGenreDto>
)

data class UpdateProfileRequest(
    val hoTen: String,
    val soDienThoai: String,
    val anhDaiDien: String? = null,
    val ngaySinh: String? = null,
    val tieuSu: String? = null,
    val theLoaiIds: List<Int>? = null
)

data class ChangePasswordRequest(
    val matKhauHienTai: String,
    val matKhauMoi: String,
    val xacNhanMatKhauMoi: String
)

interface ProfileApiService {
    @GET("api/me")
    suspend fun getMyProfile(): Response<ApiResponse<ProfileResponseDto>>

    @PUT("api/me")
    suspend fun updateMyProfile(
        @Body request: UpdateProfileRequest
    ): Response<ApiResponse<ProfileResponseDto>>

    @PUT("api/me/password")
    suspend fun changePassword(
        @Body request: ChangePasswordRequest
    ): Response<ApiResponse<Any?>>
}