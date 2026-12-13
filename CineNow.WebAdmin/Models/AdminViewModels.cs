using System.ComponentModel.DataAnnotations;

namespace CineNow.WebAdmin.Models;

public class ErrorViewModel
{
    public string? RequestId { get; set; }
    public bool ShowRequestId => !string.IsNullOrEmpty(RequestId);
}

public class ApiHealthViewModel
{
    public string ApiBaseUrl { get; set; } = string.Empty;
    public bool IsApiReachable { get; set; }
    public bool IsDatabaseConnected { get; set; }
    public string StatusMessage { get; set; } = string.Empty;
}

public class ApiEnvelope<T>
{
    public bool Success { get; set; }
    public string Message { get; set; } = string.Empty;
    public T? Data { get; set; }
}

public class AdminLoginViewModel
{
    [Required(ErrorMessage = "Vui lòng nhập email hoặc tài khoản Admin.")]
    public string TaiKhoan { get; set; } = string.Empty;

    [Required(ErrorMessage = "Vui lòng nhập mật khẩu.")]
    public string MatKhau { get; set; } = string.Empty;

    public string? ErrorMessage { get; set; }
}

public class LoginUserApiDto
{
    public int MaNguoiDung { get; set; }
    public string HoTen { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public string VaiTro { get; set; } = string.Empty;
}

public class LoginResponseApiDto
{
    public string AccessToken { get; set; } = string.Empty;
    public string RefreshToken { get; set; } = string.Empty;
    public LoginUserApiDto User { get; set; } = new();
}

public class AdminDashboardDto
{
    public int TongNguoiDung { get; set; }
    public int NguoiDungHoatDong { get; set; }
    public int TongVe { get; set; }
    public int VeSapXem { get; set; }
    public decimal TongDoanhThu { get; set; }
    public int TongThongBao { get; set; }
    public int ThongBaoChuaDoc { get; set; }
    public int TongPhongCineTogether { get; set; }
    public int PhongDangBinhChon { get; set; }
    public int PhimDangChieu { get; set; }
}

public class AdminDashboardViewModel
{
    public ApiHealthViewModel Health { get; set; } = new();
    public AdminDashboardDto? Stats { get; set; }
    public string? ErrorMessage { get; set; }
}

public class AdminUserListItemDto
{
    public int MaNguoiDung { get; set; }
    public string MaDinhDanh { get; set; } = string.Empty;
    public string HoTen { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public string SoDienThoai { get; set; } = string.Empty;
    public string? Mssv { get; set; }
    public string VaiTro { get; set; } = string.Empty;
    public string TenHang { get; set; } = string.Empty;
    public int DiemCinePoint { get; set; }
    public decimal TongChiTieu { get; set; }
    public bool TrangThaiHoatDong { get; set; }
    public DateTime NgayTao { get; set; }
}

public class AdminUserDetailDto
{
    public int MaNguoiDung { get; set; }
    public string MaDinhDanh { get; set; } = string.Empty;
    public string HoTen { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public string SoDienThoai { get; set; } = string.Empty;
    public string? TenTaiKhoan { get; set; }
    public string? Mssv { get; set; }
    public DateOnly? NgaySinh { get; set; }
    public string? TieuSu { get; set; }
    public string VaiTro { get; set; } = string.Empty;
    public string TenHang { get; set; } = string.Empty;
    public decimal TyLeGiamGia { get; set; }
    public int DiemCinePoint { get; set; }
    public decimal TongChiTieu { get; set; }
    public bool DaXacMinhEmail { get; set; }
    public bool TrangThaiHoatDong { get; set; }
    public DateTime NgayTao { get; set; }
    public int TongVeDaDat { get; set; }
    public int TongPhongThamGia { get; set; }
    public int ThongBaoChuaDoc { get; set; }
    public List<string> SoThichTheLoais { get; set; } = new();
}

public class AdminTicketListItemDto
{
    public int MaDonDatVe { get; set; }
    public string MaVeCode { get; set; } = string.Empty;
    public string TrangThaiVe { get; set; } = string.Empty;
    public string HoTenKhach { get; set; } = string.Empty;
    public string EmailKhach { get; set; } = string.Empty;
    public string TenPhim { get; set; } = string.Empty;
    public string TenRap { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public DateOnly NgayChieu { get; set; }
    public TimeOnly GioBatDau { get; set; }
    public List<string> DanhSachGhe { get; set; } = new();
    public decimal TongThanhToan { get; set; }
    public string? PhuongThucThanhToan { get; set; }
    public bool IsGroupTicket { get; set; }
    public string? TenPhongXemChung { get; set; }
    public DateTime NgayDat { get; set; }
}

public class AdminTicketSeatDto
{
    public string KyHieuGhe { get; set; } = string.Empty;
    public string TenLoaiGhe { get; set; } = string.Empty;
    public decimal GiaVeApDung { get; set; }
    public string TrangThaiGheVe { get; set; } = string.Empty;
}

public class AdminTicketComboDto
{
    public string TenCombo { get; set; } = string.Empty;
    public int SoLuong { get; set; }
    public decimal DonGiaApDung { get; set; }
}

public class AdminTicketPaymentDto
{
    public string PhuongThuc { get; set; } = string.Empty;
    public decimal SoTien { get; set; }
    public string LoaiGiaoDich { get; set; } = string.Empty;
    public string TrangThai { get; set; } = string.Empty;
    public DateTime ThoiGianGiaoDich { get; set; }
}

public class AdminTicketDetailDto
{
    public int MaDonDatVe { get; set; }
    public string MaVeCode { get; set; } = string.Empty;
    public string? MaQR { get; set; }
    public string TrangThaiVe { get; set; } = string.Empty;
    public DateTime NgayDat { get; set; }
    public DateTime? NgayHuy { get; set; }
    public int MaNguoiDung { get; set; }
    public string HoTenKhach { get; set; } = string.Empty;
    public string EmailKhach { get; set; } = string.Empty;
    public string SoDienThoaiKhach { get; set; } = string.Empty;
    public string TenPhim { get; set; } = string.Empty;
    public string PhanLoaiTuoi { get; set; } = string.Empty;
    public int ThoiLuongPhut { get; set; }
    public string TenRap { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string TenDinhDang { get; set; } = string.Empty;
    public DateOnly NgayChieu { get; set; }
    public TimeOnly GioBatDau { get; set; }
    public decimal TongTienGoc { get; set; }
    public decimal TienGiamHang { get; set; }
    public decimal TienGiamVoucher { get; set; }
    public string? MaVoucher { get; set; }
    public decimal TongThanhToan { get; set; }
    public bool IsGroupTicket { get; set; }
    public int? MaPhongXemChung { get; set; }
    public string? TenPhongXemChung { get; set; }
    public string? MaPinPhong { get; set; }
    public List<AdminTicketSeatDto> DanhSachGhe { get; set; } = new();
    public List<AdminTicketComboDto> DanhSachCombo { get; set; } = new();
    public List<AdminTicketPaymentDto> LichSuThanhToan { get; set; } = new();
}

public class AdminNotificationItemDto
{
    public long MaThongBao { get; set; }
    public int MaNguoiDung { get; set; }
    public string TenNguoiNhan { get; set; } = string.Empty;
    public string EmailNguoiNhan { get; set; } = string.Empty;
    public string TieuDe { get; set; } = string.Empty;
    public string NoiDung { get; set; } = string.Empty;
    public string LoaiThongBao { get; set; } = string.Empty;
    public string? DuLieuLienKet { get; set; }
    public bool DaDoc { get; set; }
    public DateTime NgayTao { get; set; }
}

public class CreateAdminNotificationForm
{
    public int? MaNguoiDung { get; set; }

