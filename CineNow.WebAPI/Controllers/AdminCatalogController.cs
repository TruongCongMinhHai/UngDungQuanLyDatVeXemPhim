using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.Admin;
using CineNow.WebAPI.DTOs.Common;
using CineNow.WebAPI.Models;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Controllers;

[ApiController]
[Route("api/admin/catalog")]
[Authorize(Roles = "ADMIN")]
public class AdminCatalogController : ControllerBase
{
    private static readonly HashSet<string> AllowedAgeRatings = new(StringComparer.OrdinalIgnoreCase)
    {
        "P", "K", "T13", "T16", "T18"
    };

    private static readonly HashSet<string> AllowedMovieStatuses = new(StringComparer.OrdinalIgnoreCase)
    {
        "DANG_CHIEU", "SAP_CHIEU", "NGUNG_CHIEU"
    };

    private static readonly HashSet<string> AllowedCinemaStatuses = new(StringComparer.OrdinalIgnoreCase)
    {
        "HOAT_DONG", "TAM_DONG"
    };

    private static readonly HashSet<string> AllowedRoomStatuses = new(StringComparer.OrdinalIgnoreCase)
    {
        "HOAT_DONG", "BAO_TRI"
    };

    private static readonly HashSet<string> AllowedShowtimeStatuses = new(StringComparer.OrdinalIgnoreCase)
    {
        "MO_BAN", "DA_CHIEU", "HUY"
    };

    private readonly CineNowDbContext _db;

    public AdminCatalogController(CineNowDbContext db)
    {
        _db = db;
    }

    // ==================== REFERENCE DATA ====================

    [HttpGet("areas")]
    public async Task<ActionResult<ApiResponse<List<AdminAreaDto>>>> GetAreas(CancellationToken ct)
    {
        var items = await _db.KhuVucs
            .AsNoTracking()
            .OrderBy(k => k.MaKhuVuc)
            .Select(k => new AdminAreaDto
            {
                MaKhuVuc = k.MaKhuVuc,
                TenKhuVuc = k.TenKhuVuc
            })
            .ToListAsync(ct);

        return Ok(ApiResponse<List<AdminAreaDto>>.Ok(items, "Lấy danh sách khu vực thành công."));
    }

    [HttpGet("formats")]
    public async Task<ActionResult<ApiResponse<List<AdminFormatDto>>>> GetFormats(CancellationToken ct)
    {
        var items = await _db.DinhDangChieus
            .AsNoTracking()
            .OrderBy(d => d.MaDinhDang)
            .Select(d => new AdminFormatDto
            {
                MaDinhDang = d.MaDinhDang,
                TenDinhDang = d.TenDinhDang,
                PhuThuDinhDang = d.PhuThuDinhDang
            })
            .ToListAsync(ct);

        return Ok(ApiResponse<List<AdminFormatDto>>.Ok(items, "Lấy danh sách định dạng chiếu thành công."));
    }

    // ==================== GENRES ====================

    [HttpGet("genres")]
    public async Task<ActionResult<ApiResponse<List<AdminGenreItemDto>>>> GetGenres(CancellationToken ct)
    {
        var items = await _db.TheLoais
            .AsNoTracking()
            .OrderBy(t => t.MaTheLoai)
            .Select(t => new AdminGenreItemDto
            {
                MaTheLoai = t.MaTheLoai,
                MaCodeTheLoai = t.MaCodeTheLoai,
                TenTheLoai = t.TenTheLoai,
                SoPhim = t.PhimTheLoais.Count
            })
            .ToListAsync(ct);

        return Ok(ApiResponse<List<AdminGenreItemDto>>.Ok(items, "Lấy danh sách thể loại thành công."));
    }

    [HttpPost("genres")]
    public async Task<ActionResult<ApiResponse<AdminGenreItemDto>>> CreateGenre(
        [FromBody] AdminGenreUpsertRequest req,
        CancellationToken ct)
    {
        var code = req.MaCodeTheLoai.Trim().ToUpperInvariant();
        var name = req.TenTheLoai.Trim();

        if (await _db.TheLoais.AnyAsync(t => t.MaCodeTheLoai == code || t.TenTheLoai == name, ct))
        {
            return BadRequest(ApiResponse<AdminGenreItemDto>.Fail("Mã code hoặc tên thể loại đã tồn tại."));
        }

        var entity = new TheLoai
        {
            MaCodeTheLoai = code,
            TenTheLoai = name
        };

        _db.TheLoais.Add(entity);
        await _db.SaveChangesAsync(ct);

        var dto = new AdminGenreItemDto
        {
            MaTheLoai = entity.MaTheLoai,
            MaCodeTheLoai = entity.MaCodeTheLoai,
            TenTheLoai = entity.TenTheLoai,
            SoPhim = 0
        };

        return Ok(ApiResponse<AdminGenreItemDto>.Ok(dto, "Đã thêm thể loại mới."));
    }

