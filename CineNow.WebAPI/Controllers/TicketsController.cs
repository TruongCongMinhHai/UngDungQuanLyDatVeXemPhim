using System.Security.Claims;
using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.DTOs.Tickets;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Controllers;

[ApiController]
[Authorize]
public class TicketsController : ControllerBase
{
    private readonly CineNowDbContext _db;

    public TicketsController(CineNowDbContext db)
    {
        _db = db;
    }

    // GET /api/me/tickets?scope=upcoming|history&status=...&search=...
    [HttpGet("api/me/tickets")]
    public async Task<ActionResult<ApiResponse<List<TicketListItemDto>>>> GetMyTickets(
        [FromQuery] string? scope,
        [FromQuery] string? status,
        [FromQuery] string? search,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<List<TicketListItemDto>>.Fail("Phiên đăng nhập không hợp lệ."));

        var query = _db.DonDatVes
            .AsNoTracking()
            .Where(d => d.MaNguoiDungNo == userId.Value);

        if (!string.IsNullOrWhiteSpace(scope))
        {
            var normalizedScope = scope.Trim().ToLowerInvariant();
            if (normalizedScope == "upcoming")
            {
                query = query.Where(d => d.TrangThaiVe == "SAP_XEM");
            }
            else if (normalizedScope == "history")
            {
                query = query.Where(d => d.TrangThaiVe == "DA_SU_DUNG" || d.TrangThaiVe == "DA_HUY");
            }
        }

        if (!string.IsNullOrWhiteSpace(status))
        {
            var normalizedStatus = status.Trim().ToUpperInvariant();
            query = query.Where(d => d.TrangThaiVe == normalizedStatus);
        }

        if (!string.IsNullOrWhiteSpace(search))
        {
            var term = search.Trim();
            query = query.Where(d =>
                d.MaVeCode.Contains(term)
                || d.SuatChieu.Phim.TenPhim.Contains(term));
        }

        var isUpcoming = string.Equals(scope?.Trim(), "upcoming", StringComparison.OrdinalIgnoreCase);

        var orderedQuery = isUpcoming
            ? query.OrderByDescending(d => d.NgayDat).ThenByDescending(d => d.MaDonDatVe)
            : query.OrderByDescending(d => d.NgayDat).ThenByDescending(d => d.MaDonDatVe);

        var tickets = await orderedQuery
            .Select(d => new TicketListItemDto
            {
                MaDonDatVe = d.MaDonDatVe,
                MaVeCode = d.MaVeCode,
                TrangThaiVe = d.TrangThaiVe,
                MaPhim = d.SuatChieu.Phim.MaPhim,
                TenPhim = d.SuatChieu.Phim.TenPhim,
                PhanLoaiTuoi = d.SuatChieu.Phim.PhanLoaiTuoi,
                DuongDanPoster = d.SuatChieu.Phim.DuongDanPoster,
                TenRap = d.SuatChieu.PhongChieu.RapChieu.TenRap,
                TenPhong = d.SuatChieu.PhongChieu.TenPhong,
                TenDinhDang = d.SuatChieu.PhongChieu.DinhDangChieu.TenDinhDang,
                NgayChieu = d.SuatChieu.NgayChieu,
                GioBatDau = d.SuatChieu.GioBatDau,
                DanhSachGhe = d.ChiTietVeGhes
                    .OrderBy(c => c.GheNgoi.KyHieuGhe)
                    .Select(c => c.GheNgoi.KyHieuGhe)
                    .ToList(),
                TongThanhToan = d.TongThanhToan,
                PhuongThucThanhToan = d.ThanhToans
                    .Where(t => t.LoaiGiaoDich == "THANH_TOAN" && t.TrangThai == "THANH_CONG")
                    .OrderByDescending(t => t.ThoiGianGiaoDich)
                    .Select(t => t.PhuongThuc)
                    .FirstOrDefault(),
                CoHoanTien = d.ThanhToans
                    .Any(t => t.LoaiGiaoDich == "HOAN_TIEN" && t.TrangThai == "THANH_CONG"),
                IsGroupTicket = d.MaPhongXemChungNo != null,
                TenPhongXemChung = d.PhongXemChung != null ? d.PhongXemChung.TenPhong : null,
                NgayDat = d.NgayDat,
                NgayHuy = d.NgayHuy
            })
            .ToListAsync(cancellationToken);

