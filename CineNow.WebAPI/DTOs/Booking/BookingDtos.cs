using System.ComponentModel.DataAnnotations;

namespace CineNow.WebAPI.DTOs.Booking;

// ============================================================================
// 1. SO DO GHE THEO SUAT CHIEU (GET /api/showtimes/{id}/seats)
// ============================================================================

public class ShowtimeSeatMapDto
{
    public int MaSuatChieu { get; set; }
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public int MaRapChieu { get; set; }
    public string TenRap { get; set; } = string.Empty;
    public string TenNgan { get; set; } = string.Empty;
    public int MaPhongChieu { get; set; }
    public string TenPhong { get; set; } = string.Empty;
    public string? Tang { get; set; }
    public string TenDinhDang { get; set; } = string.Empty;
    public DateOnly NgayChieu { get; set; }
    public TimeOnly GioBatDau { get; set; }
    public TimeOnly? GioKetThuc { get; set; }
    public string NgonNguChieu { get; set; } = string.Empty;
    public decimal GiaVeCoBan { get; set; }
    public decimal PhuThuDinhDang { get; set; }
    public string TrangThaiSuat { get; set; } = string.Empty;

    public int TongSoGhe { get; set; }
    public int SoGheTrong { get; set; }
    public int SoGheDangGiu { get; set; }
    public int SoGheDaDat { get; set; }
    public int SoGheBaoTri { get; set; }

    public List<ShowtimeSeatItemDto> Seats { get; set; } = new();
}

public class ShowtimeSeatItemDto
{
    public int MaGheNgoi { get; set; }
    public string KyHieuGhe { get; set; } = string.Empty;
    public string HangGhe { get; set; } = string.Empty;
    public int SoGhe { get; set; }
    public int ToaDoX { get; set; }
    public int ToaDoY { get; set; }
    public string KhuVucGhe { get; set; } = string.Empty;
    public int NhomLienKe { get; set; }
    public int MaLoaiGhe { get; set; }
    public string TenLoaiGhe { get; set; } = string.Empty;
    public decimal PhuThuGhe { get; set; }
    public decimal GiaGhe { get; set; }
    public string TrangThaiVatLy { get; set; } = string.Empty;

    /// <summary>AVAILABLE | HELD | BOOKED | BLOCKED</summary>
    public string TrangThai { get; set; } = "AVAILABLE";
    public bool HeldByCurrentUser { get; set; }
    public DateTime? HoldExpiresAt { get; set; }
    public Guid? MaPhienGiu { get; set; }
}

// ============================================================================
// 2. GIU GHE TAM THOI (POST /api/seat-holds, DELETE /api/seat-holds/{id})
// ============================================================================

public class CreateSeatHoldRequest
{
    [Range(1, int.MaxValue, ErrorMessage = "Mã suất chiếu không hợp lệ.")]
    public int MaSuatChieu { get; set; }

    [Required(ErrorMessage = "Vui lòng chọn ít nhất 1 ghế.")]
    [MinLength(1, ErrorMessage = "Vui lòng chọn ít nhất 1 ghế.")]
    [MaxLength(8, ErrorMessage = "Chỉ được giữ tối đa 8 ghế trong một phiên.")]
    public List<int> MaGheNgois { get; set; } = new();

    /// <summary>Số phút giữ ghế tạm (mặc định 10 phút, hợp lệ 2..15 phút).</summary>
    [Range(2, 15, ErrorMessage = "Thời gian giữ ghế phải từ 2 đến 15 phút.")]
    public int? HoldMinutes { get; set; }
}

public class SeatHoldResponseDto
{
    public Guid MaPhienGiu { get; set; }
    public int MaSuatChieu { get; set; }
    public int MaNguoiDung { get; set; }
    public DateTime ThoiGianTao { get; set; }
    public DateTime ThoiGianHetHan { get; set; }
    public decimal TongTienGheDuKien { get; set; }
    public List<HeldSeatItemDto> Seats { get; set; } = new();
}

