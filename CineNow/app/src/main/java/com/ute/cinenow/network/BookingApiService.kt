package com.ute.cinenow.network

import com.google.gson.Gson
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

// ============================================================================
// DTO Sơ đồ ghế (GET /api/showtimes/{id}/seats)
// ============================================================================

data class ShowtimeSeatMapDto(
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
    val seats: List<ShowtimeSeatItemDto>
)

data class ShowtimeSeatItemDto(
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

// ============================================================================
// DTO Giữ ghế tạm thời (POST /api/seat-holds, DELETE /api/seat-holds/{id})
// ============================================================================

data class CreateSeatHoldRequestDto(
    val maSuatChieu: Int,
    val maGheNgois: List<Int>,
    val holdMinutes: Int = 10
)

data class HeldSeatItemDto(
    val maGheNgoi: Int,
    val kyHieuGhe: String,
    val tenLoaiGhe: String,
    val giaGhe: Double
)

data class SeatHoldResponseDto(
    val maPhienGiu: String,
    val maSuatChieu: Int,
    val maNguoiDung: Int,
    val thoiGianTao: String,
    val thoiGianHetHan: String,
    val tongTienGheDuKien: Double,
    val seats: List<HeldSeatItemDto>
)

data class ReleaseSeatHoldResponseDto(
    val maPhienGiu: String,
    val releasedCount: Int
)

// ============================================================================
// DTO Đặt vé & Thanh toán mô phỏng (POST /api/bookings, /payments/mock)
// ============================================================================

data class BookingComboItemRequestDto(
    val maCombo: Int,
    val soLuong: Int = 1
)

data class CreateBookingRequestDto(
    val maSuatChieu: Int,
    val maPhienGiu: String? = null,
    val maGheNgois: List<Int>? = null,
    val maVoucher: String? = null,
    val combos: List<BookingComboItemRequestDto>? = null,
    val maPhongXemChung: Int? = null
)

data class BookingSeatItemDto(
    val maChiTietVeGhe: Int,
    val maGheNgoi: Int,
    val kyHieuGhe: String,
    val tenLoaiGhe: String,
    val giaVeApDung: Double,
    val trangThaiGheVe: String
)

data class BookingComboItemDto(
    val maCombo: Int,
    val tenCombo: String,
    val soLuong: Int,
    val donGiaApDung: Double,
    val thanhTien: Double
)

data class BookingPaymentItemDto(
    val maThanhToan: Int,
    val phuongThuc: String,
    val soTien: Double,
    val maGiaoDichDoiTac: String?,
    val loaiGiaoDich: String,
    val trangThai: String,
    val thoiGianGiaoDich: String
)

data class BookingDetailDto(
    val maDonDatVe: Int,
    val maVeCode: String,
    val maNguoiDung: Int,
    val tenNguoiDung: String,
    val emailNguoiDung: String,
    val soDienThoaiNguoiDung: String,
    val maSuatChieu: Int,
    val maPhim: Int,
    val tenPhim: String,
    val duongDanPoster: String?,
    val phanLoaiTuoi: String,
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
    val maPhongXemChung: Int?,
    val maVoucher: String?,
    val tongTienGoc: Double,
    val tienGiamHang: Double,
    val tienGiamVoucher: Double,
    val tongThanhToan: Double,
    val maQR: String?,
    val trangThaiVe: String,
    val ngayDat: String,
    val thoiGianHetHan: String?,
    val ngayHuy: String?,
    val seats: List<BookingSeatItemDto>,
    val combos: List<BookingComboItemDto>,
    val payments: List<BookingPaymentItemDto>
)

data class MockPaymentRequestDto(
    val phuongThuc: String,
    val giaLapThanhCong: Boolean = true,
    val maGiaoDichDoiTac: String? = null
)

data class MockPaymentResponseDto(
    val maThanhToan: Int?,
    val maDonDatVe: Int,
    val maVeCode: String,
    val phuongThuc: String,
    val soTien: Double,
    val maGiaoDichDoiTac: String?,
    val trangThaiThanhToan: String,
    val trangThaiVe: String,
    val maQR: String?,
    val diemCinePointCongThem: Int,
    val tenHangHienTai: String,
    val thoiGianGiaoDich: String
)

interface BookingApiService {
    @GET("api/showtimes/{id}/seats")
    suspend fun getShowtimeSeats(@Path("id") showtimeId: Int): Response<ApiResponse<ShowtimeSeatMapDto>>

    @POST("api/seat-holds")
    suspend fun createSeatHold(@Body request: CreateSeatHoldRequestDto): Response<ApiResponse<SeatHoldResponseDto>>

    @DELETE("api/seat-holds/{id}")
    suspend fun releaseSeatHold(@Path("id") holdSessionId: String): Response<ApiResponse<ReleaseSeatHoldResponseDto>>

    @POST("api/bookings")
    suspend fun createBooking(@Body request: CreateBookingRequestDto): Response<ApiResponse<BookingDetailDto>>

    @GET("api/bookings/{id}")
    suspend fun getBookingById(@Path("id") bookingId: Int): Response<ApiResponse<BookingDetailDto>>

    @POST("api/bookings/{id}/payments/mock")
    suspend fun processMockPayment(
        @Path("id") bookingId: Int,
        @Body request: MockPaymentRequestDto
    ): Response<ApiResponse<MockPaymentResponseDto>>
}

object BookingApiErrorParser {
    private val gson = Gson()

    fun extractMessage(response: Response<*>, fallback: String): String {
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
                // ignore parse errors
            }
        }
        return fallback
    }
}