    [Required(ErrorMessage = "Vui lòng nhập tiêu đề thông báo.")]
    public string TieuDe { get; set; } = string.Empty;

    [Required(ErrorMessage = "Vui lòng nhập nội dung thông báo.")]
    public string NoiDung { get; set; } = string.Empty;

    public string LoaiThongBao { get; set; } = "HE_THONG";
    public string? DuLieuLienKet { get; set; }
}

public class AdminRoomListItemDto
{
    public int MaPhongXemChung { get; set; }
    public string MaPinPhong { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string TenTruongPhong { get; set; } = string.Empty;
    public string TenRap { get; set; } = string.Empty;
    public DateTime ThoiGianDuKien { get; set; }
    public int SoThanhVienHienTai { get; set; }
    public int SoThanhVienToiDa { get; set; }
    public bool TuDongChiaTien { get; set; }
    public string TrangThaiPhong { get; set; } = string.Empty;
    public string? TenPhimChot { get; set; }
    public DateTime NgayTao { get; set; }
}

public class AdminRoomMovieVoteDto
{
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public int SoPhieu { get; set; }
    public bool LaPhimChot { get; set; }
}

public class AdminRoomMemberDto
{
    public int MaNguoiDung { get; set; }
    public string HoTen { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public string VaiTroTrongPhong { get; set; } = string.Empty;
    public string TrangThaiThanhVien { get; set; } = string.Empty;
    public string? TenPhimDaBau { get; set; }
    public DateTime ThoiGianThamGia { get; set; }
}

public class AdminRoomMessageDto
{
    public long MaTinNhanPhong { get; set; }
    public string HoTenNguoiGui { get; set; } = string.Empty;
    public string NoiDung { get; set; } = string.Empty;
    public DateTime ThoiGianGui { get; set; }
}

public class AdminRoomSplitDto
{
    public string HoTen { get; set; } = string.Empty;
    public decimal SoTienPhaiTra { get; set; }
    public string? PhuongThucVi { get; set; }
    public string TrangThaiTra { get; set; } = string.Empty;
}

public class AdminRoomDetailDto
{
    public int MaPhongXemChung { get; set; }
    public string MaPinPhong { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string TenTruongPhong { get; set; } = string.Empty;
    public string TenRap { get; set; } = string.Empty;
    public DateTime ThoiGianDuKien { get; set; }
    public int SoThanhVienToiDa { get; set; }
    public bool TuDongChiaTien { get; set; }
    public string TrangThaiPhong { get; set; } = string.Empty;
    public string? TenPhimChot { get; set; }
    public DateTime NgayTao { get; set; }
    public List<AdminRoomMovieVoteDto> PhimDeCu { get; set; } = new();
    public List<AdminRoomMemberDto> ThanhVien { get; set; } = new();
    public List<AdminRoomMessageDto> TinNhan { get; set; } = new();
    public List<AdminRoomSplitDto> ChiaTienNhom { get; set; } = new();
}