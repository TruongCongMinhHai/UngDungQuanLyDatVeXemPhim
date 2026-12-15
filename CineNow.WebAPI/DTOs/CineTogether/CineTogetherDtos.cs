using System.ComponentModel.DataAnnotations;

namespace CineNow.WebAPI.DTOs.CineTogether;

public class RoomOverviewItemDto
{
    public int MaPhongXemChung { get; set; }
    public string MaPinPhong { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string TenRap { get; set; } = string.Empty;
    public DateTime ThoiGianDuKien { get; set; }
    public int SoThanhVienHienTai { get; set; }
    public int SoThanhVienToiDa { get; set; }
    public bool TuDongChiaTien { get; set; }
    public string TrangThaiPhong { get; set; } = string.Empty;
    public string? PhimDanDauHoacDaChot { get; set; }
    public string? DuongDanPoster { get; set; }
    public bool LaTruongPhong { get; set; }
    public bool DangThamGia { get; set; }
    public bool ConHoatDong { get; set; }
}

public class RoomInvitationDto
{
    public long MaLoiMoi { get; set; }
    public int MaPhongXemChung { get; set; }
    public string MaPhong { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string TenRap { get; set; } = string.Empty;
    public int MaNguoiMoi { get; set; }
    public string TenNguoiMoi { get; set; } = string.Empty;
    public string TrangThaiLoiMoi { get; set; } = "PENDING";
    public string TrangThaiHienThi { get; set; } = "Đang chờ";
    public string TrangThaiPhong { get; set; } = "DANG_BINH_CHON";
    public DateTime NgayTao { get; set; }
}

public class InvitableFriendDto
{
    public int MaNguoiDung { get; set; }
    public string HoTen { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public string? AnhDaiDien { get; set; }
    public bool DaLaThanhVien { get; set; }
    public bool DaGuiLoiMoiDangCho { get; set; }
}

public class PendingInviteSummaryDto
{
    public long MaLoiMoi { get; set; }
    public int MaNguoiDung { get; set; }
    public string HoTen { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public DateTime NgayGui { get; set; }
}

public class SendRoomInvitationRequest
{
    [Range(1, int.MaxValue, ErrorMessage = "Vui lòng chọn bạn bè hợp lệ để mời.")]
    public int MaNguoiDungNhan { get; set; }
}

public class SendBatchRoomInvitationsRequest
{
    [Required]
    [MinLength(1, ErrorMessage = "Vui lòng chọn ít nhất một bạn bè để mời.")]
    public List<int> MaNguoiDungNhans { get; set; } = new();
}

public class BatchInviteResultDto
{
    public int SoLoiMoiDaGui { get; set; }
    public List<string> DanhSachDaGui { get; set; } = new();
    public List<string> DanhSachBoQua { get; set; } = new();
}

public class AddRoomMovieRequest
{
    [Range(1, int.MaxValue)]
    public int MaPhim { get; set; }
}

public class FinalizeRoomRequest
{
    public int? MaPhimChot { get; set; }
}

public class CineTogetherOverviewDto
{
    public List<RoomOverviewItemDto> PhongDangBinhChon { get; set; } = new();
    public List<RoomOverviewItemDto> BuoiXemGanDay { get; set; } = new();
    public List<RoomInvitationDto> LoiMoiThamGia { get; set; } = new();
    public List<RoomOverviewItemDto> LichSuPhong { get; set; } = new();
}

public class CreateRoomRequest
{
    [Required(ErrorMessage = "Vui lòng nhập tên phòng xem phim.")]
    [MaxLength(120)]
    public string TenPhong { get; set; } = string.Empty;

    public int? MaRapChieu { get; set; }

    public DateTime? ThoiGianDuKien { get; set; }

    [Range(2, 50, ErrorMessage = "Số lượng thành viên tối đa phải từ 2 trở lên.")]
    public int SoThanhVienToiDa { get; set; } = 4;

    public bool TuDongChiaTien { get; set; } = true;