    [HttpPut("genres/{id:int}")]
    public async Task<ActionResult<ApiResponse<AdminGenreItemDto>>> UpdateGenre(
        int id,
        [FromBody] AdminGenreUpsertRequest req,
        CancellationToken ct)
    {
        var entity = await _db.TheLoais.FirstOrDefaultAsync(t => t.MaTheLoai == id, ct);
        if (entity is null)
            return NotFound(ApiResponse<AdminGenreItemDto>.Fail("Không tìm thấy thể loại."));

        var code = req.MaCodeTheLoai.Trim().ToUpperInvariant();
        var name = req.TenTheLoai.Trim();

        if (await _db.TheLoais.AnyAsync(t => t.MaTheLoai != id && (t.MaCodeTheLoai == code || t.TenTheLoai == name), ct))
        {
            return BadRequest(ApiResponse<AdminGenreItemDto>.Fail("Mã code hoặc tên thể loại bị trùng với thể loại khác."));
        }

        entity.MaCodeTheLoai = code;
        entity.TenTheLoai = name;
        await _db.SaveChangesAsync(ct);

        var count = await _db.PhimTheLoais.CountAsync(pt => pt.MaTheLoaiNo == id, ct);
        return Ok(ApiResponse<AdminGenreItemDto>.Ok(new AdminGenreItemDto
        {
            MaTheLoai = entity.MaTheLoai,
            MaCodeTheLoai = entity.MaCodeTheLoai,
            TenTheLoai = entity.TenTheLoai,
            SoPhim = count
        }, "Đã cập nhật thể loại."));
    }

    [HttpDelete("genres/{id:int}")]
    public async Task<ActionResult<ApiResponse<bool>>> DeleteGenre(int id, CancellationToken ct)
    {
        var entity = await _db.TheLoais.FirstOrDefaultAsync(t => t.MaTheLoai == id, ct);
        if (entity is null)
            return NotFound(ApiResponse<bool>.Fail("Không tìm thấy thể loại."));

        if (await _db.PhimTheLoais.AnyAsync(pt => pt.MaTheLoaiNo == id, ct))
        {
            return BadRequest(ApiResponse<bool>.Fail("Thể loại đang được gắn cho phim, vui lòng gỡ khỏi phim trước khi xóa."));
        }

        _db.TheLoais.Remove(entity);
        await _db.SaveChangesAsync(ct);
        return Ok(ApiResponse<bool>.Ok(true, "Đã xóa thể loại."));
    }

    // ==================== MOVIES ====================

    [HttpGet("movies")]
    public async Task<ActionResult<ApiResponse<List<AdminMovieItemDto>>>> GetMovies(
        [FromQuery] string? search = null,
        [FromQuery] string? status = null,
        CancellationToken ct = default)
    {
        var query = _db.Phims.AsNoTracking();

        if (!string.IsNullOrWhiteSpace(status))
        {
            var st = status.Trim().ToUpperInvariant();
            query = query.Where(p => p.TrangThaiChieu == st);
        }

        if (!string.IsNullOrWhiteSpace(search))
        {
            var kw = search.Trim().ToLower();
            query = query.Where(p =>
                p.TenPhim.ToLower().Contains(kw)
                || (p.TenGoc != null && p.TenGoc.ToLower().Contains(kw)));
        }

        var items = await query
            .OrderByDescending(p => p.MaPhim)
            .Select(p => new AdminMovieItemDto
            {
                MaPhim = p.MaPhim,
                TenPhim = p.TenPhim,
                TenGoc = p.TenGoc,
                PhanLoaiTuoi = p.PhanLoaiTuoi,
                ThoiLuongPhut = p.ThoiLuongPhut,
                NgayKhoiChieu = p.NgayKhoiChieu,
                NgonNguChinh = p.NgonNguChinh,
                MoTaNoiDung = p.MoTaNoiDung,
                DuongDanPoster = p.DuongDanPoster,
                DuongDanBanner = p.DuongDanBanner,
                DuongDanTrailer = p.DuongDanTrailer,
                DiemDanhGiaTB = p.DiemDanhGiaTB,
                TyLeKhuyenNghi = p.TyLeKhuyenNghi,
                TrangThaiChieu = p.TrangThaiChieu,
                TheLoaiIds = p.PhimTheLoais.Select(pt => pt.MaTheLoaiNo).ToList(),
                TenTheLoais = p.PhimTheLoais.Select(pt => pt.TheLoai.TenTheLoai).ToList(),
                SoSuatChieu = p.SuatChieus.Count
            })
            .ToListAsync(ct);

        return Ok(ApiResponse<List<AdminMovieItemDto>>.Ok(items, "Lấy danh sách phim thành công."));
    }

    [HttpPost("movies")]
    public async Task<ActionResult<ApiResponse<AdminMovieItemDto>>> CreateMovie(
        [FromBody] AdminMovieUpsertRequest req,
        CancellationToken ct)
    {
        var validationError = ValidateMovieRequest(req, out var ageRating, out var status);
        if (validationError is not null)
            return BadRequest(ApiResponse<AdminMovieItemDto>.Fail(validationError));

        var validGenreIds = await ValidateGenreIdsAsync(req.TheLoaiIds, ct);

        var movie = new Phim
        {
            TenPhim = req.TenPhim.Trim(),
            TenGoc = CleanOptional(req.TenGoc),
            PhanLoaiTuoi = ageRating,
            ThoiLuongPhut = req.ThoiLuongPhut,
            NgayKhoiChieu = req.NgayKhoiChieu,
            NgonNguChinh = req.NgonNguChinh.Trim(),
            MoTaNoiDung = CleanOptional(req.MoTaNoiDung),
            DuongDanPoster = CleanOptional(req.DuongDanPoster),
            DuongDanBanner = CleanOptional(req.DuongDanBanner),
            DuongDanTrailer = CleanOptional(req.DuongDanTrailer),
            DiemDanhGiaTB = req.DiemDanhGiaTB,
            TyLeKhuyenNghi = req.TyLeKhuyenNghi,
            TrangThaiChieu = status
        };

        _db.Phims.Add(movie);
        await _db.SaveChangesAsync(ct);

        if (validGenreIds.Count > 0)
        {
            foreach (var gid in validGenreIds)
            {
                _db.PhimTheLoais.Add(new PhimTheLoai { MaPhimNo = movie.MaPhim, MaTheLoaiNo = gid });
            }
            await _db.SaveChangesAsync(ct);
        }

        var dto = await GetMovieDtoByIdAsync(movie.MaPhim, ct);
        return Ok(ApiResponse<AdminMovieItemDto>.Ok(dto!, "Đã thêm phim mới thành công."));
    }

