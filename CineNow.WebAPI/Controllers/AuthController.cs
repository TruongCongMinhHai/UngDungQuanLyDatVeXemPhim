using System.Security.Claims;
using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.Auth;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.Models;
using CineNow.WebAPI.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Controllers;

[ApiController]
[Route("api/[controller]")]
public class AuthController : ControllerBase
{
    private const int OtpExpiryMinutes = 5;
    private const int MaxOtpFailedAttempts = 5;

    private readonly CineNowDbContext _db;
    private readonly PasswordHasherService _passwordHasher;
    private readonly JwtTokenService _jwtService;
    private readonly IHostEnvironment _environment;

    public AuthController(
        CineNowDbContext db,
        PasswordHasherService passwordHasher,
        JwtTokenService jwtService,
        IHostEnvironment environment)
    {
        _db = db;
        _passwordHasher = passwordHasher;
        _jwtService = jwtService;
        _environment = environment;
    }

    [HttpPost("register")]
    public async Task<ActionResult<ApiResponse<AuthResponse>>> Register(
        [FromBody] RegisterRequest request,
        CancellationToken cancellationToken)
    {
        var normalizedEmail = request.Email.Trim().ToLowerInvariant();
        var normalizedPhone = request.SoDienThoai.Trim();
        var normalizedUsername = string.IsNullOrWhiteSpace(request.TenTaiKhoan)
            ? null
            : request.TenTaiKhoan.Trim();

        var exists = await _db.NguoiDungs.AnyAsync(u =>
            u.Email == normalizedEmail
            || u.SoDienThoai == normalizedPhone
            || (normalizedUsername != null && u.TenTaiKhoan == normalizedUsername),
            cancellationToken);

        if (exists)
        {
            return Conflict(ApiResponse<AuthResponse>.Fail("Email, số điện thoại hoặc tên tài khoản đã tồn tại."));
        }

        var defaultRank = await _db.HangThanhViens
            .OrderBy(h => h.DiemToiThieu)
            .FirstOrDefaultAsync(cancellationToken);

        if (defaultRank is null)
        {
            return StatusCode(StatusCodes.Status500InternalServerError,
                ApiResponse<AuthResponse>.Fail("Chưa có dữ liệu HangThanhVien. Vui lòng chạy script Database/dtb_CineNow.sql."));
        }

        var user = new NguoiDung
        {
            MaDinhDanh = $"CN{DateTimeOffset.UtcNow.ToUnixTimeMilliseconds().ToString()[^8..]}{Random.Shared.Next(10, 99)}",
            HoTen = request.HoTen.Trim(),
            SoDienThoai = normalizedPhone,
            Email = normalizedEmail,
            TenTaiKhoan = normalizedUsername,
            VaiTro = "CUSTOMER",
            MaHangNo = defaultRank.MaHang,
            DaXacMinhEmail = false,
            TrangThaiHoatDong = true,
            NgayTao = DateTime.Now
        };

        user.MatKhauHash = _passwordHasher.HashPassword(user, request.MatKhau);

        _db.NguoiDungs.Add(user);
        await _db.SaveChangesAsync(cancellationToken);

        user.HangThanhVien = defaultRank;
        var response = await CreateSessionAndResponseAsync(user, request.TenThietBi, null, cancellationToken);

        return Ok(ApiResponse<AuthResponse>.Ok(response, "Đăng ký tài khoản thành công."));
    }

    [HttpPost("login")]
    public async Task<ActionResult<ApiResponse<AuthResponse>>> Login(
        [FromBody] LoginRequest request,
        CancellationToken cancellationToken)
    {
        var user = await FindUserByIdentifierAsync(request.TaiKhoan, includeRank: true, cancellationToken);

        if (user is null || !_passwordHasher.VerifyPassword(user, user.MatKhauHash, request.MatKhau))
        {
            return Unauthorized(ApiResponse<AuthResponse>.Fail("Tài khoản hoặc mật khẩu không đúng."));
        }

        if (!user.TrangThaiHoatDong)
        {
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<AuthResponse>.Fail("Tài khoản đã bị khóa."));
        }

