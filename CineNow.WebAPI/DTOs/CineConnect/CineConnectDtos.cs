using System.ComponentModel.DataAnnotations;

namespace CineNow.WebAPI.DTOs.CineConnect;

public class CineConnectUserDto
{
    public int MaNguoiDung { get; set; }
    public string HoTen { get; set; } = string.Empty;
    public string? TenTaiKhoan { get; set; }
    public string? AnhDaiDien { get; set; }
    public string? TieuSu { get; set; }
    public string TenHang { get; set; } = string.Empty;
    public List<string> TheLoaiYeuThich { get; set; } = new();
    public List<string> PhimMuonXem { get; set; } = new();
    public int MatchPercent { get; set; }

    /// <summary>NOT_CONNECTED | REQUEST_SENT | REQUEST_RECEIVED | FRIEND</summary>
    public string ConnectionStatus { get; set; } = "NOT_CONNECTED";
    public int? MaKetNoi { get; set; }
}

public class FriendRequestItemDto
{
    public int MaKetNoi { get; set; }
    public int MaNguoiDung { get; set; }
    public string HoTen { get; set; } = string.Empty;
    public string? TenTaiKhoan { get; set; }
    public string? AnhDaiDien { get; set; }
    public string? TieuSu { get; set; }
    public string TrangThai { get; set; } = string.Empty;

    /// <summary>INCOMING | OUTGOING</summary>
    public string Direction { get; set; } = string.Empty;
    public DateTime NgayTao { get; set; }
}

public class FriendRequestsOverviewDto
{
    public List<FriendRequestItemDto> Incoming { get; set; } = new();
    public List<FriendRequestItemDto> Outgoing { get; set; } = new();
}

public class SendFriendRequestDto
{
    [Range(1, int.MaxValue, ErrorMessage = "Mã người dùng nhận lời mời không hợp lệ.")]
    public int TargetUserId { get; set; }
}

public class FriendConnectionResponseDto
{
    public int MaKetNoi { get; set; }
    public int MaNguoiDungGui { get; set; }
    public int MaNguoiDungNhan { get; set; }
    public string TrangThai { get; set; } = string.Empty;
    public DateTime NgayTao { get; set; }
    public DateTime? NgayCapNhat { get; set; }
}

public class SendTextMessageRequestDto
{
    [Required(ErrorMessage = "Nội dung tin nhắn không được để trống.")]
    [MaxLength(1000, ErrorMessage = "Tin nhắn tối đa 1000 ký tự.")]
    public string NoiDung { get; set; } = string.Empty;
}

public class SendMovieInviteRequestDto
{
    [Range(1, int.MaxValue, ErrorMessage = "Mã người nhận lời mời không hợp lệ.")]
    public int RecipientUserId { get; set; }

    [Range(1, int.MaxValue, ErrorMessage = "Mã phim không hợp lệ.")]
    public int MaPhim { get; set; }

    public DateTime? ThoiGianMoiChieu { get; set; }

    [MaxLength(1000, ErrorMessage = "Lời nhắn tối đa 1000 ký tự.")]
    public string? NoiDung { get; set; }
}

public class RespondMovieInviteRequestDto
{
    /// <summary>true = chấp nhận (DA_CHAP_NHAN), false = từ chối (DA_TU_CHOI)</summary>
    public bool ChapNhan { get; set; }
}

public class ChatMessageItemDto
{
    public long MaTinNhan { get; set; }
    public int MaNguoiDungGui { get; set; }
    public string TenNguoiGui { get; set; } = string.Empty;
    public int MaNguoiDungNhan { get; set; }
    public string TenNguoiNhan { get; set; } = string.Empty;
    public string LoaiTinNhan { get; set; } = "VAN_BAN";
    public string NoiDung { get; set; } = string.Empty;
    public int? MaPhim { get; set; }
    public string? TenPhim { get; set; }
    public string? DuongDanPoster { get; set; }
    public DateTime? ThoiGianMoiChieu { get; set; }
    public string? TrangThaiLoiMoi { get; set; }
    public bool DaDoc { get; set; }
    public DateTime? ThoiGianDoc { get; set; }
    public DateTime ThoiGianGui { get; set; }
    public bool IsMe { get; set; }
}

public class WatchlistItemDto
{
    public int MaPhim { get; set; }
    public string TenPhim { get; set; } = string.Empty;
    public string? DuongDanPoster { get; set; }
    public string PhanLoaiTuoi { get; set; } = string.Empty;
    public decimal DiemDanhGiaTB { get; set; }
    public DateTime NgayThem { get; set; }
}
