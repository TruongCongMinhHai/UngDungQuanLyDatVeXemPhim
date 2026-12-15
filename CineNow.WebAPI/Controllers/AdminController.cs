using System.Security.Claims;
using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.Admin;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.Models;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Controllers;

[ApiController]
[Route("api/admin")]
[Authorize(Roles = "ADMIN")]
public class AdminController : ControllerBase
{
    private static readonly HashSet<string> AllowedNotificationTypes = new(StringComparer.OrdinalIgnoreCase)
    {
        "VE_PHIM", "PHIM_SAP_CHIEU", "KET_BAN", "TIN_NHAN", "CINE_TOGETHER", "KHUYEN_MAI", "HE_THONG"
    };

    private readonly CineNowDbContext _db;

    public AdminController(CineNowDbContext db)
    {
        _db = db;
    }

    // GET /api/admin/dashboard
    [HttpGet("dashboard")]
    public async Task<ActionResult<ApiResponse<AdminDashboardDto>>> GetDashboard(
        CancellationToken cancellationToken)
    {
        var dto = new AdminDashboardDto
        {
            TongNguoiDung = await _db.NguoiDungs.CountAsync(cancellationToken),
            NguoiDungHoatDong = await _db.NguoiDungs.CountAsync(u => u.TrangThaiHoatDong, cancellationToken),
            TongVe = await _db.DonDatVes.CountAsync(cancellationToken),
            VeSapXem = await _db.DonDatVes.CountAsync(d => d.TrangThaiVe == "SAP_XEM", cancellationToken),
            TongDoanhThu = await _db.DonDatVes
                .Where(d => d.TrangThaiVe == "SAP_XEM" || d.TrangThaiVe == "DA_SU_DUNG")
                .SumAsync(d => (decimal?)d.TongThanhToan, cancellationToken) ?? 0m,
            TongThongBao = await _db.ThongBaos.CountAsync(cancellationToken),
            ThongBaoChuaDoc = await _db.ThongBaos.CountAsync(t => !t.DaDoc, cancellationToken),
            TongPhongCineTogether = await _db.PhongXemChungs.CountAsync(cancellationToken),
            PhongDangBinhChon = await _db.PhongXemChungs.CountAsync(p => p.TrangThaiPhong == "DANG_BINH_CHON", cancellationToken),
            PhimDangChieu = await _db.Phims.CountAsync(p => p.TrangThaiChieu == "DANG_CHIEU", cancellationToken)
        };

        return Ok(ApiResponse<AdminDashboardDto>.Ok(dto, "Lấy thống kê tổng quan Admin thành công."));
    }

    // GET /api/admin/users?search=&role=&active=
    [HttpGet("users")]
    public async Task<ActionResult<ApiResponse<List<AdminUserListItemDto>>>> GetUsers(
        [FromQuery] string? search = null,
        [FromQuery] string? role = null,
        [FromQuery] bool? active = null,
        CancellationToken cancellationToken = default)
    {
        var query = _db.NguoiDungs.AsNoTracking();

        if (!string.IsNullOrWhiteSpace(role))
        {
            var r = role.Trim().ToUpperInvariant();
            query = query.Where(u => u.VaiTro == r);
        }

        if (active.HasValue)
        {
            query = query.Where(u => u.TrangThaiHoatDong == active.Value);
        }

        if (!string.IsNullOrWhiteSpace(search))
        {
            var kw = search.Trim().ToLower();
            query = query.Where(u =>
                u.HoTen.ToLower().Contains(kw)
                || u.Email.ToLower().Contains(kw)
                || u.MaDinhDanh.ToLower().Contains(kw)
                || (u.Mssv != null && u.Mssv.ToLower().Contains(kw)));
        }

        var users = await query
            .OrderByDescending(u => u.NgayTao)
            .Select(u => new AdminUserListItemDto
            {
                MaNguoiDung = u.MaNguoiDung,
                MaDinhDanh = u.MaDinhDanh,
                HoTen = u.HoTen,
                Email = u.Email,
                SoDienThoai = u.SoDienThoai,
                Mssv = u.Mssv,
                VaiTro = u.VaiTro,
                TenHang = u.HangThanhVien.TenHang,
                DiemCinePoint = u.DiemCinePoint,
                TongChiTieu = u.TongChiTieu,
                TrangThaiHoatDong = u.TrangThaiHoatDong,
                NgayTao = u.NgayTao
            })
            .ToListAsync(cancellationToken);

        return Ok(ApiResponse<List<AdminUserListItemDto>>.Ok(users, "Lấy danh sách người dùng thành công."));
    }