    [HttpPut("movies/{id:int}")]
    public async Task<ActionResult<ApiResponse<AdminMovieItemDto>>> UpdateMovie(
        int id,
        [FromBody] AdminMovieUpsertRequest req,
        CancellationToken ct)
    {
        var movie = await _db.Phims
            .Include(p => p.PhimTheLoais)
            .FirstOrDefaultAsync(p => p.MaPhim == id, ct);

        if (movie is null)
            return NotFound(ApiResponse<AdminMovieItemDto>.Fail("Không tìm thấy phim."));

        var validationError = ValidateMovieRequest(req, out var ageRating, out var status);
        if (validationError is not null)
            return BadRequest(ApiResponse<AdminMovieItemDto>.Fail(validationError));

        var validGenreIds = await ValidateGenreIdsAsync(req.TheLoaiIds, ct);

        movie.TenPhim = req.TenPhim.Trim();
        movie.TenGoc = CleanOptional(req.TenGoc);
        movie.PhanLoaiTuoi = ageRating;
        movie.ThoiLuongPhut = req.ThoiLuongPhut;
        movie.NgayKhoiChieu = req.NgayKhoiChieu;
        movie.NgonNguChinh = req.NgonNguChinh.Trim();
        movie.MoTaNoiDung = CleanOptional(req.MoTaNoiDung);
        movie.DuongDanPoster = CleanOptional(req.DuongDanPoster);
        movie.DuongDanBanner = CleanOptional(req.DuongDanBanner);
        movie.DuongDanTrailer = CleanOptional(req.DuongDanTrailer);
        movie.DiemDanhGiaTB = req.DiemDanhGiaTB;
        movie.TyLeKhuyenNghi = req.TyLeKhuyenNghi;
        movie.TrangThaiChieu = status;

        var toRemove = movie.PhimTheLoais.Where(pt => !validGenreIds.Contains(pt.MaTheLoaiNo)).ToList();
        if (toRemove.Count > 0)
            _db.PhimTheLoais.RemoveRange(toRemove);

        var existingIds = movie.PhimTheLoais.Select(pt => pt.MaTheLoaiNo).ToHashSet();
        foreach (var gid in validGenreIds.Where(g => !existingIds.Contains(g)))
        {
            _db.PhimTheLoais.Add(new PhimTheLoai { MaPhimNo = id, MaTheLoaiNo = gid });
        }

        await _db.SaveChangesAsync(ct);

        var dto = await GetMovieDtoByIdAsync(id, ct);
        return Ok(ApiResponse<AdminMovieItemDto>.Ok(dto!, "Đã cập nhật thông tin phim."));
    }

    [HttpDelete("movies/{id:int}")]
    public async Task<ActionResult<ApiResponse<bool>>> DeleteMovie(int id, CancellationToken ct)
    {
        var movie = await _db.Phims.FirstOrDefaultAsync(p => p.MaPhim == id, ct);
        if (movie is null)
            return NotFound(ApiResponse<bool>.Fail("Không tìm thấy phim."));

        var hasDependencies =
            await _db.SuatChieus.AnyAsync(s => s.MaPhimNo == id, ct)
            || await _db.DanhGiaPhims.AnyAsync(d => d.MaPhimNo == id, ct)
            || await _db.PhimDeCuPhongs.AnyAsync(p => p.MaPhimNo == id, ct)
            || await _db.PhongXemChungs.AnyAsync(p => p.MaPhimNo == id, ct)
            || await _db.TinNhans.AnyAsync(t => t.MaPhimNo == id, ct);

        if (hasDependencies)
        {
            return BadRequest(ApiResponse<bool>.Fail(
                "Phim đã có suất chiếu, đánh giá hoặc liên kết CineTogether/Chat. Vui lòng chuyển trạng thái sang NGUNG_CHIEU thay vì xóa cứng."));
        }

        _db.Phims.Remove(movie);
        await _db.SaveChangesAsync(ct);
        return Ok(ApiResponse<bool>.Ok(true, "Đã xóa phim."));
    }

    // ==================== CINEMAS ====================

