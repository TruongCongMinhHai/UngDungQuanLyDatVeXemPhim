package com.ute.cinenow.ui.cineconnect

import com.ute.cinenow.network.ApiResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class CineConnectUserDto(
    val maNguoiDung: Int,
    val hoTen: String,
    val tenTaiKhoan: String?,
    val anhDaiDien: String?,
    val tieuSu: String?,
    val tenHang: String,
    val theLoaiYeuThich: List<String>,
    val phimMuonXem: List<String>,
    val matchPercent: Int,
    val connectionStatus: String,
    val maKetNoi: Int?
)

data class SendFriendRequestBody(
    val targetUserId: Int
)

data class FriendConnectionDto(
    val maKetNoi: Int,
    val maNguoiDungGui: Int,
    val maNguoiDungNhan: Int,
    val trangThai: String,
    val ngayTao: String,
    val ngayCapNhat: String?
)

data class SendMessageBody(
    val noiDung: String
)

data class SendMovieInviteBody(
    val recipientUserId: Int,
    val maPhim: Int,
    val thoiGianMoiChieu: String? = null,
    val noiDung: String? = null
)

data class RespondInviteBody(
    val chapNhan: Boolean
)

data class ChatMessageDto(
    val maTinNhan: Long,
    val maNguoiDungGui: Int,
    val tenNguoiGui: String,
    val maNguoiDungNhan: Int,
    val tenNguoiNhan: String,
    val loaiTinNhan: String,
    val noiDung: String,
    val maPhim: Int?,
    val tenPhim: String?,
    val duongDanPoster: String?,
    val thoiGianMoiChieu: String?,
    val trangThaiLoiMoi: String?,
    val daDoc: Boolean,
    val thoiGianDoc: String?,
    val thoiGianGui: String,
    val isMe: Boolean
)

interface CineConnectApiService {
    @GET("api/friends/discover")
    suspend fun discoverUsers(
        @Query("genre") genre: String? = null,
        @Query("keyword") keyword: String? = null
    ): Response<ApiResponse<List<CineConnectUserDto>>>

    @GET("api/friends")
    suspend fun getFriends(): Response<ApiResponse<List<CineConnectUserDto>>>

    @POST("api/friends/requests")
    suspend fun sendFriendRequest(@Body body: SendFriendRequestBody): Response<ApiResponse<FriendConnectionDto>>

    @POST("api/friends/requests/{connectionId}/accept")
    suspend fun acceptFriendRequest(@Path("connectionId") connectionId: Int): Response<ApiResponse<FriendConnectionDto>>

    @POST("api/friends/requests/{connectionId}/reject")
    suspend fun rejectFriendRequest(@Path("connectionId") connectionId: Int): Response<ApiResponse<FriendConnectionDto>>

    @DELETE("api/friends/{peerUserId}")
    suspend fun removeConnection(@Path("peerUserId") peerUserId: Int): Response<ApiResponse<Any>>

    @GET("api/messages/{peerUserId}")
    suspend fun getConversation(@Path("peerUserId") peerUserId: Int): Response<ApiResponse<List<ChatMessageDto>>>

    @POST("api/messages/{peerUserId}")
    suspend fun sendTextMessage(
        @Path("peerUserId") peerUserId: Int,
        @Body body: SendMessageBody
    ): Response<ApiResponse<ChatMessageDto>>

    @POST("api/invitations")
    suspend fun sendMovieInvitation(@Body body: SendMovieInviteBody): Response<ApiResponse<ChatMessageDto>>

    @PATCH("api/invitations/{messageId}/respond")
    suspend fun respondMovieInvitation(
        @Path("messageId") messageId: Long,
        @Body body: RespondInviteBody
    ): Response<ApiResponse<ChatMessageDto>>
}
