using System.ComponentModel.DataAnnotations;

namespace CineNow.WebAdmin.Models;

// ============================================================================
// Wrapper chuẩn tương ứng ApiResponse<T> của CineNow.WebAPI
// ============================================================================

public class ApiEnvelope<T>
{
    public bool Success { get; set; }
    public string Message { get; set; } = string.Empty;
    public T? Data { get; set; }
    public object? Errors { get; set; }
}

public class ApiCallResult<T>
{
    public int StatusCode { get; init; }
    public bool IsSuccess => StatusCode is >= 200 and < 300 && Data is not null;
    public string Message { get; init; } = string.Empty;
    public T? Data { get; init; }
}

// ============================================================================
// DTO Auth (dùng tạm qua Session cho tới khi module Auth dùng chung của Hải merge)
// ============================================================================

public class AdminLoginInputModel
{
    [Required(ErrorMessage = "Vui lòng nhập tài khoản/email Admin.")]
    public string TaiKhoan { get; set; } = "admin@cinenow.vn";

    [Required(ErrorMessage = "Vui lòng nhập mật khẩu.")]
    [DataType(DataType.Password)]
    public string MatKhau { get; set; } = string.Empty;

    public string? ReturnUrl { get; set; }
}

public class AuthLoginDataDto
{
    public string AccessToken { get; set; } = string.Empty;
    public DateTime AccessTokenExpiresAtUtc { get; set; }
    public string RefreshToken { get; set; } = string.Empty;
    public AuthUserSummaryDto User { get; set; } = new();
}

public class AuthUserSummaryDto
{
    public int MaNguoiDung { get; set; }
    public string HoTen { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public string VaiTro { get; set; } = string.Empty;
}

// ============================================================================
// DTO Danh sách & Chi tiết Booking từ CineNow.WebAPI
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

public class CleanupExpiredResponseDto
{
    public DateTime ExecutedAt { get; set; }
    public string Note { get; set; } = string.Empty;
}

// ============================================================================
// DTO Suất chiếu & Sơ đồ ghế
// ============================================================================

public class ShowtimeOptionDto
{
    public int MaSuatChieu { get; set; }
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string TenRap { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string TenDinhDang { get; set; } = string.Empty;
    public DateOnly NgayChieu { get; set; }
    public TimeOnly GioBatDau { get; set; }
    public decimal GiaVeCoBan { get; set; }
    public string TrangThai { get; set; } = string.Empty;
}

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
    public string TrangThai { get; set; } = "AVAILABLE";
    public bool HeldByCurrentUser { get; set; }
    public DateTime? HoldExpiresAt { get; set; }
    public Guid? MaPhienGiu { get; set; }
}

public class ReleaseSeatHoldResponseDto
{
    public Guid MaPhienGiu { get; set; }
    public int ReleasedCount { get; set; }
}

// ============================================================================
// Page ViewModels cho Views/Bookings/*
// ============================================================================

public class AdminBookingIndexViewModel
{
    public bool IsAuthenticated { get; set; }
    public string? AdminDisplayName { get; set; }
    public string? AdminEmail { get; set; }
    public string? AdminRole { get; set; }

    public string? Status { get; set; }
    public int? ShowtimeId { get; set; }
    public string? Keyword { get; set; }
    public DateOnly? FromDate { get; set; }
    public DateOnly? ToDate { get; set; }
    public int Page { get; set; } = 1;
    public int PageSize { get; set; } = 20;

    public int? ErrorStatusCode { get; set; }
    public string? ErrorMessage { get; set; }
    public string? SuccessMessage { get; set; }

    public AdminBookingListResponseDto? Data { get; set; }
    public List<ShowtimeOptionDto> ShowtimeOptions { get; set; } = new();

    public int TotalPages => Data is null || Data.PageSize <= 0
        ? 1
        : Math.Max(1, (int)Math.Ceiling((double)Data.TotalCount / Data.PageSize));
}

public class AdminBookingDetailViewModel
{
    public bool IsAuthenticated { get; set; }
    public string? AdminDisplayName { get; set; }
    public string? AdminRole { get; set; }
    public int BookingId { get; set; }
    public int? ErrorStatusCode { get; set; }
    public string? ErrorMessage { get; set; }
    public BookingDetailDto? Booking { get; set; }
}

public class AdminSeatMapViewModel
{
    public bool IsAuthenticated { get; set; }
    public string? AdminDisplayName { get; set; }
    public string? AdminRole { get; set; }
    public int? SelectedShowtimeId { get; set; }
    public List<ShowtimeOptionDto> Showtimes { get; set; } = new();
    public ShowtimeSeatMapDto? SeatMap { get; set; }
    public int? ErrorStatusCode { get; set; }
    public string? ErrorMessage { get; set; }
    public string? SuccessMessage { get; set; }
}