    [HttpGet("cinemas")]
    public async Task<ActionResult<ApiResponse<List<AdminCinemaItemDto>>>> GetCinemas(CancellationToken ct)
    {
        var items = await _db.RapChieus
            .AsNoTracking()
            .OrderBy(r => r.MaRapChieu)
            .Select(r => new AdminCinemaItemDto
            {
                MaRapChieu = r.MaRapChieu,
                MaKhuVuc = r.MaKhuVucNo,
                TenKhuVuc = r.KhuVuc.TenKhuVuc,
                TenRap = r.TenRap,
                TenNgan = r.TenNgan,
                NhanBadge = r.NhanBadge,
                DiaChi = r.DiaChi,
                TrangThai = r.TrangThai,
                SoPhongChieu = r.PhongChieus.Count
            })
            .ToListAsync(ct);

        return Ok(ApiResponse<List<AdminCinemaItemDto>>.Ok(items, "Lấy danh sách rạp chiếu thành công."));
    }

    [HttpPost("cinemas")]
    public async Task<ActionResult<ApiResponse<AdminCinemaItemDto>>> CreateCinema(
        [FromBody] AdminCinemaUpsertRequest req,
        CancellationToken ct)
    {
        var status = req.TrangThai.Trim().ToUpperInvariant();
        if (!AllowedCinemaStatuses.Contains(status))
            return BadRequest(ApiResponse<AdminCinemaItemDto>.Fail("Trạng thái rạp phải là HOAT_DONG hoặc TAM_DONG."));

        var area = await _db.KhuVucs.AsNoTracking().FirstOrDefaultAsync(k => k.MaKhuVuc == req.MaKhuVuc, ct);
        if (area is null)
            return BadRequest(ApiResponse<AdminCinemaItemDto>.Fail("Khu vực không tồn tại."));

        var cinema = new RapChieu
        {
            MaKhuVucNo = req.MaKhuVuc,
            TenRap = req.TenRap.Trim(),
            TenNgan = req.TenNgan.Trim(),
            NhanBadge = CleanOptional(req.NhanBadge),
            DiaChi = req.DiaChi.Trim(),
            TrangThai = status
        };

        _db.RapChieus.Add(cinema);
        await _db.SaveChangesAsync(ct);

        return Ok(ApiResponse<AdminCinemaItemDto>.Ok(new AdminCinemaItemDto
        {
            MaRapChieu = cinema.MaRapChieu,
            MaKhuVuc = cinema.MaKhuVucNo,
            TenKhuVuc = area.TenKhuVuc,
            TenRap = cinema.TenRap,
            TenNgan = cinema.TenNgan,
            NhanBadge = cinema.NhanBadge,
            DiaChi = cinema.DiaChi,
            TrangThai = cinema.TrangThai,
            SoPhongChieu = 0
        }, "Đã thêm rạp chiếu mới."));
    }

    [HttpPut("cinemas/{id:int}")]
    public async Task<ActionResult<ApiResponse<AdminCinemaItemDto>>> UpdateCinema(
        int id,
        [FromBody] AdminCinemaUpsertRequest req,
        CancellationToken ct)
    {
        var cinema = await _db.RapChieus.FirstOrDefaultAsync(r => r.MaRapChieu == id, ct);
        if (cinema is null)
            return NotFound(ApiResponse<AdminCinemaItemDto>.Fail("Không tìm thấy rạp chiếu."));

        var status = req.TrangThai.Trim().ToUpperInvariant();
        if (!AllowedCinemaStatuses.Contains(status))
            return BadRequest(ApiResponse<AdminCinemaItemDto>.Fail("Trạng thái rạp phải là HOAT_DONG hoặc TAM_DONG."));

        var area = await _db.KhuVucs.AsNoTracking().FirstOrDefaultAsync(k => k.MaKhuVuc == req.MaKhuVuc, ct);
        if (area is null)
            return BadRequest(ApiResponse<AdminCinemaItemDto>.Fail("Khu vực không tồn tại."));

        cinema.MaKhuVucNo = req.MaKhuVuc;
        cinema.TenRap = req.TenRap.Trim();
        cinema.TenNgan = req.TenNgan.Trim();
        cinema.NhanBadge = CleanOptional(req.NhanBadge);
        cinema.DiaChi = req.DiaChi.Trim();
        cinema.TrangThai = status;
        await _db.SaveChangesAsync(ct);

        var roomCount = await _db.PhongChieus.CountAsync(p => p.MaRapChieuNo == id, ct);
        return Ok(ApiResponse<AdminCinemaItemDto>.Ok(new AdminCinemaItemDto
        {
            MaRapChieu = cinema.MaRapChieu,
            MaKhuVuc = cinema.MaKhuVucNo,
            TenKhuVuc = area.TenKhuVuc,
            TenRap = cinema.TenRap,
            TenNgan = cinema.TenNgan,
            NhanBadge = cinema.NhanBadge,
            DiaChi = cinema.DiaChi,
            TrangThai = cinema.TrangThai,
            SoPhongChieu = roomCount
        }, "Đã cập nhật rạp chiếu."));
    }

    [HttpDelete("cinemas/{id:int}")]
    public async Task<ActionResult<ApiResponse<bool>>> DeleteCinema(int id, CancellationToken ct)
    {
        var cinema = await _db.RapChieus.FirstOrDefaultAsync(r => r.MaRapChieu == id, ct);
        if (cinema is null)
            return NotFound(ApiResponse<bool>.Fail("Không tìm thấy rạp chiếu."));

        var hasDependencies =
            await _db.PhongChieus.AnyAsync(p => p.MaRapChieuNo == id, ct)
            || await _db.DanhGiaPhims.AnyAsync(d => d.MaRapChieuNo == id, ct)
            || await _db.PhongXemChungs.AnyAsync(p => p.MaRapChieuNo == id, ct);

        if (hasDependencies)
        {
            return BadRequest(ApiResponse<bool>.Fail(
                "Rạp đang có phòng chiếu hoặc dữ liệu liên quan. Vui lòng chuyển sang TAM_DONG thay vì xóa cứng."));
        }

        _db.RapChieus.Remove(cinema);
        await _db.SaveChangesAsync(ct);
        return Ok(ApiResponse<bool>.Ok(true, "Đã xóa rạp chiếu."));
    }