public class HeldSeatItemDto
{
    public int MaGheNgoi { get; set; }
    public string KyHieuGhe { get; set; } = string.Empty;
    public string TenLoaiGhe { get; set; } = string.Empty;
    public decimal GiaGhe { get; set; }
}

public class ReleaseSeatHoldResponseDto
{
    public Guid MaPhienGiu { get; set; }
    public int ReleasedCount { get; set; }
}

// ============================================================================
// 3. TAO & TRA CUU DON DAT VE (POST /api/bookings, GET /api/bookings/{id})
// ============================================================================

public class CreateBookingRequest
{
    [Range(1, int.MaxValue, ErrorMessage = "Mã suất chiếu không hợp lệ.")]
    public int MaSuatChieu { get; set; }

    /// <summary>Phiên giữ ghế đã tạo từ POST /api/seat-holds (khuyến nghị truyền).</summary>
    public Guid? MaPhienGiu { get; set; }

    /// <summary>Danh sách mã ghế cần đặt (nếu để trống nhưng có MaPhienGiu sẽ lấy toàn bộ ghế trong phiên giữ).</summary>
    public List<int>? MaGheNgois { get; set; }

    [MaxLength(30)]
    public string? MaVoucher { get; set; }

    public List<BookingComboItemRequest>? Combos { get; set; }

    public int? MaPhongXemChung { get; set; }
}

public class BookingComboItemRequest
{
    [Range(1, int.MaxValue)]
    public int MaCombo { get; set; }

    [Range(1, 20)]
    public int SoLuong { get; set; } = 1;
}

public class BookingDetailDto
{
    public int MaDonDatVe { get; set; }
    public string MaVeCode { get; set; } = string.Empty;
    public int MaNguoiDung { get; set; }
    public string TenNguoiDung { get; set; } = string.Empty;
    public string EmailNguoiDung { get; set; } = string.Empty;
    public string SoDienThoaiNguoiDung { get; set; } = string.Empty;

    public int MaSuatChieu { get; set; }
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string? DuongDanPoster { get; set; }
    public string PhanLoaiTuoi { get; set; } = string.Empty;
    public int MaRapChieu { get; set; }
    public string TenRap { get; set; } = string.Empty;
    public string TenNgan { get; set; } = string.Empty;
    public int MaPhongChieu { get; set; }
    public string TenPhong { get; set; } = string.Empty;
    public string? Tang { get; set; }
    public string TenDinhDang { get; set; } = string.Empty;
    public DateOnly NgayChieu { get; set; }
    public TimeOnly GioBatDau { get; set; }
    public TimeOnly? GioKetThuc { get; set; }

    public int? MaPhongXemChung { get; set; }
    public string? MaVoucher { get; set; }

    public decimal TongTienGoc { get; set; }
    public decimal TienGiamHang { get; set; }
    public decimal TienGiamVoucher { get; set; }
    public decimal TongThanhToan { get; set; }

    public string? MaQR { get; set; }
    public string TrangThaiVe { get; set; } = string.Empty;
    public DateTime NgayDat { get; set; }
    public DateTime? ThoiGianHetHan { get; set; }
    public DateTime? NgayHuy { get; set; }

    public List<BookingSeatItemDto> Seats { get; set; } = new();
    public List<BookingComboItemDto> Combos { get; set; } = new();
    public List<BookingPaymentItemDto> Payments { get; set; } = new();
}

public class BookingSeatItemDto
{
    public int MaChiTietVeGhe { get; set; }
    public int MaGheNgoi { get; set; }
    public string KyHieuGhe { get; set; } = string.Empty;
    public string TenLoaiGhe { get; set; } = string.Empty;
    public decimal GiaVeApDung { get; set; }
    public string TrangThaiGheVe { get; set; } = string.Empty;
}

public class BookingComboItemDto
{
    public int MaCombo { get; set; }
    public string TenCombo { get; set; } = string.Empty;
    public int SoLuong { get; set; }
    public decimal DonGiaApDung { get; set; }
    public decimal ThanhTien { get; set; }
}

