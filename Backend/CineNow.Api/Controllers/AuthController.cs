using System.Security.Claims;
using CineNow.Api.Common;
using CineNow.Api.Data;
using CineNow.Api.DTOs.Auth;
using CineNow.Api.Entities;
using CineNow.Api.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CineNow.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
public class AuthController : ControllerBase
{
    private readonly CineNowDbContext _db;
    private readonly PasswordHasherService _passwordHasher;
    private readonly JwtTokenService _jwtService;

    public AuthController(
        CineNowDbContext db,
        PasswordHasherService passwordHasher,
        JwtTokenService jwtService)
    {
        _db = db;
        _passwordHasher = passwordHasher;
        _jwtService = jwtService;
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
        var key = request.TaiKhoan.Trim();

        var user = await _db.NguoiDungs
            .Include(u => u.HangThanhVien)
            .FirstOrDefaultAsync(u =>
                u.Email == key.ToLower()
                || u.SoDienThoai == key
                || u.TenTaiKhoan == key,
                cancellationToken);

        if (user is null || !_passwordHasher.VerifyPassword(user, user.MatKhauHash, request.MatKhau))
        {
            return Unauthorized(ApiResponse<AuthResponse>.Fail("Tài khoản hoặc mật khẩu không đúng."));
        }

        if (!user.TrangThaiHoatDong)
        {
            return Forbid();
        }

        var response = await CreateSessionAndResponseAsync(user, request.TenThietBi, request.FcmToken, cancellationToken);
        return Ok(ApiResponse<AuthResponse>.Ok(response, "Đăng nhập thành công."));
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