        return Ok(ApiResponse<List<TicketListItemDto>>.Ok(tickets, "Lấy danh sách vé thành công."));
    }

    // GET /api/tickets/{id}
    [HttpGet("api/tickets/{id:int}")]
    public async Task<ActionResult<ApiResponse<TicketDetailDto>>> GetTicketDetail(
        int id,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        if (userId is null)
            return Unauthorized(ApiResponse<TicketDetailDto>.Fail("Phiên đăng nhập không hợp lệ."));

        var ticket = await _db.DonDatVes
            .AsNoTracking()
            .Where(d => d.MaDonDatVe == id)
            .Select(d => new
            {
                OwnerId = d.MaNguoiDungNo,
                GroupRoomId = d.MaPhongXemChungNo,
                Detail = new TicketDetailDto
                {
                    MaDonDatVe = d.MaDonDatVe,
                    MaVeCode = d.MaVeCode,
                    MaQR = d.MaQR,
                    TrangThaiVe = d.TrangThaiVe,
                    NgayDat = d.NgayDat,
                    NgayHuy = d.NgayHuy,
                    MaPhim = d.SuatChieu.Phim.MaPhim,
                    TenPhim = d.SuatChieu.Phim.TenPhim,
                    TenGoc = d.SuatChieu.Phim.TenGoc,
                    PhanLoaiTuoi = d.SuatChieu.Phim.PhanLoaiTuoi,
                    ThoiLuongPhut = d.SuatChieu.Phim.ThoiLuongPhut,
                    DuongDanPoster = d.SuatChieu.Phim.DuongDanPoster,
                    TenRap = d.SuatChieu.PhongChieu.RapChieu.TenRap,
                    DiaChiRap = d.SuatChieu.PhongChieu.RapChieu.DiaChi,
                    TenPhong = d.SuatChieu.PhongChieu.TenPhong,
                    Tang = d.SuatChieu.PhongChieu.Tang,
                    TenDinhDang = d.SuatChieu.PhongChieu.DinhDangChieu.TenDinhDang,
                    NgayChieu = d.SuatChieu.NgayChieu,
                    GioBatDau = d.SuatChieu.GioBatDau,
                    NgonNguChieu = d.SuatChieu.NgonNguChieu,
                    TongTienGoc = d.TongTienGoc,
                    TienGiamHang = d.TienGiamHang,
                    TienGiamVoucher = d.TienGiamVoucher,
                    MaVoucher = d.KhuyenMai != null ? d.KhuyenMai.MaVoucher : null,
                    TongThanhToan = d.TongThanhToan,
                    IsGroupTicket = d.MaPhongXemChungNo != null,
                    MaPhongXemChung = d.MaPhongXemChungNo,
                    TenPhongXemChung = d.PhongXemChung != null ? d.PhongXemChung.TenPhong : null,
                    MaPinPhong = d.PhongXemChung != null ? d.PhongXemChung.MaPinPhong : null,
                    DanhSachGhe = d.ChiTietVeGhes
                        .OrderBy(c => c.GheNgoi.KyHieuGhe)
                        .Select(c => new TicketSeatDto
                        {
                            MaGheNgoi = c.MaGheNgoiNo,
                            KyHieuGhe = c.GheNgoi.KyHieuGhe,
                            TenLoaiGhe = c.GheNgoi.LoaiGhe.TenLoaiGhe,
                            GiaVeApDung = c.GiaVeApDung,
                            TrangThaiGheVe = c.TrangThaiGheVe
                        })
                        .ToList(),
                    DanhSachCombo = d.ChiTietDatCombos
                        .Select(c => new TicketComboDto
                        {
                            MaCombo = c.MaComboNo,
                            TenCombo = c.ComboBapNuoc.TenCombo,
                            SoLuong = c.SoLuong,
                            DonGiaApDung = c.DonGiaApDung
                        })
                        .ToList(),
                    LichSuThanhToan = d.ThanhToans
                        .OrderByDescending(t => t.ThoiGianGiaoDich)
                        .Select(t => new TicketPaymentDto
                        {
                            MaThanhToan = t.MaThanhToan,
                            PhuongThuc = t.PhuongThuc,
                            SoTien = t.SoTien,
                            LoaiGiaoDich = t.LoaiGiaoDich,
                            TrangThai = t.TrangThai,
                            ThoiGianGiaoDich = t.ThoiGianGiaoDich
                        })
                        .ToList()
                }
            })
            .FirstOrDefaultAsync(cancellationToken);

        if (ticket is null)
            return NotFound(ApiResponse<TicketDetailDto>.Fail("Không tìm thấy thông tin vé."));

        var isAdmin = User.IsInRole("ADMIN");
        var isOwner = ticket.OwnerId == userId.Value;
        var isGroupMember = ticket.GroupRoomId.HasValue && await _db.ThanhVienPhongs
            .AnyAsync(tv => tv.MaPhongXemChungNo == ticket.GroupRoomId.Value
                         && tv.MaNguoiDungNo == userId.Value
                         && tv.TrangThaiThanhVien == "DANG_THAM_GIA", cancellationToken);

        if (!isAdmin && !isOwner && !isGroupMember)
        {
            return StatusCode(StatusCodes.Status403Forbidden,
                ApiResponse<TicketDetailDto>.Fail("Bạn không có quyền xem chi tiết vé này."));
        }

        return Ok(ApiResponse<TicketDetailDto>.Ok(ticket.Detail, "Lấy chi tiết vé thành công."));
    }

    private int? GetCurrentUserId()
    {
        var raw = User.FindFirstValue(ClaimTypes.NameIdentifier);
        return int.TryParse(raw, out var id) ? id : null;
    }
}