    // ==================== SCREENING ROOMS ====================

    [HttpGet("screening-rooms")]
    public async Task<ActionResult<ApiResponse<List<AdminScreeningRoomItemDto>>>> GetScreeningRooms(
        [FromQuery] int? cinemaId = null,
        CancellationToken ct = default)
    {
        var query = _db.PhongChieus.AsNoTracking();
        if (cinemaId.HasValue)
            query = query.Where(p => p.MaRapChieuNo == cinemaId.Value);

        var items = await query
            .OrderBy(p => p.MaRapChieuNo)
            .ThenBy(p => p.TenPhong)
            .Select(p => new AdminScreeningRoomItemDto
            {
                MaPhongChieu = p.MaPhongChieu,
                MaRapChieu = p.MaRapChieuNo,
                TenRap = p.RapChieu.TenRap,
                MaDinhDang = p.MaDinhDangNo,
                TenDinhDang = p.DinhDangChieu.TenDinhDang,
                TenPhong = p.TenPhong,
                Tang = p.Tang,
                TrangThai = p.TrangThai,
                SoGhe = p.GheNgois.Count,
                SoSuatChieu = p.SuatChieus.Count
            })
            .ToListAsync(ct);

        return Ok(ApiResponse<List<AdminScreeningRoomItemDto>>.Ok(items, "Lấy danh sách phòng chiếu thành công."));
    }

    [HttpPost("screening-rooms")]
    public async Task<ActionResult<ApiResponse<AdminScreeningRoomItemDto>>> CreateScreeningRoom(
        [FromBody] AdminScreeningRoomUpsertRequest req,
        CancellationToken ct)
    {
        var status = req.TrangThai.Trim().ToUpperInvariant();
        if (!AllowedRoomStatuses.Contains(status))
            return BadRequest(ApiResponse<AdminScreeningRoomItemDto>.Fail("Trạng thái phòng phải là HOAT_DONG hoặc BAO_TRI."));

        var cinema = await _db.RapChieus.AsNoTracking().FirstOrDefaultAsync(r => r.MaRapChieu == req.MaRapChieu, ct);
        if (cinema is null)
            return BadRequest(ApiResponse<AdminScreeningRoomItemDto>.Fail("Rạp chiếu không tồn tại."));

        var format = await _db.DinhDangChieus.AsNoTracking().FirstOrDefaultAsync(d => d.MaDinhDang == req.MaDinhDang, ct);
        if (format is null)
            return BadRequest(ApiResponse<AdminScreeningRoomItemDto>.Fail("Định dạng chiếu không tồn tại."));

        var roomName = req.TenPhong.Trim();
        if (await _db.PhongChieus.AnyAsync(p => p.MaRapChieuNo == req.MaRapChieu && p.TenPhong == roomName, ct))
            return BadRequest(ApiResponse<AdminScreeningRoomItemDto>.Fail("Tên phòng đã tồn tại trong rạp này."));

        var room = new PhongChieu
        {
            MaRapChieuNo = req.MaRapChieu,
            MaDinhDangNo = req.MaDinhDang,
            TenPhong = roomName,
            Tang = CleanOptional(req.Tang),
            TrangThai = status
        };

        _db.PhongChieus.Add(room);
        await _db.SaveChangesAsync(ct);

        return Ok(ApiResponse<AdminScreeningRoomItemDto>.Ok(new AdminScreeningRoomItemDto
        {
            MaPhongChieu = room.MaPhongChieu,
            MaRapChieu = room.MaRapChieuNo,
            TenRap = cinema.TenRap,
            MaDinhDang = room.MaDinhDangNo,
            TenDinhDang = format.TenDinhDang,
            TenPhong = room.TenPhong,
            Tang = room.Tang,
            TrangThai = room.TrangThai,
            SoGhe = 0,
            SoSuatChieu = 0
        }, "Đã thêm phòng chiếu mới."));
    }

