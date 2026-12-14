using System.Security.Claims;
using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.DTOs.Profile;
using CineNow.WebAPI.Models;
using CineNow.WebAPI.Services;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Controllers;

[ApiController]
[Route("api/me")]
[Authorize]
public class ProfileController : ControllerBase
{
    private readonly CineNowDbContext _db;
    private readonly PasswordHasherService _passwordHasher;

    public ProfileController(CineNowDbContext db, PasswordHasherService passwordHasher)
    {
        _db = db;
        _passwordHasher = passwordHasher;
    }

    // GET /api/me
    [HttpGet]
    public async Task<ActionResult<ApiResponse<ProfileResponseDto>>> GetMyProfile(
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<ProfileResponseDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var profile = await BuildProfileDtoAsync(userId.Value, cancellationToken);
        if (profile is null)
            return NotFound(ApiResponse<ProfileResponseDto>.Fail("Không tìm thấy tài khoản người dùng."));

        return Ok(ApiResponse<ProfileResponseDto>.Ok(profile, "Lấy thông tin hồ sơ thành công."));
    }

    // PUT /api/me
    [HttpPut]
    public async Task<ActionResult<ApiResponse<ProfileResponseDto>>> UpdateMyProfile(
        [FromBody] UpdateProfileRequest request,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<ProfileResponseDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var normalizedPhone = request.SoDienThoai.Trim();

        // Kiểm tra trùng số điện thoại với người dùng khác
        var phoneUsedByOther = await _db.NguoiDungs
            .AnyAsync(u => u.SoDienThoai == normalizedPhone && u.MaNguoiDung != userId.Value, cancellationToken);
        if (phoneUsedByOther)
            return Conflict(ApiResponse<ProfileResponseDto>.Fail("Số điện thoại này đã được sử dụng bởi tài khoản khác."));

        // Kiểm tra danh sách thể loại yêu thích (tối đa 5)
        List<int>? distinctGenreIds = null;
        if (request.TheLoaiIds is not null)
        {
            distinctGenreIds = request.TheLoaiIds.Distinct().ToList();
            if (distinctGenreIds.Count > 5)
                return BadRequest(ApiResponse<ProfileResponseDto>.Fail("Bạn chỉ được chọn tối đa 5 thể loại phim yêu thích."));

            if (distinctGenreIds.Count > 0)
            {
                var validCount = await _db.TheLoais
                    .CountAsync(t => distinctGenreIds.Contains(t.MaTheLoai), cancellationToken);
                if (validCount != distinctGenreIds.Count)
                    return BadRequest(ApiResponse<ProfileResponseDto>.Fail("Có mã thể loại không tồn tại trong hệ thống."));
            }
        }

        var user = await _db.NguoiDungs
            .FirstOrDefaultAsync(u => u.MaNguoiDung == userId.Value, cancellationToken);
        if (user is null)
            return NotFound(ApiResponse<ProfileResponseDto>.Fail("Không tìm thấy tài khoản người dùng."));

        await using var tx = await _db.Database.BeginTransactionAsync(cancellationToken);

        user.HoTen = request.HoTen.Trim();
        user.SoDienThoai = normalizedPhone;
        user.AnhDaiDien = string.IsNullOrWhiteSpace(request.AnhDaiDien) ? user.AnhDaiDien : request.AnhDaiDien.Trim();
        user.NgaySinh = request.NgaySinh ?? user.NgaySinh;
        user.TieuSu = request.TieuSu?.Trim();

        await _db.SaveChangesAsync(cancellationToken);

        if (distinctGenreIds is not null)
        {
            var oldFavorites = await _db.SoThichTheLoais
                .Where(s => s.MaNguoiDungNo == userId.Value)
                .ToListAsync(cancellationToken);

            if (oldFavorites.Count > 0)
            {
                _db.SoThichTheLoais.RemoveRange(oldFavorites);
                await _db.SaveChangesAsync(cancellationToken);
            }

            if (distinctGenreIds.Count > 0)
            {
                var now = DateTime.Now;
                var newFavorites = distinctGenreIds.Select(genreId => new SoThichTheLoai
                {
                    MaNguoiDungNo = userId.Value,
                    MaTheLoaiNo = genreId,
                    NgayChon = now
                });

                await _db.SoThichTheLoais.AddRangeAsync(newFavorites, cancellationToken);
                await _db.SaveChangesAsync(cancellationToken);
            }
        }

        await tx.CommitAsync(cancellationToken);

        var updatedProfile = await BuildProfileDtoAsync(userId.Value, cancellationToken);
        return Ok(ApiResponse<ProfileResponseDto>.Ok(updatedProfile!, "Cập nhật thông tin hồ sơ thành công."));
    }

