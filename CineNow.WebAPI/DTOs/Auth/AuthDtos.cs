using System.ComponentModel.DataAnnotations;

namespace CineNow.WebAPI.DTOs.Auth;

public class RegisterRequest
{
    [Required, MaxLength(100)]
    public string HoTen { get; set; } = string.Empty;

    [Required, MaxLength(15)]
    public string SoDienThoai { get; set; } = string.Empty;

    [Required, EmailAddress, MaxLength(150)]
    public string Email { get; set; } = string.Empty;

    [Required, MinLength(6), MaxLength(100)]
    public string MatKhau { get; set; } = string.Empty;

    [MaxLength(50)]
    public string? TenTaiKhoan { get; set; }

    [MaxLength(100)]
    public string? TenThietBi { get; set; }
}

public class LoginRequest
{
    /// <summary>Email, số điện thoại hoặc tên tài khoản.</summary>
    [Required]
    public string TaiKhoan { get; set; } = string.Empty;

    [Required]
    public string MatKhau { get; set; } = string.Empty;

    [MaxLength(100)]
    public string? TenThietBi { get; set; }

    [MaxLength(500)]
    public string? FcmToken { get; set; }
}

public class RefreshTokenRequest
{
    [Required]
    public string RefreshToken { get; set; } = string.Empty;
}

public class LogoutRequest
{
    public string? RefreshToken { get; set; }
}

public class ForgotPasswordRequest
{
    [Required]
    public string TaiKhoan { get; set; } = string.Empty;

    [MaxLength(30)]
    public string MucDich { get; set; } = "RESET_PASSWORD";
}

public class OtpSendResponseDto
{
    public string MaskedTarget { get; set; } = string.Empty;
    public int ExpiresInSeconds { get; set; }
    public string? DevOtpCode { get; set; }
}

public class VerifyOtpRequest
{
    [Required]
    public string TaiKhoan { get; set; } = string.Empty;

    [Required, RegularExpression(@"^\d{6}$", ErrorMessage = "Mã xác minh phải gồm đúng 6 chữ số.")]
    public string MaCode { get; set; } = string.Empty;

    [MaxLength(30)]
    public string MucDich { get; set; } = "RESET_PASSWORD";
}

public class VerifyOtpResponseDto
{
    public bool Verified { get; set; }
    public string MucDich { get; set; } = string.Empty;
}

public class ResetPasswordRequest
{
    [Required]
    public string TaiKhoan { get; set; } = string.Empty;

    [Required, RegularExpression(@"^\d{6}$", ErrorMessage = "Mã xác minh phải gồm đúng 6 chữ số.")]
    public string MaCode { get; set; } = string.Empty;

    [Required, MinLength(8), MaxLength(100)]
    public string MatKhauMoi { get; set; } = string.Empty;
}

public class AuthResponse
{
    public string AccessToken { get; set; } = string.Empty;
    public DateTime AccessTokenExpiresAtUtc { get; set; }
    public string RefreshToken { get; set; } = string.Empty;
    public long MaPhien { get; set; }
    public UserSummaryDto User { get; set; } = null!;
}

public class UserSummaryDto
{
    public int MaNguoiDung { get; set; }
    public string MaDinhDanh { get; set; } = string.Empty;
    public string HoTen { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public string SoDienThoai { get; set; } = string.Empty;
    public string VaiTro { get; set; } = string.Empty;
    public string? AnhDaiDien { get; set; }
    public int DiemCinePoint { get; set; }
    public string TenHang { get; set; } = string.Empty;
}

public class SessionDto
{
    public long MaPhien { get; set; }
    public string? TenThietBi { get; set; }
    public DateTime NgayTao { get; set; }
    public DateTime ThoiGianHetHan { get; set; }
    public bool DaThuHoi { get; set; }
}
