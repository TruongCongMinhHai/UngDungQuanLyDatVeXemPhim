package com.ute.cinenow.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class RegisterRequest(
    val hoTen: String,
    val soDienThoai: String,
    val email: String,
    val matKhau: String,
    val tenTaiKhoan: String? = null,
    val tenThietBi: String? = null
)

data class LoginRequest(
    val taiKhoan: String,
    val matKhau: String,
    val tenThietBi: String? = null,
    val fcmToken: String? = null
)

data class RefreshTokenRequest(
    val refreshToken: String
)

data class LogoutRequest(
    val refreshToken: String?
)

data class ForgotPasswordRequest(
    val taiKhoan: String,
    val mucDich: String = "RESET_PASSWORD"
)

data class OtpSendResponseDto(
    val maskedTarget: String,
    val expiresInSeconds: Int,
    val devOtpCode: String?
)

data class VerifyOtpRequest(
    val taiKhoan: String,
    val maCode: String,
    val mucDich: String = "RESET_PASSWORD"
)

data class VerifyOtpResponseDto(
    val verified: Boolean,
    val mucDich: String
)

data class ResetPasswordRequest(
    val taiKhoan: String,
    val maCode: String,
    val matKhauMoi: String
)

data class UserSummaryDto(
    val maNguoiDung: Int,
    val maDinhDanh: String,
    val hoTen: String,
    val email: String,
    val soDienThoai: String,
    val vaiTro: String,
    val anhDaiDien: String?,
    val diemCinePoint: Int,
    val tenHang: String
)

data class AuthResponseDto(
    val accessToken: String,
    val accessTokenExpiresAtUtc: String,
    val refreshToken: String,
    val maPhien: Long,
    val user: UserSummaryDto
)

data class SessionDto(
    val maPhien: Long,
    val tenThietBi: String?,
    val ngayTao: String,
    val thoiGianHetHan: String,
    val daThuHoi: Boolean
)

interface AuthApiService {
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<AuthResponseDto>>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<AuthResponseDto>>

    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<ApiResponse<OtpSendResponseDto>>

    @POST("api/auth/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<ApiResponse<VerifyOtpResponseDto>>

    @POST("api/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<ApiResponse<Any?>>

    @POST("api/auth/refresh")
    suspend fun refresh(@Body request: RefreshTokenRequest): Response<ApiResponse<AuthResponseDto>>

    @POST("api/auth/logout")
    suspend fun logout(@Body request: LogoutRequest): Response<ApiResponse<Any?>>

    @GET("api/auth/sessions")
    suspend fun getSessions(): Response<ApiResponse<List<SessionDto>>>

    @DELETE("api/auth/sessions/{id}")
    suspend fun revokeSession(@Path("id") sessionId: Long): Response<ApiResponse<Any?>>
}