    // GET /api/admin/users/{id}
    [HttpGet("users/{id:int}")]
    public async Task<ActionResult<ApiResponse<AdminUserDetailDto>>> GetUserDetail(
        int id,
        CancellationToken cancellationToken)
    {
        var user = await _db.NguoiDungs
            .AsNoTracking()
            .Where(u => u.MaNguoiDung == id)
            .Select(u => new AdminUserDetailDto
            {
                MaNguoiDung = u.MaNguoiDung,
                MaDinhDanh = u.MaDinhDanh,
                HoTen = u.HoTen,
                Email = u.Email,
                SoDienThoai = u.SoDienThoai,
                TenTaiKhoan = u.TenTaiKhoan,
                Mssv = u.Mssv,
                NgaySinh = u.NgaySinh,
                TieuSu = u.TieuSu,
                VaiTro = u.VaiTro,
                TenHang = u.HangThanhVien.TenHang,
                TyLeGiamGia = u.HangThanhVien.TyLeGiamGia,
                DiemCinePoint = u.DiemCinePoint,
                TongChiTieu = u.TongChiTieu,
                DaXacMinhEmail = u.DaXacMinhEmail,
                TrangThaiHoatDong = u.TrangThaiHoatDong,
                NgayTao = u.NgayTao,
                TongVeDaDat = u.DonDatVes.Count(d => d.TrangThaiVe != "DA_HUY"),
                TongPhongThamGia = u.ThanhVienPhongs.Count(tv => tv.TrangThaiThanhVien == "DANG_THAM_GIA"),
                ThongBaoChuaDoc = u.ThongBaos.Count(t => !t.DaDoc),
                SoThichTheLoais = u.SoThichTheLoais.Select(s => s.TheLoai.TenTheLoai).ToList()
            })
            .FirstOrDefaultAsync(cancellationToken);

        if (user is null)
            return NotFound(ApiResponse<AdminUserDetailDto>.Fail("Không tìm thấy người dùng."));

        return Ok(ApiResponse<AdminUserDetailDto>.Ok(user, "Lấy chi tiết người dùng thành công."));
    }

    // PATCH /api/admin/users/{id}/status
    [HttpPatch("users/{id:int}/status")]
    public async Task<ActionResult<ApiResponse<AdminUserListItemDto>>> UpdateUserStatus(
        int id,
        [FromBody] UpdateUserStatusRequest request,
        CancellationToken cancellationToken)
    {
        var currentAdminId = GetCurrentUserId();
        if (currentAdminId == id && !request.TrangThaiHoatDong)
        {
            return BadRequest(ApiResponse<AdminUserListItemDto>.Fail(
                "Không thể tự khóa tài khoản Admin đang đăng nhập."));
        }

        var user = await _db.NguoiDungs
            .Include(u => u.HangThanhVien)
            .FirstOrDefaultAsync(u => u.MaNguoiDung == id, cancellationToken);

        if (user is null)
            return NotFound(ApiResponse<AdminUserListItemDto>.Fail("Không tìm thấy người dùng."));

        user.TrangThaiHoatDong = request.TrangThaiHoatDong;
        await _db.SaveChangesAsync(cancellationToken);

        var dto = new AdminUserListItemDto
        {
            MaNguoiDung = user.MaNguoiDung,
            MaDinhDanh = user.MaDinhDanh,
            HoTen = user.HoTen,
            Email = user.Email,
            SoDienThoai = user.SoDienThoai,
            Mssv = user.Mssv,
            VaiTro = user.VaiTro,
            TenHang = user.HangThanhVien.TenHang,
            DiemCinePoint = user.DiemCinePoint,
            TongChiTieu = user.TongChiTieu,
            TrangThaiHoatDong = user.TrangThaiHoatDong,
            NgayTao = user.NgayTao
        };

        var msg = request.TrangThaiHoatDong ? "Đã mở khóa tài khoản." : "Đã khóa tài khoản.";
        return Ok(ApiResponse<AdminUserListItemDto>.Ok(dto, msg));
    }