    // PUT /api/me/password
    [HttpPut("password")]
    public async Task<ActionResult<ApiResponse<object?>>> ChangePassword(
        [FromBody] ChangePasswordRequest request,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<object?>.Fail("Phiên đăng nhập không hợp lệ."));

        if (request.MatKhauMoi != request.XacNhanMatKhauMoi)
            return BadRequest(ApiResponse<object?>.Fail("Mật khẩu xác nhận không khớp."));

        if (request.MatKhauHienTai == request.MatKhauMoi)
            return BadRequest(ApiResponse<object?>.Fail("Mật khẩu mới phải khác mật khẩu hiện tại."));

        var user = await _db.NguoiDungs
            .FirstOrDefaultAsync(u => u.MaNguoiDung == userId.Value, cancellationToken);
        if (user is null)
            return NotFound(ApiResponse<object?>.Fail("Không tìm thấy tài khoản người dùng."));

        if (!_passwordHasher.VerifyPassword(user, user.MatKhauHash, request.MatKhauHienTai))
            return BadRequest(ApiResponse<object?>.Fail("Mật khẩu hiện tại không chính xác."));

        user.MatKhauHash = _passwordHasher.HashPassword(user, request.MatKhauMoi);
        await _db.SaveChangesAsync(cancellationToken);

        return Ok(ApiResponse<object?>.Ok(null, "Đổi mật khẩu thành công."));
    }

    private int? GetCurrentUserId()
    {
        var raw = User.FindFirstValue(ClaimTypes.NameIdentifier);
        return int.TryParse(raw, out var id) ? id : null;
    }

    private async Task<ProfileResponseDto?> BuildProfileDtoAsync(int userId, CancellationToken cancellationToken)
    {
        return await _db.NguoiDungs
            .AsNoTracking()
            .Where(u => u.MaNguoiDung == userId)
            .Select(u => new ProfileResponseDto
            {
                MaNguoiDung = u.MaNguoiDung,
                MaDinhDanh = u.MaDinhDanh,
                HoTen = u.HoTen,
                SoDienThoai = u.SoDienThoai,
                Email = u.Email,
                TenTaiKhoan = u.TenTaiKhoan,
                AnhDaiDien = u.AnhDaiDien,
                NgaySinh = u.NgaySinh,
                Mssv = u.Mssv,
                TieuSu = u.TieuSu,
                VaiTro = u.VaiTro,
                DiemCinePoint = u.DiemCinePoint,
                TongChiTieu = u.TongChiTieu,
                TenHang = u.HangThanhVien.TenHang,
                TyLeGiamGia = u.HangThanhVien.TyLeGiamGia,
                TongVeDaDat = u.DonDatVes.Count(d => d.TrangThaiVe != "DA_HUY"),
                SoThichTheLoais = u.SoThichTheLoais
                    .OrderBy(s => s.MaTheLoaiNo)
                    .Select(s => new FavoriteGenreDto
                    {
                        MaTheLoai = s.TheLoai.MaTheLoai,
                        MaCodeTheLoai = s.TheLoai.MaCodeTheLoai,
                        TenTheLoai = s.TheLoai.TenTheLoai
                    })
                    .ToList()
            })
            .FirstOrDefaultAsync(cancellationToken);
    }
}