    [HttpPut("screening-rooms/{id:int}")]
    public async Task<ActionResult<ApiResponse<AdminScreeningRoomItemDto>>> UpdateScreeningRoom(
        int id,
        [FromBody] AdminScreeningRoomUpsertRequest req,
        CancellationToken ct)
    {
        var room = await _db.PhongChieus.FirstOrDefaultAsync(p => p.MaPhongChieu == id, ct);
        if (room is null)
            return NotFound(ApiResponse<AdminScreeningRoomItemDto>.Fail("Không tìm thấy phòng chiếu."));

        var status = req.TrangThai.Trim().ToUpperInvariant();
        if (!AllowedRoomStatuses.Contains(status))
            return BadRequest(ApiResponse<AdminScreeningRoomItemDto>.Fail("Trạng thái phòng phải là HOAT_DONG hoặc BAO_TRI."));

        var cinema = await _db.RapChieus.AsNoTracking().FirstOrDefaultAsync(r => r.MaRapChieu == req.MaRapChieu, ct);
        if (cinema is null)
            return BadRequest(ApiResponse<AdminScreeningRoomItemDto>.Fail("Rạp chiếu không tồn tại."));

        var format = await _db.DinhDangChieus.AsNoTracking().FirstOrDefaultAsync(d => d.MaDinhDang == req.MaDinhDang, ct);
        if (format is null)
            return BadRequest(ApiResponse<AdminScreeningRoomItemDto>.Fail("Định dạng chiếu không tồn tại."));

        var roomName = req.TenPhong.Trim();
        if (await _db.PhongChieus.AnyAsync(p => p.MaPhongChieu != id && p.MaRapChieuNo == req.MaRapChieu && p.TenPhong == roomName, ct))
            return BadRequest(ApiResponse<AdminScreeningRoomItemDto>.Fail("Tên phòng bị trùng trong rạp này."));

        room.MaRapChieuNo = req.MaRapChieu;
        room.MaDinhDangNo = req.MaDinhDang;
        room.TenPhong = roomName;
        room.Tang = CleanOptional(req.Tang);
        room.TrangThai = status;
        await _db.SaveChangesAsync(ct);

        var seatCount = await _db.GheNgois.CountAsync(g => g.MaPhongChieuNo == id, ct);
        var showtimeCount = await _db.SuatChieus.CountAsync(s => s.MaPhongChieuNo == id, ct);

        return Ok(ApiResponse<AdminScreeningRoomItemDto>.Ok(new AdminScreeningRoomItemDto
        {
            MaPhongChieu = room.MaPhongChieu,
            MaRapChieu = room.MaRapChieuNo,
            TenRap = cinema.TenRap,
            MaDinhDang = room.MaDinhDangNo,
            TenDinhDang = format.TenDinhDang,
            TenPhong = room.TenPhong,
            Tang = room.Tang,
            TrangThai = room.TrangThai,
            SoGhe = seatCount,
            SoSuatChieu = showtimeCount
        }, "Đã cập nhật phòng chiếu."));
    }

    [HttpDelete("screening-rooms/{id:int}")]
    public async Task<ActionResult<ApiResponse<bool>>> DeleteScreeningRoom(int id, CancellationToken ct)
    {
        var room = await _db.PhongChieus.FirstOrDefaultAsync(p => p.MaPhongChieu == id, ct);
        if (room is null)
            return NotFound(ApiResponse<bool>.Fail("Không tìm thấy phòng chiếu."));

        var hasDependencies =
            await _db.SuatChieus.AnyAsync(s => s.MaPhongChieuNo == id, ct)
            || await _db.GheNgois.AnyAsync(g => g.MaPhongChieuNo == id && g.ChiTietVeGhes.Any(), ct);

        if (hasDependencies)
        {
            return BadRequest(ApiResponse<bool>.Fail(
                "Phòng chiếu đã có suất chiếu hoặc lịch sử vé. Vui lòng chuyển trạng thái sang BAO_TRI thay vì xóa cứng."));
        }

        _db.PhongChieus.Remove(room);
        await _db.SaveChangesAsync(ct);
        return Ok(ApiResponse<bool>.Ok(true, "Đã xóa phòng chiếu."));
    }

    // ==================== SHOWTIMES ====================

    [HttpGet("showtimes")]
    public async Task<ActionResult<ApiResponse<List<AdminShowtimeItemDto>>>> GetShowtimes(
        [FromQuery] int? movieId = null,
        [FromQuery] int? cinemaId = null,
        [FromQuery] DateOnly? date = null,
        CancellationToken ct = default)
    {
        var query = _db.SuatChieus.AsNoTracking();

        if (movieId.HasValue)
            query = query.Where(s => s.MaPhimNo == movieId.Value);
        if (cinemaId.HasValue)
            query = query.Where(s => s.PhongChieu.MaRapChieuNo == cinemaId.Value);
        if (date.HasValue)
            query = query.Where(s => s.NgayChieu == date.Value);

        var items = await query
            .OrderByDescending(s => s.NgayChieu)
            .ThenBy(s => s.GioBatDau)
            .Take(200)
            .Select(s => new AdminShowtimeItemDto
            {
                MaSuatChieu = s.MaSuatChieu,
                MaPhim = s.MaPhimNo,
                TenPhim = s.Phim.TenPhim,
                MaPhongChieu = s.MaPhongChieuNo,
                TenPhong = s.PhongChieu.TenPhong,
                MaRapChieu = s.PhongChieu.MaRapChieuNo,
                TenRap = s.PhongChieu.RapChieu.TenRap,
                TenDinhDang = s.PhongChieu.DinhDangChieu.TenDinhDang,
                NgayChieu = s.NgayChieu,
                GioBatDau = s.GioBatDau,
                GioKetThuc = s.GioKetThuc,
                NgonNguChieu = s.NgonNguChieu,
                GiaVeCoBan = s.GiaVeCoBan,
                GhiChu = s.GhiChu,
                TrangThai = s.TrangThai,
                SoVeDaDat = s.DonDatVes.Count(d => d.TrangThaiVe != "DA_HUY")
            })
            .ToListAsync(ct);

        return Ok(ApiResponse<List<AdminShowtimeItemDto>>.Ok(items, "Lấy danh sách suất chiếu thành công."));
    }