    // GET /api/admin/tickets?status=&search=
    [HttpGet("tickets")]
    public async Task<ActionResult<ApiResponse<List<AdminTicketListItemDto>>>> GetTickets(
        [FromQuery] string? status = null,
        [FromQuery] string? search = null,
        CancellationToken cancellationToken = default)
    {
        var query = _db.DonDatVes.AsNoTracking();

        if (!string.IsNullOrWhiteSpace(status))
        {
            var st = status.Trim().ToUpperInvariant();
            query = query.Where(d => d.TrangThaiVe == st);
        }

        if (!string.IsNullOrWhiteSpace(search))
        {
            var kw = search.Trim().ToLower();
            query = query.Where(d =>
                d.MaVeCode.ToLower().Contains(kw)
                || d.NguoiDung.HoTen.ToLower().Contains(kw)
                || d.NguoiDung.Email.ToLower().Contains(kw)
                || d.SuatChieu.Phim.TenPhim.ToLower().Contains(kw));
        }

        var tickets = await query
            .OrderByDescending(d => d.NgayDat)
            .Select(d => new AdminTicketListItemDto
            {
                MaDonDatVe = d.MaDonDatVe,
                MaVeCode = d.MaVeCode,
                TrangThaiVe = d.TrangThaiVe,
                HoTenKhach = d.NguoiDung.HoTen,
                EmailKhach = d.NguoiDung.Email,
                TenPhim = d.SuatChieu.Phim.TenPhim,
                TenRap = d.SuatChieu.PhongChieu.RapChieu.TenRap,
                TenPhong = d.SuatChieu.PhongChieu.TenPhong,
                NgayChieu = d.SuatChieu.NgayChieu,
                GioBatDau = d.SuatChieu.GioBatDau,
                DanhSachGhe = d.ChiTietVeGhes
                    .OrderBy(g => g.GheNgoi.KyHieuGhe)
                    .Select(g => g.GheNgoi.KyHieuGhe)
                    .ToList(),
                TongThanhToan = d.TongThanhToan,
                PhuongThucThanhToan = d.ThanhToans
                    .OrderByDescending(t => t.ThoiGianGiaoDich)
                    .Select(t => t.PhuongThuc)
                    .FirstOrDefault(),
                IsGroupTicket = d.MaPhongXemChungNo != null,
                TenPhongXemChung = d.PhongXemChung != null ? d.PhongXemChung.TenPhong : null,
                NgayDat = d.NgayDat
            })
            .ToListAsync(cancellationToken);

        return Ok(ApiResponse<List<AdminTicketListItemDto>>.Ok(tickets, "Lấy danh sách vé hệ thống thành công."));
    }

    // GET /api/admin/tickets/{id}
    [HttpGet("tickets/{id:int}")]
    public async Task<ActionResult<ApiResponse<AdminTicketDetailDto>>> GetTicketDetail(
        int id,
        CancellationToken cancellationToken)
    {
        var ticket = await _db.DonDatVes
            .AsNoTracking()
            .Where(d => d.MaDonDatVe == id)
            .Select(d => new AdminTicketDetailDto
            {
                MaDonDatVe = d.MaDonDatVe,
                MaVeCode = d.MaVeCode,
                MaQR = d.MaQR,
                TrangThaiVe = d.TrangThaiVe,
                NgayDat = d.NgayDat,
                NgayHuy = d.NgayHuy,
                MaNguoiDung = d.MaNguoiDungNo,
                HoTenKhach = d.NguoiDung.HoTen,
                EmailKhach = d.NguoiDung.Email,
                SoDienThoaiKhach = d.NguoiDung.SoDienThoai,
                TenPhim = d.SuatChieu.Phim.TenPhim,
                PhanLoaiTuoi = d.SuatChieu.Phim.PhanLoaiTuoi,
                ThoiLuongPhut = d.SuatChieu.Phim.ThoiLuongPhut,
                TenRap = d.SuatChieu.PhongChieu.RapChieu.TenRap,
                TenPhong = d.SuatChieu.PhongChieu.TenPhong,
                TenDinhDang = d.SuatChieu.PhongChieu.DinhDangChieu.TenDinhDang,
                NgayChieu = d.SuatChieu.NgayChieu,
                GioBatDau = d.SuatChieu.GioBatDau,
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
                    .OrderBy(g => g.GheNgoi.KyHieuGhe)
                    .Select(g => new AdminTicketSeatDto
                    {
                        KyHieuGhe = g.GheNgoi.KyHieuGhe,
                        TenLoaiGhe = g.GheNgoi.LoaiGhe.TenLoaiGhe,
                        GiaVeApDung = g.GiaVeApDung,
                        TrangThaiGheVe = g.TrangThaiGheVe
                    })
                    .ToList(),
                DanhSachCombo = d.ChiTietDatCombos
                    .Select(c => new AdminTicketComboDto
                    {
                        TenCombo = c.ComboBapNuoc.TenCombo,
                        SoLuong = c.SoLuong,
                        DonGiaApDung = c.DonGiaApDung
                    })
                    .ToList(),
                LichSuThanhToan = d.ThanhToans
                    .OrderByDescending(t => t.ThoiGianGiaoDich)
                    .Select(t => new AdminTicketPaymentDto
                    {
                        PhuongThuc = t.PhuongThuc,
                        SoTien = t.SoTien,
                        LoaiGiaoDich = t.LoaiGiaoDich,
                        TrangThai = t.TrangThai,
                        ThoiGianGiaoDich = t.ThoiGianGiaoDich
                    })
                    .ToList()
            })
            .FirstOrDefaultAsync(cancellationToken);

        if (ticket is null)
            return NotFound(ApiResponse<AdminTicketDetailDto>.Fail("Không tìm thấy đơn đặt vé."));

        return Ok(ApiResponse<AdminTicketDetailDto>.Ok(ticket, "Lấy chi tiết vé thành công."));
    }