public class BookingPaymentItemDto
{
    public int MaThanhToan { get; set; }
    public string PhuongThuc { get; set; } = string.Empty;
    public decimal SoTien { get; set; }
    public string? MaGiaoDichDoiTac { get; set; }
    public string LoaiGiaoDich { get; set; } = string.Empty;
    public string TrangThai { get; set; } = string.Empty;
    public DateTime ThoiGianGiaoDich { get; set; }
}

// ============================================================================
// 4. THANH TOAN MO PHONG (POST /api/bookings/{id}/payments/mock)
// ============================================================================

public class MockPaymentRequest
{
    /// <summary>MOMO | ZALOPAY | THE_NGAN_HANG</summary>
    [Required(ErrorMessage = "Vui lòng chọn phương thức thanh toán.")]
    [MaxLength(30)]
    public string PhuongThuc { get; set; } = "MOMO";

    /// <summary>true = giả lập thanh toán thành công, false = giả lập thất bại.</summary>
    public bool GiaLapThanhCong { get; set; } = true;

    /// <summary>Mã giao dịch đối tác (tùy chọn; hệ thống tự sinh nếu để trống).</summary>
    [MaxLength(100)]
    public string? MaGiaoDichDoiTac { get; set; }
}

public class MockPaymentResponseDto
{
    public int? MaThanhToan { get; set; }
    public int MaDonDatVe { get; set; }
    public string MaVeCode { get; set; } = string.Empty;
    public string PhuongThuc { get; set; } = string.Empty;
    public decimal SoTien { get; set; }
    public string? MaGiaoDichDoiTac { get; set; }
    public string TrangThaiThanhToan { get; set; } = string.Empty;
    public string TrangThaiVe { get; set; } = string.Empty;
    public string? MaQR { get; set; }
    public int DiemCinePointCongThem { get; set; }
    public string TenHangHienTai { get; set; } = string.Empty;
    public DateTime ThoiGianGiaoDich { get; set; }
}

// ============================================================================
// 5. ADMIN TRA CUU BOOKING (GET /api/admin/bookings)
// ============================================================================

public class AdminBookingListResponseDto
{
    public int Page { get; set; }
    public int PageSize { get; set; }
    public int TotalCount { get; set; }
    public AdminBookingSummaryDto Summary { get; set; } = new();
    public List<AdminBookingListItemDto> Items { get; set; } = new();
}

public class AdminBookingSummaryDto
{
    public int TotalBookings { get; set; }
    public int PendingPaymentCount { get; set; }
    public int PaidCount { get; set; }
    public int CancelledCount { get; set; }
    public decimal TotalPaidRevenue { get; set; }
}

public class AdminBookingListItemDto
{
    public int MaDonDatVe { get; set; }
    public string MaVeCode { get; set; } = string.Empty;
    public string TenNguoiDung { get; set; } = string.Empty;
    public string EmailNguoiDung { get; set; } = string.Empty;
    public string SoDienThoaiNguoiDung { get; set; } = string.Empty;

    public int MaSuatChieu { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string TenRap { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string TenDinhDang { get; set; } = string.Empty;
    public DateOnly NgayChieu { get; set; }
    public TimeOnly GioBatDau { get; set; }

    public List<string> SeatCodes { get; set; } = new();
    public int SoLuongGhe { get; set; }
    public decimal TongThanhToan { get; set; }
    public string TrangThaiVe { get; set; } = string.Empty;
    public string? PhuongThucThanhToanMoiNhat { get; set; }
    public string? TrangThaiThanhToanMoiNhat { get; set; }
    public DateTime NgayDat { get; set; }
    public DateTime? ThoiGianHetHan { get; set; }
    public DateTime? NgayHuy { get; set; }
}

public class CleanupExpiredResponseDto
{
    public DateTime ExecutedAt { get; set; }
    public string Note { get; set; } = string.Empty;
}