    [HttpPost("showtimes")]
    public async Task<ActionResult<ApiResponse<AdminShowtimeItemDto>>> CreateShowtime(
        [FromBody] AdminShowtimeUpsertRequest req,
        CancellationToken ct)
    {
        var status = req.TrangThai.Trim().ToUpperInvariant();
        if (!AllowedShowtimeStatuses.Contains(status))
            return BadRequest(ApiResponse<AdminShowtimeItemDto>.Fail("Trạng thái suất chiếu phải là MO_BAN, DA_CHIEU hoặc HUY."));

        if (req.GiaVeCoBan <= 0)
            return BadRequest(ApiResponse<AdminShowtimeItemDto>.Fail("Giá vé cơ bản phải lớn hơn 0."));

        var movie = await _db.Phims.AsNoTracking().FirstOrDefaultAsync(p => p.MaPhim == req.MaPhim, ct);
        if (movie is null)
            return BadRequest(ApiResponse<AdminShowtimeItemDto>.Fail("Phim không tồn tại."));

        var roomExists = await _db.PhongChieus.AnyAsync(p => p.MaPhongChieu == req.MaPhongChieu, ct);
        if (!roomExists)
            return BadRequest(ApiResponse<AdminShowtimeItemDto>.Fail("Phòng chiếu không tồn tại."));

        if (await _db.SuatChieus.AnyAsync(s =>
            s.MaPhongChieuNo == req.MaPhongChieu
            && s.NgayChieu == req.NgayChieu
            && s.GioBatDau == req.GioBatDau, ct))
        {
            return BadRequest(ApiResponse<AdminShowtimeItemDto>.Fail("Phòng chiếu này đã có suất chiếu trùng ngày và giờ bắt đầu."));
        }

        var endTime = req.GioKetThuc ?? req.GioBatDau.AddMinutes(movie.ThoiLuongPhut);

        var showtime = new SuatChieu
        {
            MaPhimNo = req.MaPhim,
            MaPhongChieuNo = req.MaPhongChieu,
            NgayChieu = req.NgayChieu,
            GioBatDau = req.GioBatDau,
            GioKetThuc = endTime,
            NgonNguChieu = req.NgonNguChieu.Trim(),
            GiaVeCoBan = req.GiaVeCoBan,
            GhiChu = CleanOptional(req.GhiChu),
            TrangThai = status
        };

        _db.SuatChieus.Add(showtime);
        await _db.SaveChangesAsync(ct);

        var dto = await GetShowtimeDtoByIdAsync(showtime.MaSuatChieu, ct);
        return Ok(ApiResponse<AdminShowtimeItemDto>.Ok(dto!, "Đã tạo suất chiếu mới."));
    }

    [HttpPut("showtimes/{id:int}")]
    public async Task<ActionResult<ApiResponse<AdminShowtimeItemDto>>> UpdateShowtime(
        int id,
        [FromBody] AdminShowtimeUpsertRequest req,
        CancellationToken ct)
    {
        var showtime = await _db.SuatChieus.FirstOrDefaultAsync(s => s.MaSuatChieu == id, ct);
        if (showtime is null)
            return NotFound(ApiResponse<AdminShowtimeItemDto>.Fail("Không tìm thấy suất chiếu."));

        var status = req.TrangThai.Trim().ToUpperInvariant();
        if (!AllowedShowtimeStatuses.Contains(status))
            return BadRequest(ApiResponse<AdminShowtimeItemDto>.Fail("Trạng thái suất chiếu phải là MO_BAN, DA_CHIEU hoặc HUY."));

        if (req.GiaVeCoBan <= 0)
            return BadRequest(ApiResponse<AdminShowtimeItemDto>.Fail("Giá vé cơ bản phải lớn hơn 0."));

        var movie = await _db.Phims.AsNoTracking().FirstOrDefaultAsync(p => p.MaPhim == req.MaPhim, ct);
        if (movie is null)
            return BadRequest(ApiResponse<AdminShowtimeItemDto>.Fail("Phim không tồn tại."));

        var roomExists = await _db.PhongChieus.AnyAsync(p => p.MaPhongChieu == req.MaPhongChieu, ct);
        if (!roomExists)
            return BadRequest(ApiResponse<AdminShowtimeItemDto>.Fail("Phòng chiếu không tồn tại."));

        if (await _db.SuatChieus.AnyAsync(s =>
            s.MaSuatChieu != id
            && s.MaPhongChieuNo == req.MaPhongChieu
            && s.NgayChieu == req.NgayChieu
            && s.GioBatDau == req.GioBatDau, ct))
        {
            return BadRequest(ApiResponse<AdminShowtimeItemDto>.Fail("Trùng suất chiếu cùng phòng, ngày và giờ bắt đầu."));
        }

        showtime.MaPhimNo = req.MaPhim;
        showtime.MaPhongChieuNo = req.MaPhongChieu;
        showtime.NgayChieu = req.NgayChieu;
        showtime.GioBatDau = req.GioBatDau;
        showtime.GioKetThuc = req.GioKetThuc ?? req.GioBatDau.AddMinutes(movie.ThoiLuongPhut);
        showtime.NgonNguChieu = req.NgonNguChieu.Trim();
        showtime.GiaVeCoBan = req.GiaVeCoBan;
        showtime.GhiChu = CleanOptional(req.GhiChu);
        showtime.TrangThai = status;

        await _db.SaveChangesAsync(ct);

        var dto = await GetShowtimeDtoByIdAsync(id, ct);
        return Ok(ApiResponse<AdminShowtimeItemDto>.Ok(dto!, "Đã cập nhật suất chiếu."));
    }

