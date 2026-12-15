package com.ute.cinenow.network

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query

data class NotificationItemDto(
    val maThongBao: Long,
    val tieuDe: String,
    val noiDung: String,
    val loaiThongBao: String,
    val duLieuLienKet: String?,
    val daDoc: Boolean,
    val ngayTao: String
)

data class NotificationListResponseDto(
    val soChuaDoc: Int,
    val danhSach: List<NotificationItemDto>
)

interface NotificationApiService {

    @GET("api/me/notifications")
    suspend fun getMyNotifications(
        @Query("unreadOnly") unreadOnly: Boolean = false
    ): Response<ApiResponse<NotificationListResponseDto>>

    @PATCH("api/me/notifications/{id}/read")
    suspend fun markAsRead(
        @Path("id") id: Long
    ): Response<ApiResponse<NotificationItemDto>>

    @PATCH("api/me/notifications/read-all")
    suspend fun markAllAsRead(): Response<ApiResponse<Any?>>
}