package com.ute.cinenow.network

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class TicketListItemDto(
    val maDonDatVe: Int,
    val maVeCode: String,
    val trangThaiVe: String,
    val maPhim: Int,
    val tenPhim: String,
    val phanLoaiTuoi: String,
    val duongDanPoster: String?,
    val tenRap: String,
    val tenPhong: String,
    val tenDinhDang: String,
    val ngayChieu: String,
    val gioBatDau: String,
    val danhSachGhe: List<String>,
    val tongThanhToan: Double,
    val phuongThucThanhToan: String?,
    val coHoanTien: Boolean,
    val isGroupTicket: Boolean,
    val tenPhongXemChung: String?,
    val ngayDat: String,
    val ngayHuy: String?
)

data class TicketSeatDto(
    val maGheNgoi: Int,
    val kyHieuGhe: String,
    val tenLoaiGhe: String,
    val giaVeApDung: Double,
    val trangThaiGheVe: String
)

data class TicketComboDto(
    val maCombo: Int,
    val tenCombo: String,
    val soLuong: Int,
    val donGiaApDung: Double
)

data class TicketPaymentDto(
    val maThanhToan: Int,
    val phuongThuc: String,
    val soTien: Double,
    val loaiGiaoDich: String,
    val trangThai: String,
    val thoiGianGiaoDich: String
)

data class TicketDetailDto(
    val maDonDatVe: Int,
    val maVeCode: String,
    val maQR: String?,
    val trangThaiVe: String,
    val ngayDat: String,
    val ngayHuy: String?,
    val maPhim: Int,
    val tenPhim: String,
    val tenGoc: String?,
    val phanLoaiTuoi: String,
    val thoiLuongPhut: Int,
    val duongDanPoster: String?,
    val tenRap: String,
    val diaChiRap: String,
    val tenPhong: String,
    val tang: String?,
    val tenDinhDang: String,
    val ngayChieu: String,
    val gioBatDau: String,
    val ngonNguChieu: String,
    val tongTienGoc: Double,
    val tienGiamHang: Double,
    val tienGiamVoucher: Double,
    val maVoucher: String?,
    val tongThanhToan: Double,
    val isGroupTicket: Boolean,
    val maPhongXemChung: Int?,
    val tenPhongXemChung: String?,
    val maPinPhong: String?,
    val danhSachGhe: List<TicketSeatDto>,
    val danhSachCombo: List<TicketComboDto>,
    val lichSuThanhToan: List<TicketPaymentDto>
)

interface TicketsApiService {
    @GET("api/me/tickets")
    suspend fun getMyTickets(
        @Query("scope") scope: String? = null,
        @Query("status") status: String? = null,
        @Query("search") search: String? = null
    ): Response<ApiResponse<List<TicketListItemDto>>>

    @GET("api/tickets/{id}")
    suspend fun getTicketDetail(
        @Path("id") orderId: Int
    ): Response<ApiResponse<TicketDetailDto>>
}