    [HttpDelete("showtimes/{id:int}")]
    public async Task<ActionResult<ApiResponse<bool>>> DeleteShowtime(int id, CancellationToken ct)
    {
        var showtime = await _db.SuatChieus.FirstOrDefaultAsync(s => s.MaSuatChieu == id, ct);
        if (showtime is null)
            return NotFound(ApiResponse<bool>.Fail("Không tìm thấy suất chiếu."));

        if (await _db.DonDatVes.AnyAsync(d => d.MaSuatChieuNo == id, ct))
        {
            return BadRequest(ApiResponse<bool>.Fail(
                "Suất chiếu đã có đơn đặt vé. Vui lòng chuyển trạng thái sang HUY thay vì xóa cứng."));
        }

        _db.SuatChieus.Remove(showtime);
        await _db.SaveChangesAsync(ct);
        return Ok(ApiResponse<bool>.Ok(true, "Đã xóa suất chiếu."));
    }

    // ==================== HELPERS ====================

    private static string? CleanOptional(string? value) =>
        string.IsNullOrWhiteSpace(value) ? null : value.Trim();

    private static string? ValidateMovieRequest(
        AdminMovieUpsertRequest req,
        out string ageRating,
        out string status)
    {
        ageRating = req.PhanLoaiTuoi.Trim().ToUpperInvariant();
        status = req.TrangThaiChieu.Trim().ToUpperInvariant();

        if (!AllowedAgeRatings.Contains(ageRating))
            return "Phân loại tuổi phải thuộc: P, K, T13, T16, T18.";
        if (!AllowedMovieStatuses.Contains(status))
            return "Trạng thái chiếu phải thuộc: DANG_CHIEU, SAP_CHIEU, NGUNG_CHIEU.";
        if (req.ThoiLuongPhut <= 0)
            return "Thời lượng phim phải lớn hơn 0.";
        return null;
    }

    private async Task<List<int>> ValidateGenreIdsAsync(List<int>? genreIds, CancellationToken ct)
    {
        if (genreIds is null || genreIds.Count == 0)
            return new List<int>();

        var distinct = genreIds.Where(x => x > 0).Distinct().ToList();
        if (distinct.Count == 0)
            return new List<int>();

        return await _db.TheLoais
            .AsNoTracking()
            .Where(t => distinct.Contains(t.MaTheLoai))
            .Select(t => t.MaTheLoai)
            .ToListAsync(ct);
    }

    private Task<AdminMovieItemDto?> GetMovieDtoByIdAsync(int id, CancellationToken ct)
    {
        return _db.Phims
            .AsNoTracking()
            .Where(p => p.MaPhim == id)
            .Select(p => new AdminMovieItemDto
            {
                MaPhim = p.MaPhim,
                TenPhim = p.TenPhim,
                TenGoc = p.TenGoc,
                PhanLoaiTuoi = p.PhanLoaiTuoi,
                ThoiLuongPhut = p.ThoiLuongPhut,
                NgayKhoiChieu = p.NgayKhoiChieu,
                NgonNguChinh = p.NgonNguChinh,
                MoTaNoiDung = p.MoTaNoiDung,
                DuongDanPoster = p.DuongDanPoster,
                DuongDanBanner = p.DuongDanBanner,
                DuongDanTrailer = p.DuongDanTrailer,
                DiemDanhGiaTB = p.DiemDanhGiaTB,
                TyLeKhuyenNghi = p.TyLeKhuyenNghi,
                TrangThaiChieu = p.TrangThaiChieu,
                TheLoaiIds = p.PhimTheLoais.Select(pt => pt.MaTheLoaiNo).ToList(),
                TenTheLoais = p.PhimTheLoais.Select(pt => pt.TheLoai.TenTheLoai).ToList(),
                SoSuatChieu = p.SuatChieus.Count
            })
            .FirstOrDefaultAsync(ct);
    }

    private Task<AdminShowtimeItemDto?> GetShowtimeDtoByIdAsync(int id, CancellationToken ct)
    {
        return _db.SuatChieus
            .AsNoTracking()
            .Where(s => s.MaSuatChieu == id)
            .Select(s => new AdminShowtimeItemDto
            {
                MaSuatChieu = s.MaSuatChieu,
                MaPhim = s.MaPhimNo,
                TenPhim = s.Phim.TenPhim,
                MaPhongChieu = s.MaPhongChieuNo,
                TenPhong = s.PhongChieu.TenPhong,
                MaRapChieu = s.PhongChieu.MaRapChieuNo,
                TenRap = s.PhongChieu.RapChieu.TenRap,
                TenDinhDang = s.PhongChieu.DinhDangChieu.TenDinhDang,
                NgayChieu = s.NgayChieu,
                GioBatDau = s.GioBatDau,
                GioKetThuc = s.GioKetThuc,
                NgonNguChieu = s.NgonNguChieu,
                GiaVeCoBan = s.GiaVeCoBan,
                GhiChu = s.GhiChu,
                TrangThai = s.TrangThai,
                SoVeDaDat = s.DonDatVes.Count(d => d.TrangThaiVe != "DA_HUY")
            })
            .FirstOrDefaultAsync(ct);
    }
}