    // GET /api/admin/notifications?type=&unreadOnly=&search=
    [HttpGet("notifications")]
    public async Task<ActionResult<ApiResponse<List<AdminNotificationItemDto>>>> GetNotifications(
        [FromQuery] string? type = null,
        [FromQuery] bool? unreadOnly = null,
        [FromQuery] string? search = null,
        CancellationToken cancellationToken = default)
    {
        var query = _db.ThongBaos.AsNoTracking();

        if (!string.IsNullOrWhiteSpace(type))
        {
            var t = type.Trim().ToUpperInvariant();
            query = query.Where(n => n.LoaiThongBao == t);
        }

        if (unreadOnly == true)
        {
            query = query.Where(n => !n.DaDoc);
        }

        if (!string.IsNullOrWhiteSpace(search))
        {
            var kw = search.Trim().ToLower();
            query = query.Where(n =>
                n.TieuDe.ToLower().Contains(kw)
                || n.NoiDung.ToLower().Contains(kw)
                || n.NguoiDung.HoTen.ToLower().Contains(kw)
                || n.NguoiDung.Email.ToLower().Contains(kw));
        }

        var items = await query
            .OrderByDescending(n => n.NgayTao)
            .ThenByDescending(n => n.MaThongBao)
            .Take(200)
            .Select(n => new AdminNotificationItemDto
            {
                MaThongBao = n.MaThongBao,
                MaNguoiDung = n.MaNguoiDungNo,
                TenNguoiNhan = n.NguoiDung.HoTen,
                EmailNguoiNhan = n.NguoiDung.Email,
                TieuDe = n.TieuDe,
                NoiDung = n.NoiDung,
                LoaiThongBao = n.LoaiThongBao,
                DuLieuLienKet = n.DuLieuLienKet,
                DaDoc = n.DaDoc,
                NgayTao = n.NgayTao
            })
            .ToListAsync(cancellationToken);

        return Ok(ApiResponse<List<AdminNotificationItemDto>>.Ok(items, "Lấy danh sách thông báo thành công."));
    }

