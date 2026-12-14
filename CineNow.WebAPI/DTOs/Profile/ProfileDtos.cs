using System.ComponentModel.DataAnnotations;

namespace CineNow.WebAPI.DTOs.Profile;

public class FavoriteGenreDto
{
    public int MaTheLoai { get; set; }
    public string MaCodeTheLoai { get; set; } = string.Empty;
    public string TenTheLoai { get; set; } = string.Empty;
}

public class ProfileResponseDto
{
    public int MaNguoiDung { get; set; }
    public string MaDinhDanh { get; set; } = string.Empty;
    public string HoTen { get; set; } = string.Empty;
    public string SoDienThoai { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public string? TenTaiKhoan { get; set; }
    public string? AnhDaiDien { get; set; }
    public DateOnly? NgaySinh { get; set; }
    public string? Mssv { get; set; }
    public string? TieuSu { get; set; }
    public string VaiTro { get; set; } = string.Empty;
    public int DiemCinePoint { get; set; }
    public decimal TongChiTieu { get; set; }
    public string TenHang { get; set; } = "Standard";
    public decimal TyLeGiamGia { get; set; }
    public int TongVeDaDat { get; set; }
    public List<FavoriteGenreDto> SoThichTheLoais { get; set; } = new();
}

public class UpdateProfileRequest
{
    [Required(ErrorMessage = "Họ và tên không được để trống.")]
    [MaxLength(100)]
    public string HoTen { get; set; } = string.Empty;

    [Required(ErrorMessage = "Số điện thoại không được để trống.")]
    [MaxLength(15)]
    public string SoDienThoai { get; set; } = string.Empty;

    [MaxLength(500)]
    public string? AnhDaiDien { get; set; }

    public DateOnly? NgaySinh { get; set; }

    [MaxLength(300)]
    public string? TieuSu { get; set; }

    /// <summary>Danh sách mã thể loại yêu thích (tối đa 5 thể loại). Null nếu không cập nhật thể loại.</summary>
    public List<int>? TheLoaiIds { get; set; }
}

public class ChangePasswordRequest
{
    [Required(ErrorMessage = "Vui lòng nhập mật khẩu hiện tại.")]
    public string MatKhauHienTai { get; set; } = string.Empty;

    [Required(ErrorMessage = "Vui lòng nhập mật khẩu mới.")]
    [MinLength(8, ErrorMessage = "Mật khẩu mới phải có ít nhất 8 ký tự.")]
    [MaxLength(100)]
    public string MatKhauMoi { get; set; } = string.Empty;

    [Required(ErrorMessage = "Vui lòng xác nhận mật khẩu mới.")]
    public string XacNhanMatKhauMoi { get; set; } = string.Empty;
}