    public List<int>? PhimDeCuIds { get; set; }
}

public class JoinRoomRequest
{
    [Required(ErrorMessage = "Vui lòng nhập mã phòng.")]
    [MaxLength(15)]
    public string MaPinPhong { get; set; } = string.Empty;
}

public class VoteMovieRequest
{
    [Required]
    public int MaPhim { get; set; }
}

public class SendRoomMessageRequest
{
    [Required(ErrorMessage = "Nội dung tin nhắn không được để trống.")]
    [MaxLength(1000)]
    public string NoiDung { get; set; } = string.Empty;
}

public class NominatedMovieVoteDto
{
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string PhanLoaiTuoi { get; set; } = string.Empty;
    public int ThoiLuongPhut { get; set; }
    public decimal DiemDanhGiaTB { get; set; }
    public string? DuongDanPoster { get; set; }
    public int SoPhieu { get; set; }
    public int TyLePhanTram { get; set; }
    public bool LaPhimDanDau { get; set; }
    public bool ToiDaChon { get; set; }
    public List<string> NguoiDaChon { get; set; } = new();
}

public class RoomDetailDto
{
    public int MaPhongXemChung { get; set; }
    public string MaPinPhong { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public int MaTruongPhong { get; set; }
    public string TenTruongPhong { get; set; } = string.Empty;
    public bool LaTruongPhong { get; set; }
    public string TenRap { get; set; } = string.Empty;
    public string? DiaChiRap { get; set; }
    public DateTime ThoiGianDuKien { get; set; }
    public int SoThanhVienHienTai { get; set; }
    public int SoThanhVienToiDa { get; set; }
    public int SoLoiMoiDangCho { get; set; }
    public bool TuDongChiaTien { get; set; }
    public string TrangThaiPhong { get; set; } = string.Empty;
    public int? MaPhimChot { get; set; }
    public int? MaPhimToiDaBau { get; set; }
    public int TongSoPhieuDaBau { get; set; }
    public bool DangHoaPhieu { get; set; }
    public List<int> CacPhimHoaPhieuIds { get; set; } = new();
    public List<NominatedMovieVoteDto> DanhSachPhimDeCu { get; set; } = new();
}

public class RoomMemberItemDto
{
    public int MaNguoiDung { get; set; }
    public string HoTen { get; set; } = string.Empty;
    public string? AnhDaiDien { get; set; }
    public string VaiTroTrongPhong { get; set; } = string.Empty;
    public DateTime ThoiGianThamGia { get; set; }
    public int? MaPhimDaBau { get; set; }
    public string? TenPhimDaBau { get; set; }
}

public class RoomMembersResponseDto
{
    public int MaPhongXemChung { get; set; }
    public string MaPinPhong { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string TrangThaiPhong { get; set; } = string.Empty;
    public bool LaTruongPhong { get; set; }
    public int SoThanhVienHienTai { get; set; }
    public int SoThanhVienToiDa { get; set; }
    public int SoChoConTrong { get; set; }
    public int SoLoiMoiDangCho { get; set; }
    public List<RoomMemberItemDto> ThanhVien { get; set; } = new();
    public List<PendingInviteSummaryDto> LoiMoiDangCho { get; set; } = new();
}

public class SplitBillItemDto
{
    public int MaNguoiDung { get; set; }
    public string HoTen { get; set; } = string.Empty;
    public decimal SoTienPhaiTra { get; set; }
    public string? PhuongThucVi { get; set; }
    public string TrangThaiTra { get; set; } = string.Empty;
}

public class RoomResultDto
{
    public int MaPhongXemChung { get; set; }
    public string MaPinPhong { get; set; } = string.Empty;
    public string TenPhong { get; set; } = string.Empty;
    public string TrangThaiPhong { get; set; } = string.Empty;
    public string TenRap { get; set; } = string.Empty;
    public DateTime ThoiGianDuKien { get; set; }
    public bool TuDongChiaTien { get; set; }
    public int SoThanhVienHienTai { get; set; }
    public int? MaPhimChot { get; set; }
    public string? TenPhimChot { get; set; }
    public string? PhanLoaiTuoi { get; set; }
    public int? ThoiLuongPhut { get; set; }
    public decimal? DiemDanhGiaTB { get; set; }
    public string? DuongDanPoster { get; set; }
    public int SoPhieuPhimThang { get; set; }
    public int TongSoPhieu { get; set; }
    public int TyLeDongThuan { get; set; }
    public int? MaDonDatVe { get; set; }
    public List<SplitBillItemDto> DanhSachChiaTien { get; set; } = new();
}

public class RoomMessageDto
{
    public long MaTinNhanPhong { get; set; }
    public int MaNguoiDung { get; set; }
    public string HoTen { get; set; } = string.Empty;
    public string? AnhDaiDien { get; set; }
    public string VaiTroTrongPhong { get; set; } = string.Empty;
    public string NoiDung { get; set; } = string.Empty;
    public DateTime ThoiGianGui { get; set; }
    public bool LaCuaToi { get; set; }
}

public class FinalizeSpResultDto
{
    public int MaPhongXemChung { get; set; }
    public int MaPhimChot { get; set; }
}