    // POST /api/admin/notifications
    [HttpPost("notifications")]
    public async Task<ActionResult<ApiResponse<int>>> CreateNotification(
        [FromBody] CreateAdminNotificationRequest request,
        CancellationToken cancellationToken)
    {
        var loai = request.LoaiThongBao.Trim().ToUpperInvariant();
        if (!AllowedNotificationTypes.Contains(loai))
        {
            return BadRequest(ApiResponse<int>.Fail("Loại thông báo không hợp lệ."));
        }

        List<int> targetUserIds;
        if (request.MaNguoiDung.HasValue)
        {
            var exists = await _db.NguoiDungs
                .AnyAsync(u => u.MaNguoiDung == request.MaNguoiDung.Value, cancellationToken);
            if (!exists)
                return NotFound(ApiResponse<int>.Fail("Không tìm thấy người dùng nhận thông báo."));

            targetUserIds = new List<int> { request.MaNguoiDung.Value };
        }
        else
        {
            targetUserIds = await _db.NguoiDungs
                .Where(u => u.TrangThaiHoatDong && u.VaiTro == "CUSTOMER")
                .Select(u => u.MaNguoiDung)
                .ToListAsync(cancellationToken);

            if (targetUserIds.Count == 0)
                return BadRequest(ApiResponse<int>.Fail("Không có khách hàng hoạt động nào để gửi thông báo."));
        }

        var now = DateTime.Now;
        var notifications = targetUserIds.Select(uid => new ThongBao
        {
            MaNguoiDungNo = uid,
            TieuDe = request.TieuDe.Trim(),
            NoiDung = request.NoiDung.Trim(),
            LoaiThongBao = loai,
            DuLieuLienKet = string.IsNullOrWhiteSpace(request.DuLieuLienKet) ? null : request.DuLieuLienKet.Trim(),
            DaDoc = false,
            NgayTao = now
        }).ToList();

        _db.ThongBaos.AddRange(notifications);
        await _db.SaveChangesAsync(cancellationToken);

        return Ok(ApiResponse<int>.Ok(notifications.Count, $"Đã gửi {notifications.Count} thông báo thành công."));
    }

    // GET /api/admin/rooms?status=&search=
    [HttpGet("rooms")]
    public async Task<ActionResult<ApiResponse<List<AdminRoomListItemDto>>>> GetRooms(
        [FromQuery] string? status = null,
        [FromQuery] string? search = null,
        CancellationToken cancellationToken = default)
    {
        var query = _db.PhongXemChungs.AsNoTracking();

        if (!string.IsNullOrWhiteSpace(status))
        {
            var st = status.Trim().ToUpperInvariant();
            query = query.Where(r => r.TrangThaiPhong == st);
        }

        if (!string.IsNullOrWhiteSpace(search))
        {
            var kw = search.Trim().ToLower();
            query = query.Where(r =>
                r.TenPhong.ToLower().Contains(kw)
                || r.MaPinPhong.ToLower().Contains(kw)
                || r.TruongPhong.HoTen.ToLower().Contains(kw));
        }

        var rooms = await query
            .OrderByDescending(r => r.NgayTao)
            .Select(r => new AdminRoomListItemDto
            {
                MaPhongXemChung = r.MaPhongXemChung,
                MaPinPhong = r.MaPinPhong,
                TenPhong = r.TenPhong,
                TenTruongPhong = r.TruongPhong.HoTen,
                TenRap = r.RapChieu != null ? r.RapChieu.TenRap : "Chưa chọn rạp",
                ThoiGianDuKien = r.ThoiGianDuKien,
                SoThanhVienHienTai = r.ThanhVienPhongs.Count(tv => tv.TrangThaiThanhVien == "DANG_THAM_GIA"),
                SoThanhVienToiDa = r.SoThanhVienToiDa,
                TuDongChiaTien = r.TuDongChiaTien,
                TrangThaiPhong = r.TrangThaiPhong,
                TenPhimChot = r.PhimChot != null ? r.PhimChot.TenPhim : null,
                NgayTao = r.NgayTao
            })
            .ToListAsync(cancellationToken);

        return Ok(ApiResponse<List<AdminRoomListItemDto>>.Ok(rooms, "Lấy danh sách phòng CineTogether thành công."));
    }