        var response = await CreateSessionAndResponseAsync(user, request.TenThietBi, request.FcmToken, cancellationToken);
        return Ok(ApiResponse<AuthResponse>.Ok(response, "Đăng nhập thành công."));
    }

    [HttpPost("forgot-password")]
    public async Task<ActionResult<ApiResponse<OtpSendResponseDto>>> ForgotPassword(
        [FromBody] ForgotPasswordRequest request,
        CancellationToken cancellationToken)
    {
        var purpose = NormalizeOtpPurpose(request.MucDich);
        if (purpose is null)
        {
            return BadRequest(ApiResponse<OtpSendResponseDto>.Fail("Mục đích OTP không hợp lệ."));
        }

        var user = await FindUserByIdentifierAsync(request.TaiKhoan, includeRank: false, cancellationToken);
        if (user is null)
        {
            return NotFound(ApiResponse<OtpSendResponseDto>.Fail("Không tìm thấy tài khoản với email hoặc số điện thoại này."));
        }

        var activeOtps = await _db.MaXacMinhOTPs
            .Where(o => o.MaNguoiDungNo == user.MaNguoiDung && o.MucDich == purpose && !o.DaSuDung)
            .ToListAsync(cancellationToken);

        foreach (var oldOtp in activeOtps)
        {
            oldOtp.DaSuDung = true;
        }

        var code = Random.Shared.Next(100000, 1000000).ToString();
        var now = DateTime.Now;

        _db.MaXacMinhOTPs.Add(new MaXacMinhOTP
        {
            MaNguoiDungNo = user.MaNguoiDung,
            MaCode = code,
            MucDich = purpose,
            SoLanThuSai = 0,
            NgayTao = now,
            ThoiGianHetHan = now.AddMinutes(OtpExpiryMinutes),
            DaSuDung = false
        });

        await _db.SaveChangesAsync(cancellationToken);

        return Ok(ApiResponse<OtpSendResponseDto>.Ok(new OtpSendResponseDto
        {
            MaskedTarget = MaskIdentifier(request.TaiKhoan.Trim()),
            ExpiresInSeconds = OtpExpiryMinutes * 60,
            DevOtpCode = _environment.IsDevelopment() ? code : null
        }, "Đã tạo mã xác minh 6 chữ số."));
    }

    [HttpPost("verify-otp")]
    public async Task<ActionResult<ApiResponse<VerifyOtpResponseDto>>> VerifyOtp(
        [FromBody] VerifyOtpRequest request,
        CancellationToken cancellationToken)
    {
        var purpose = NormalizeOtpPurpose(request.MucDich);
        if (purpose is null)
        {
            return BadRequest(ApiResponse<VerifyOtpResponseDto>.Fail("Mục đích OTP không hợp lệ."));
        }

        var user = await FindUserByIdentifierAsync(request.TaiKhoan, includeRank: false, cancellationToken);
        if (user is null)
        {
            return NotFound(ApiResponse<VerifyOtpResponseDto>.Fail("Không tìm thấy tài khoản."));
        }

        var otp = await _db.MaXacMinhOTPs
            .Where(o => o.MaNguoiDungNo == user.MaNguoiDung && o.MucDich == purpose && !o.DaSuDung)
            .OrderByDescending(o => o.NgayTao)
            .FirstOrDefaultAsync(cancellationToken);

        if (otp is null || otp.ThoiGianHetHan <= DateTime.Now)
        {
            return BadRequest(ApiResponse<VerifyOtpResponseDto>.Fail("Mã xác minh đã hết hạn hoặc không tồn tại. Vui lòng gửi lại mã mới."));
        }

        if (otp.SoLanThuSai >= MaxOtpFailedAttempts)
        {
            return BadRequest(ApiResponse<VerifyOtpResponseDto>.Fail("Bạn đã nhập sai quá 5 lần. Vui lòng gửi lại mã mới."));
        }

        if (!string.Equals(otp.MaCode.Trim(), request.MaCode.Trim(), StringComparison.Ordinal))
        {
            otp.SoLanThuSai += 1;
            await _db.SaveChangesAsync(cancellationToken);
            return BadRequest(ApiResponse<VerifyOtpResponseDto>.Fail("Mã xác minh không đúng."));
        }

        if (purpose == "VERIFY_ACCOUNT")
        {
            user.DaXacMinhEmail = true;
            otp.DaSuDung = true;
            await _db.SaveChangesAsync(cancellationToken);
        }

        return Ok(ApiResponse<VerifyOtpResponseDto>.Ok(new VerifyOtpResponseDto
        {
            Verified = true,
            MucDich = purpose
        }, "Xác minh mã OTP thành công."));
    }

    [HttpPost("reset-password")]
    public async Task<ActionResult<ApiResponse<object?>>> ResetPassword(
        [FromBody] ResetPasswordRequest request,
        CancellationToken cancellationToken)
    {
        var user = await FindUserByIdentifierAsync(request.TaiKhoan, includeRank: false, cancellationToken);
        if (user is null)
        {
            return NotFound(ApiResponse<object?>.Fail("Không tìm thấy tài khoản."));
        }

        var otp = await _db.MaXacMinhOTPs
            .Where(o => o.MaNguoiDungNo == user.MaNguoiDung && o.MucDich == "RESET_PASSWORD" && !o.DaSuDung)
            .OrderByDescending(o => o.NgayTao)
            .FirstOrDefaultAsync(cancellationToken);

        if (otp is null || otp.ThoiGianHetHan <= DateTime.Now)
        {
            return BadRequest(ApiResponse<object?>.Fail("Phiên xác minh OTP đã hết hạn. Vui lòng yêu cầu mã mới."));
        }

        if (otp.SoLanThuSai >= MaxOtpFailedAttempts || !string.Equals(otp.MaCode.Trim(), request.MaCode.Trim(), StringComparison.Ordinal))
        {
            return BadRequest(ApiResponse<object?>.Fail("Mã xác minh OTP không hợp lệ."));
        }

        user.MatKhauHash = _passwordHasher.HashPassword(user, request.MatKhauMoi);
        otp.DaSuDung = true;

        var activeSessions = await _db.PhienDangNhaps
            .Where(s => s.MaNguoiDungNo == user.MaNguoiDung && !s.DaThuHoi)
            .ToListAsync(cancellationToken);

        foreach (var session in activeSessions)
        {
            session.DaThuHoi = true;
        }

        await _db.SaveChangesAsync(cancellationToken);

        return Ok(ApiResponse<object?>.Ok(null, "Đặt lại mật khẩu thành công."));
    }

    [HttpPost("refresh")]
    public async Task<ActionResult<ApiResponse<AuthResponse>>> Refresh(
        [FromBody] RefreshTokenRequest request,
        CancellationToken cancellationToken)
    {
        var tokenHash = JwtTokenService.HashToken(request.RefreshToken);

        var session = await _db.PhienDangNhaps
            .Include(s => s.NguoiDung)
            .ThenInclude(u => u.HangThanhVien)
            .FirstOrDefaultAsync(s => s.RefreshTokenHash == tokenHash, cancellationToken);

        if (session is null || session.DaThuHoi || session.ThoiGianHetHan <= DateTime.Now)
        {
            return Unauthorized(ApiResponse<AuthResponse>.Fail("Refresh token không hợp lệ hoặc đã hết hạn."));
        }

        if (!session.NguoiDung.TrangThaiHoatDong)
        {
            return Unauthorized(ApiResponse<AuthResponse>.Fail("Tài khoản đã bị khóa."));
        }

        var (rawRefresh, newHash, newExpiry) = _jwtService.GenerateRefreshToken();
        session.RefreshTokenHash = newHash;
        session.ThoiGianHetHan = newExpiry;
        await _db.SaveChangesAsync(cancellationToken);

        var (accessToken, accessExp) = _jwtService.GenerateAccessToken(session.NguoiDung);

        return Ok(ApiResponse<AuthResponse>.Ok(new AuthResponse
        {
            AccessToken = accessToken,
            AccessTokenExpiresAtUtc = accessExp,
            RefreshToken = rawRefresh,
            MaPhien = session.MaPhien,
            User = MapUserSummary(session.NguoiDung)
        }, "Làm mới token thành công."));
    }

    [HttpPost("logout")]
    public async Task<ActionResult<ApiResponse<object?>>> Logout(
        [FromBody] LogoutRequest request,
        CancellationToken cancellationToken)
    {
        if (string.IsNullOrWhiteSpace(request.RefreshToken))
        {
            return Ok(ApiResponse<object?>.Ok(null, "Đã đăng xuất."));
        }

        var tokenHash = JwtTokenService.HashToken(request.RefreshToken);
        var session = await _db.PhienDangNhaps
            .FirstOrDefaultAsync(s => s.RefreshTokenHash == tokenHash, cancellationToken);

        if (session is not null && !session.DaThuHoi)
        {
            session.DaThuHoi = true;
            await _db.SaveChangesAsync(cancellationToken);
        }

        return Ok(ApiResponse<object?>.Ok(null, "Đăng xuất thành công."));
    }

    [Authorize]
    [HttpGet("sessions")]
    public async Task<ActionResult<ApiResponse<List<SessionDto>>>> GetSessions(CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
        {
            return Unauthorized(ApiResponse<List<SessionDto>>.Fail("Không xác định được người dùng."));
        }

        var sessions = await _db.PhienDangNhaps
            .AsNoTracking()
            .Where(s => s.MaNguoiDungNo == userId.Value)
            .OrderByDescending(s => s.NgayTao)
            .Select(s => new SessionDto
            {
                MaPhien = s.MaPhien,
                TenThietBi = s.TenThietBi,
                NgayTao = s.NgayTao,
                ThoiGianHetHan = s.ThoiGianHetHan,
                DaThuHoi = s.DaThuHoi
            })
            .ToListAsync(cancellationToken);

        return Ok(ApiResponse<List<SessionDto>>.Ok(sessions));
    }

    [Authorize]
    [HttpDelete("sessions/{id:long}")]
    public async Task<ActionResult<ApiResponse<object?>>> RevokeSession(
        long id,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
        {
            return Unauthorized(ApiResponse<object?>.Fail("Không xác định được người dùng."));
        }

        var session = await _db.PhienDangNhaps
            .FirstOrDefaultAsync(s => s.MaPhien == id && s.MaNguoiDungNo == userId.Value, cancellationToken);

        if (session is null)
        {
            return NotFound(ApiResponse<object?>.Fail("Không tìm thấy phiên đăng nhập."));
        }

        session.DaThuHoi = true;
        await _db.SaveChangesAsync(cancellationToken);

        return Ok(ApiResponse<object?>.Ok(null, "Đã thu hồi phiên đăng nhập."));
    }

    private async Task<NguoiDung?> FindUserByIdentifierAsync(
        string identifier,
        bool includeRank,
        CancellationToken cancellationToken)
    {
        var key = identifier.Trim();
        var lowerKey = key.ToLowerInvariant();

        IQueryable<NguoiDung> query = _db.NguoiDungs;
        if (includeRank)
        {
            query = query.Include(u => u.HangThanhVien);
        }

        return await query.FirstOrDefaultAsync(u =>
            u.Email == lowerKey
            || u.SoDienThoai == key
            || u.TenTaiKhoan == key,
            cancellationToken);
    }

    private async Task<AuthResponse> CreateSessionAndResponseAsync(
        NguoiDung user,
        string? tenThietBi,
        string? fcmToken,
        CancellationToken cancellationToken)
    {
        var (accessToken, accessExp) = _jwtService.GenerateAccessToken(user);
        var (rawRefresh, refreshHash, refreshExp) = _jwtService.GenerateRefreshToken();

        var session = new PhienDangNhap
        {
            MaNguoiDungNo = user.MaNguoiDung,
            RefreshTokenHash = refreshHash,
            TenThietBi = tenThietBi,
            FcmToken = fcmToken,
            NgayTao = DateTime.Now,
            ThoiGianHetHan = refreshExp,
            DaThuHoi = false
        };

        _db.PhienDangNhaps.Add(session);
        await _db.SaveChangesAsync(cancellationToken);

        return new AuthResponse
        {
            AccessToken = accessToken,
            AccessTokenExpiresAtUtc = accessExp,
            RefreshToken = rawRefresh,
            MaPhien = session.MaPhien,
            User = MapUserSummary(user)
        };
    }

    private int? GetCurrentUserId()
    {
        var raw = User.FindFirstValue(ClaimTypes.NameIdentifier);
        return int.TryParse(raw, out var id) ? id : null;
    }

    private static string? NormalizeOtpPurpose(string? purpose)
    {
        var normalized = string.IsNullOrWhiteSpace(purpose)
            ? "RESET_PASSWORD"
            : purpose.Trim().ToUpperInvariant();
        return normalized is "RESET_PASSWORD" or "VERIFY_ACCOUNT" ? normalized : null;
    }

    private static string MaskIdentifier(string value)
    {
        var atIndex = value.IndexOf('@');
        if (atIndex > 2)
        {
            return $"{value[..2]}***{value[atIndex..]}";
        }
        return value.Length > 4 ? $"***{value[^4..]}" : value;
    }

    private static UserSummaryDto MapUserSummary(NguoiDung user) => new()
    {
        MaNguoiDung = user.MaNguoiDung,
        MaDinhDanh = user.MaDinhDanh,
        HoTen = user.HoTen,
        Email = user.Email,
        SoDienThoai = user.SoDienThoai,
        VaiTro = user.VaiTro,
        AnhDaiDien = user.AnhDaiDien,
        DiemCinePoint = user.DiemCinePoint,
        TenHang = user.HangThanhVien?.TenHang ?? "Standard"
    };
}
