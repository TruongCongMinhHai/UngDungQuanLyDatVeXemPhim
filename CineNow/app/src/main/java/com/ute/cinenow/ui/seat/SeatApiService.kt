package com.ute.cinenow.ui.seat

import com.google.gson.Gson
import com.ute.cinenow.network.ApiResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class SeatMapResponseDto(
    val maSuatChieu: Int,
    val maPhim: Int,
    val tenPhim: String,
    val maRapChieu: Int,
    val tenRap: String,
    val tenNgan: String,
    val maPhongChieu: Int,
    val tenPhong: String,
    val tang: String?,
    val tenDinhDang: String,
    val ngayChieu: String,
    val gioBatDau: String,
    val gioKetThuc: String?,
    val ngonNguChieu: String,
    val giaVeCoBan: Double,
    val phuThuDinhDang: Double,
    val trangThaiSuat: String,
    val tongSoGhe: Int,
    val soGheTrong: Int,
    val soGheDangGiu: Int,
    val soGheDaDat: Int,
    val soGheBaoTri: Int,
    val seats: List<SeatMapItemDto>
)

data class SeatMapItemDto(
    val maGheNgoi: Int,
    val kyHieuGhe: String,
    val hangGhe: String,
    val soGhe: Int,
    val toaDoX: Int,
    val toaDoY: Int,
    val khuVucGhe: String,
    val nhomLienKe: Int,
    val maLoaiGhe: Int,
    val tenLoaiGhe: String,
    val phuThuGhe: Double,
    val giaGhe: Double,
    val trangThaiVatLy: String,
    val trangThai: String,
    val heldByCurrentUser: Boolean,
    val holdExpiresAt: String?,
    val maPhienGiu: String?
)

data class SeatHoldRequestDto(
    val maSuatChieu: Int,
    val maGheNgois: List<Int>,
    val holdMinutes: Int = 10
)

data class SeatHoldResultDto(
    val maPhienGiu: String,
    val maSuatChieu: Int,
    val maNguoiDung: Int,
    val thoiGianTao: String,
    val thoiGianHetHan: String,
    val tongTienGheDuKien: Double
)

data class SeatHoldReleaseDto(
    val maPhienGiu: String,
    val releasedCount: Int
)

interface SeatApiService {
    @GET("api/showtimes/{id}/seats")
    suspend fun getShowtimeSeats(@Path("id") showtimeId: Int): Response<ApiResponse<SeatMapResponseDto>>

    @POST("api/seat-holds")
    suspend fun createSeatHold(@Body request: SeatHoldRequestDto): Response<ApiResponse<SeatHoldResultDto>>

    @DELETE("api/seat-holds/{id}")
    suspend fun releaseSeatHold(@Path("id") holdSessionId: String): Response<ApiResponse<SeatHoldReleaseDto>>
}

object SeatApiMapper {
    private val gson = Gson()

    fun toDomainSeats(dto: SeatMapResponseDto): List<Seat> {
        return dto.seats.map { item ->
            val seatType = if (
                item.tenLoaiGhe.contains("VIP", ignoreCase = true) ||
                item.tenLoaiGhe.contains("đôi", ignoreCase = true) ||
                item.phuThuGhe > 0.0
            ) {
                SeatType.VIP
            } else {
                SeatType.STANDARD
            }

            val zone = when (item.khuVucGhe.uppercase()) {
                "FRONT" -> SeatZone.FRONT
                "CENTER" -> SeatZone.CENTER
                "BACK" -> SeatZone.BACK
                "COUPLE" -> SeatZone.COUPLE
                else -> SeatZone.CENTER
            }

            val status = when (item.trangThai.uppercase()) {
                "AVAILABLE" -> SeatStatus.AVAILABLE
                "HELD" -> if (item.heldByCurrentUser) SeatStatus.AVAILABLE else SeatStatus.HELD
                "BOOKED" -> SeatStatus.BOOKED
                else -> SeatStatus.BLOCKED
            }

            Seat(
                seatId = item.kyHieuGhe,
                row = item.hangGhe,
                number = item.soGhe,
                seatType = seatType,
                status = status,
                positionX = item.toaDoX,
                positionY = item.toaDoY,
                zone = zone,
                adjacencyGroup = item.nhomLienKe,
                price = item.giaGhe.toLong(),
                apiSeatId = item.maGheNgoi
            )
        }
    }

    fun extractErrorMessage(response: Response<*>, fallback: String): String {
        val raw = try {
            response.errorBody()?.string()
        } catch (_: Exception) {
            null
        }
        if (!raw.isNullOrBlank()) {
            try {
                val parsed = gson.fromJson(raw, ApiResponse::class.java)
                if (!parsed?.message.isNullOrBlank()) {
                    return parsed.message
                }
            } catch (_: Exception) {
                // ignore
            }
        }
        return fallback
    }
}