    // GET /api/admin/rooms/{id}
    [HttpGet("rooms/{id:int}")]
    public async Task<ActionResult<ApiResponse<AdminRoomDetailDto>>> GetRoomDetail(
        int id,
        CancellationToken cancellationToken)
    {
        var room = await _db.PhongXemChungs
            .AsNoTracking()
            .Where(r => r.MaPhongXemChung == id)
            .Select(r => new
            {
                r.MaPhongXemChung,
                r.MaPinPhong,
                r.TenPhong,
                TenTruongPhong = r.TruongPhong.HoTen,
                TenRap = r.RapChieu != null ? r.RapChieu.TenRap : "Chưa chọn rạp",
                r.ThoiGianDuKien,
                r.SoThanhVienToiDa,
                r.TuDongChiaTien,
                r.TrangThaiPhong,
                r.MaPhimNo,
                TenPhimChot = r.PhimChot != null ? r.PhimChot.TenPhim : null,
                r.NgayTao,
                Nominated = r.PhimDeCuPhongs.Select(p => new
                {
                    p.MaPhimNo,
                    p.Phim.TenPhim,
                    VotesCount = p.PhieuBauPhims.Count()
                }).ToList(),
                Members = r.ThanhVienPhongs
                    .OrderByDescending(tv => tv.VaiTroTrongPhong == "TRUONG_PHONG")
                    .ThenBy(tv => tv.ThoiGianThamGia)
                    .Select(tv => new
                    {
                        tv.MaNguoiDungNo,
                        tv.NguoiDung.HoTen,
                        tv.NguoiDung.Email,
                        tv.VaiTroTrongPhong,
                        tv.TrangThaiThanhVien,
                        tv.ThoiGianThamGia,
                        VotedMovieTitle = tv.PhieuBauPhims
                            .Select(pb => pb.PhimDeCuPhong.Phim.TenPhim)
                            .FirstOrDefault()
                    }).ToList(),
                Splits = r.DonDatVes
                    .Where(d => d.TrangThaiVe != "DA_HUY")
                    .OrderByDescending(d => d.NgayDat)
                    .SelectMany(d => d.ChiaTienVeNhoms.Select(c => new AdminRoomSplitDto
                    {
                        HoTen = c.NguoiDung.HoTen,
                        SoTienPhaiTra = c.SoTienPhaiTra,
                        PhuongThucVi = c.PhuongThucVi,
                        TrangThaiTra = c.TrangThaiTra
                    })).ToList()
            })
            .FirstOrDefaultAsync(cancellationToken);

        if (room is null)
            return NotFound(ApiResponse<AdminRoomDetailDto>.Fail("Không tìm thấy phòng xem chung."));

        var messages = await _db.TinNhanPhongs
            .AsNoTracking()
            .Where(m => m.MaPhongXemChungNo == id)
            .OrderBy(m => m.ThoiGianGui)
            .Select(m => new AdminRoomMessageDto
            {
                MaTinNhanPhong = m.MaTinNhanPhong,
                HoTenNguoiGui = m.ThanhVienPhong.NguoiDung.HoTen,
                NoiDung = m.NoiDung,
                ThoiGianGui = m.ThoiGianGui
            })
            .ToListAsync(cancellationToken);

        var detail = new AdminRoomDetailDto
        {
            MaPhongXemChung = room.MaPhongXemChung,
            MaPinPhong = room.MaPinPhong,
            TenPhong = room.TenPhong,
            TenTruongPhong = room.TenTruongPhong,
            TenRap = room.TenRap,
            ThoiGianDuKien = room.ThoiGianDuKien,
            SoThanhVienToiDa = room.SoThanhVienToiDa,
            TuDongChiaTien = room.TuDongChiaTien,
            TrangThaiPhong = room.TrangThaiPhong,
            TenPhimChot = room.TenPhimChot,
            NgayTao = room.NgayTao,
            PhimDeCu = room.Nominated
                .OrderByDescending(p => p.VotesCount)
                .Select(p => new AdminRoomMovieVoteDto
                {
                    MaPhim = p.MaPhimNo,
                    TenPhim = p.TenPhim,
                    SoPhieu = p.VotesCount,
                    LaPhimChot = room.MaPhimNo == p.MaPhimNo
                }).ToList(),
            ThanhVien = room.Members.Select(m => new AdminRoomMemberDto
            {
                MaNguoiDung = m.MaNguoiDungNo,
                HoTen = m.HoTen,
                Email = m.Email,
                VaiTroTrongPhong = m.VaiTroTrongPhong,
                TrangThaiThanhVien = m.TrangThaiThanhVien,
                TenPhimDaBau = m.VotedMovieTitle,
                ThoiGianThamGia = m.ThoiGianThamGia
            }).ToList(),
            TinNhan = messages,
            ChiaTienNhom = room.Splits
        };

        return Ok(ApiResponse<AdminRoomDetailDto>.Ok(detail, "Lấy chi tiết phòng CineTogether thành công."));
    }

    private int? GetCurrentUserId()
    {
        var raw = User.FindFirstValue(ClaimTypes.NameIdentifier);
        return int.TryParse(raw, out var id) ? id : null;
    }
}