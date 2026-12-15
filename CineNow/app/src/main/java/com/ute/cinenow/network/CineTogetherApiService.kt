package com.ute.cinenow.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class RoomOverviewItemDto(
    val maPhongXemChung: Int,
    val maPinPhong: String,
    val tenPhong: String,
    val tenRap: String,
    val thoiGianDuKien: String,
    val soThanhVienHienTai: Int,
    val soThanhVienToiDa: Int,
    val tuDongChiaTien: Boolean,
    val trangThaiPhong: String,
    val phimDanDauHoacDaChot: String?,
    val duongDanPoster: String?,
    val laTruongPhong: Boolean,
    val dangThamGia: Boolean = true,
    val conHoatDong: Boolean = false
)

data class RoomInvitationDto(
    val maLoiMoi: Long,
    val maPhongXemChung: Int,
    val maPhong: String,
    val tenPhong: String,
    val tenRap: String,
    val maNguoiMoi: Int,
    val tenNguoiMoi: String,
    val trangThaiLoiMoi: String,
    val trangThaiHienThi: String,
    val trangThaiPhong: String,
    val ngayTao: String
)

data class InvitableFriendDto(
    val maNguoiDung: Int,
    val hoTen: String,
    val email: String,
    val anhDaiDien: String?,
    val daLaThanhVien: Boolean,
    val daGuiLoiMoiDangCho: Boolean
)

data class PendingInviteSummaryDto(
    val maLoiMoi: Long,
    val maNguoiDung: Int,
    val hoTen: String,
    val email: String,
    val ngayGui: String
)

data class SendRoomInvitationRequest(
    val maNguoiDungNhan: Int
)

data class SendBatchRoomInvitationsRequest(
    val maNguoiDungNhans: List<Int>
)

data class BatchInviteResultDto(
    val soLoiMoiDaGui: Int,
    val danhSachDaGui: List<String> = emptyList(),
    val danhSachBoQua: List<String> = emptyList()
)

data class AddRoomMovieRequest(
    val maPhim: Int
)

data class FinalizeRoomRequest(
    val maPhimChot: Int? = null
)

data class CineTogetherOverviewDto(
    val phongDangBinhChon: List<RoomOverviewItemDto> = emptyList(),
    val buoiXemGanDay: List<RoomOverviewItemDto> = emptyList(),
    val loiMoiThamGia: List<RoomInvitationDto> = emptyList(),
    val lichSuPhong: List<RoomOverviewItemDto> = emptyList()
)

data class CreateRoomRequest(
    val tenPhong: String,
    val maRapChieu: Int? = null,
    val thoiGianDuKien: String? = null,
    val soThanhVienToiDa: Int = 4,
    val tuDongChiaTien: Boolean = true,
    val phimDeCuIds: List<Int>? = null
)

data class JoinRoomRequest(
    val maPinPhong: String
)

data class VoteMovieRequest(
    val maPhim: Int
)

data class SendRoomMessageRequest(
    val noiDung: String
)

data class NominatedMovieVoteDto(
    val maPhim: Int,
    val tenPhim: String,
    val phanLoaiTuoi: String,
    val thoiLuongPhut: Int,
    val diemDanhGiaTB: Double,
    val duongDanPoster: String?,
    val soPhieu: Int,
    val tyLePhanTram: Int,
    val laPhimDanDau: Boolean,
    val toiDaChon: Boolean,
    val nguoiDaChon: List<String> = emptyList()
)

data class RoomDetailDto(
    val maPhongXemChung: Int,
    val maPinPhong: String,
    val tenPhong: String,
    val maTruongPhong: Int,
    val tenTruongPhong: String,
    val laTruongPhong: Boolean,
    val tenRap: String,
    val diaChiRap: String? = null,
    val thoiGianDuKien: String,
    val soThanhVienHienTai: Int,
    val soThanhVienToiDa: Int,
    val soLoiMoiDangCho: Int = 0,
    val tuDongChiaTien: Boolean,
    val trangThaiPhong: String,
    val maPhimChot: Int?,
    val maPhimToiDaBau: Int?,
    val tongSoPhieuDaBau: Int,
    val dangHoaPhieu: Boolean = false,
    val cacPhimHoaPhieuIds: List<Int> = emptyList(),
    val danhSachPhimDeCu: List<NominatedMovieVoteDto> = emptyList()
)

data class RoomMemberItemDto(
    val maNguoiDung: Int,
    val hoTen: String,
    val anhDaiDien: String?,
    val vaiTroTrongPhong: String,
    val thoiGianThamGia: String,
    val maPhimDaBau: Int?,
    val tenPhimDaBau: String?
)

data class RoomMembersResponseDto(
    val maPhongXemChung: Int,
    val maPinPhong: String,
    val tenPhong: String,
    val trangThaiPhong: String,
    val laTruongPhong: Boolean = false,
    val soThanhVienHienTai: Int,
    val soThanhVienToiDa: Int,
    val soChoConTrong: Int,
    val soLoiMoiDangCho: Int = 0,
    val thanhVien: List<RoomMemberItemDto> = emptyList(),
    val loiMoiDangCho: List<PendingInviteSummaryDto> = emptyList()
)

data class SplitBillItemDto(
    val maNguoiDung: Int,
    val hoTen: String,
    val soTienPhaiTra: Double,
    val phuongThucVi: String?,
    val trangThaiTra: String
)

data class RoomResultDto(
    val maPhongXemChung: Int,
    val maPinPhong: String,
    val tenPhong: String,
    val trangThaiPhong: String,
    val tenRap: String,
    val thoiGianDuKien: String,
    val tuDongChiaTien: Boolean,
    val soThanhVienHienTai: Int,
    val maPhimChot: Int?,
    val tenPhimChot: String?,
    val phanLoaiTuoi: String?,
    val thoiLuongPhut: Int?,
    val diemDanhGiaTB: Double?,
    val duongDanPoster: String?,
    val soPhieuPhimThang: Int,
    val tongSoPhieu: Int,
    val tyLeDongThuan: Int,
    val maDonDatVe: Int?,
    val danhSachChiaTien: List<SplitBillItemDto>
)

data class RoomMessageDto(
    val maTinNhanPhong: Long,
    val maNguoiDung: Int,
    val hoTen: String,
    val anhDaiDien: String?,
    val vaiTroTrongPhong: String,
    val noiDung: String,
    val thoiGianGui: String,
    val laCuaToi: Boolean
)

interface CineTogetherApiService {
    @GET("api/rooms")
    suspend fun getRoomsOverview(): Response<ApiResponse<CineTogetherOverviewDto>>

    @GET("api/rooms/invitations")
    suspend fun getMyInvitations(): Response<ApiResponse<List<RoomInvitationDto>>>

    @GET("api/rooms/{roomId}/invitable-friends")
    suspend fun getInvitableFriends(
        @Path("roomId") roomId: Int
    ): Response<ApiResponse<List<InvitableFriendDto>>>

    @POST("api/rooms/{roomId}/invitations")
    suspend fun sendRoomInvitation(
        @Path("roomId") roomId: Int,
        @Body request: SendRoomInvitationRequest
    ): Response<ApiResponse<RoomInvitationDto>>

    @POST("api/rooms/{roomId}/invitations/batch")
    suspend fun sendBatchRoomInvitations(
        @Path("roomId") roomId: Int,
        @Body request: SendBatchRoomInvitationsRequest
    ): Response<ApiResponse<BatchInviteResultDto>>

    @POST("api/rooms/{roomId}/movies")
    suspend fun addNominatedMovie(
        @Path("roomId") roomId: Int,
        @Body request: AddRoomMovieRequest
    ): Response<ApiResponse<RoomDetailDto>>

    @POST("api/rooms/invitations/{inviteId}/accept")
    suspend fun acceptInvitation(
        @Path("inviteId") inviteId: Long
    ): Response<ApiResponse<RoomDetailDto>>

    @POST("api/rooms/invitations/{inviteId}/decline")
    suspend fun declineInvitation(
        @Path("inviteId") inviteId: Long
    ): Response<ApiResponse<Any?>>

    @POST("api/rooms")
    suspend fun createRoom(
        @Body request: CreateRoomRequest
    ): Response<ApiResponse<RoomDetailDto>>

    @POST("api/rooms/join")
    suspend fun joinRoom(
        @Body request: JoinRoomRequest
    ): Response<ApiResponse<RoomDetailDto>>

    @GET("api/rooms/{roomId}")
    suspend fun getRoomDetail(
        @Path("roomId") roomId: Int
    ): Response<ApiResponse<RoomDetailDto>>

    @GET("api/rooms/{roomId}/members")
    suspend fun getRoomMembers(
        @Path("roomId") roomId: Int
    ): Response<ApiResponse<RoomMembersResponseDto>>

    @POST("api/rooms/{roomId}/vote")
    suspend fun voteMovie(
        @Path("roomId") roomId: Int,
        @Body request: VoteMovieRequest
    ): Response<ApiResponse<RoomDetailDto>>

    @POST("api/rooms/{roomId}/finalize")
    suspend fun finalizeRoom(
        @Path("roomId") roomId: Int,
        @Body request: FinalizeRoomRequest? = null
    ): Response<ApiResponse<RoomResultDto>>

    @GET("api/rooms/{roomId}/result")
    suspend fun getRoomResult(
        @Path("roomId") roomId: Int
    ): Response<ApiResponse<RoomResultDto>>

    @POST("api/rooms/{roomId}/leave")
    suspend fun leaveRoom(
        @Path("roomId") roomId: Int
    ): Response<ApiResponse<Any?>>

    @GET("api/rooms/{roomId}/messages")
    suspend fun getRoomMessages(
        @Path("roomId") roomId: Int
    ): Response<ApiResponse<List<RoomMessageDto>>>

    @POST("api/rooms/{roomId}/messages")
    suspend fun sendRoomMessage(
        @Path("roomId") roomId: Int,
        @Body request: SendRoomMessageRequest
    ): Response<ApiResponse<RoomMessageDto>>
}