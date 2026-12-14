using System.Security.Claims;
using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.Catalog;
using CineNow.WebAPI.DTOs.Common;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Controllers;

[ApiController]
[Route("api/[controller]")]
public class MoviesController : ControllerBase
{
    private readonly CineNowDbContext _db;

    public MoviesController(CineNowDbContext db)
    {
        _db = db;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<List<MovieListItemDto>>>> GetMovies(
        [FromQuery] string? status,
        [FromQuery] int? genreId,
        [FromQuery] string? search,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        var remindedIds = userId.HasValue
            ? (await _db.NhacNhoPhims
                .AsNoTracking()
                .Where(n => n.MaNguoiDungNo == userId.Value)
                .Select(n => n.MaPhimNo)
                .ToListAsync(cancellationToken)).ToHashSet()
            : new HashSet<int>();

        var query = _db.Phims.AsNoTracking().AsSplitQuery().AsQueryable();

        if (!string.IsNullOrWhiteSpace(status))
        {
            query = query.Where(p => p.TrangThaiChieu == status.Trim());
        }

        if (genreId.HasValue)
        {
            query = query.Where(p => p.PhimTheLoais.Any(pt => pt.MaTheLoaiNo == genreId.Value));
        }

        if (!string.IsNullOrWhiteSpace(search))
        {
            var term = search.Trim();
            query = query.Where(p => p.TenPhim.Contains(term) || (p.TenGoc != null && p.TenGoc.Contains(term)));
        }

        var movies = await query
            .OrderByDescending(p => p.NgayKhoiChieu)
            .ThenBy(p => p.MaPhim)
            .Select(p => new MovieListItemDto
            {
                MaPhim = p.MaPhim,
                TenPhim = p.TenPhim,
                TenGoc = p.TenGoc,
                PhanLoaiTuoi = p.PhanLoaiTuoi,
                ThoiLuongPhut = p.ThoiLuongPhut,
                NgayKhoiChieu = p.NgayKhoiChieu,
                NgonNguChinh = p.NgonNguChinh,
                DuongDanPoster = p.DuongDanPoster,
                DiemDanhGiaTB = p.DiemDanhGiaTB,
                TyLeKhuyenNghi = p.TyLeKhuyenNghi,
                TrangThaiChieu = p.TrangThaiChieu,
                TheLoais = p.PhimTheLoais.Select(pt => pt.TheLoai.TenTheLoai).ToList(),
                DinhDangs = p.SuatChieus
                    .Where(s => s.TrangThai == "MO_BAN")
                    .Select(s => s.PhongChieu.DinhDangChieu.TenDinhDang)
                    .Distinct()
                    .ToList()
            })
            .ToListAsync(cancellationToken);

        foreach (var movie in movies)
        {
            movie.DaBatNhacNho = remindedIds.Contains(movie.MaPhim);
        }

        return Ok(ApiResponse<List<MovieListItemDto>>.Ok(movies));
    }

    [HttpGet("{id:int}")]
    public async Task<ActionResult<ApiResponse<MovieDetailDto>>> GetMovieById(
        int id,
        CancellationToken cancellationToken)
    {
        var userId = GetCurrentUserId();
        var isReminded = userId.HasValue && await _db.NhacNhoPhims
            .AsNoTracking()
            .AnyAsync(n => n.MaNguoiDungNo == userId.Value && n.MaPhimNo == id, cancellationToken);

        var movie = await _db.Phims
            .AsNoTracking()
            .AsSplitQuery()
            .Where(p => p.MaPhim == id)
            .Select(p => new MovieDetailDto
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
                TheLoais = p.PhimTheLoais.Select(pt => pt.TheLoai.TenTheLoai).ToList(),
                DinhDangs = p.SuatChieus
                    .Where(s => s.TrangThai == "MO_BAN")
                    .Select(s => s.PhongChieu.DinhDangChieu.TenDinhDang)
                    .Distinct()
                    .ToList(),
                GiaThapNhat = p.SuatChieus
                    .Where(s => s.TrangThai == "MO_BAN")
                    .Select(s => (decimal?)s.GiaVeCoBan)
                    .Min(),
                TongLuotDanhGia = p.DanhGiaPhims.Count(d => d.TrangThaiHienThi),
                NgheSis = p.PhimNgheSis.Select(pn => new MovieArtistDto
                {
                    MaNgheSi = pn.MaNgheSiNo,
                    HoTen = pn.NgheSi.HoTen,
                    AnhDaiDien = pn.NgheSi.AnhDaiDien,
                    VaiTro = pn.VaiTro
                }).ToList(),
                DanhGias = p.DanhGiaPhims
                    .Where(d => d.TrangThaiHienThi)
                    .OrderByDescending(d => d.NgayDanhGia)
                    .Select(d => new MovieReviewDto
                    {
                        MaDanhGia = d.MaDanhGia,
                        TenNguoiDung = d.NguoiDung.HoTen,
                        TenRap = d.RapChieu != null ? d.RapChieu.TenNgan : "CineNow",
                        DiemSo = d.DiemSo,
                        CoKhuyenNghi = d.CoKhuyenNghi,
                        NoiDung = d.NoiDung,
                        NgayDanhGia = d.NgayDanhGia
                    }).ToList()
            })
            .FirstOrDefaultAsync(cancellationToken);

        if (movie is null)
        {
            return NotFound(ApiResponse<MovieDetailDto>.Fail("Không tìm thấy phim."));
        }

        movie.DaBatNhacNho = isReminded;
        return Ok(ApiResponse<MovieDetailDto>.Ok(movie));
    }

    private int? GetCurrentUserId()
    {
        var raw = User.FindFirstValue(ClaimTypes.NameIdentifier);
        return int.TryParse(raw, out var id) ? id : null;
    }
}

[ApiController]
[Route("api/[controller]")]
public class GenresController : ControllerBase
{
    private readonly CineNowDbContext _db;

    public GenresController(CineNowDbContext db)
    {
        _db = db;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<List<GenreDto>>>> GetGenres(CancellationToken cancellationToken)
    {
        var genres = await _db.TheLoais
            .AsNoTracking()
            .OrderBy(t => t.MaTheLoai)
            .Select(t => new GenreDto
            {
                MaTheLoai = t.MaTheLoai,
                MaCodeTheLoai = t.MaCodeTheLoai,
                TenTheLoai = t.TenTheLoai
            })
            .ToListAsync(cancellationToken);

        return Ok(ApiResponse<List<GenreDto>>.Ok(genres));
    }
}

[ApiController]
[Route("api/[controller]")]
public class CinemasController : ControllerBase
{
    private readonly CineNowDbContext _db;

    public CinemasController(CineNowDbContext db)
    {
        _db = db;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<List<CinemaDto>>>> GetCinemas(
        [FromQuery] int? khuVucId,
        CancellationToken cancellationToken)
    {
        var query = _db.RapChieus.AsNoTracking().AsQueryable();

        if (khuVucId.HasValue)
        {
            query = query.Where(r => r.MaKhuVucNo == khuVucId.Value);
        }

        var cinemas = await query
            .OrderBy(r => r.MaRapChieu)
            .Select(r => new CinemaDto
            {
                MaRapChieu = r.MaRapChieu,
                MaKhuVuc = r.MaKhuVucNo,
                TenKhuVuc = r.KhuVuc.TenKhuVuc,
                TenRap = r.TenRap,
                TenNgan = r.TenNgan,
                NhanBadge = r.NhanBadge,
                DiaChi = r.DiaChi,
                TrangThai = r.TrangThai
            })
            .ToListAsync(cancellationToken);

        return Ok(ApiResponse<List<CinemaDto>>.Ok(cinemas));
    }

    [HttpGet("{id:int}/rooms")]
    public async Task<ActionResult<ApiResponse<List<RoomDto>>>> GetRoomsByCinema(
        int id,
        CancellationToken cancellationToken)
    {
        var cinemaExists = await _db.RapChieus.AnyAsync(r => r.MaRapChieu == id, cancellationToken);
        if (!cinemaExists)
        {
            return NotFound(ApiResponse<List<RoomDto>>.Fail("Không tìm thấy rạp chiếu."));
        }

        var rooms = await _db.PhongChieus
            .AsNoTracking()
            .Where(p => p.MaRapChieuNo == id)
            .OrderBy(p => p.MaPhongChieu)
            .Select(p => new RoomDto
            {
                MaPhongChieu = p.MaPhongChieu,
                MaRapChieu = p.MaRapChieuNo,
                MaDinhDang = p.MaDinhDangNo,
                TenDinhDang = p.DinhDangChieu.TenDinhDang,
                PhuThuDinhDang = p.DinhDangChieu.PhuThuDinhDang,
                TenPhong = p.TenPhong,
                Tang = p.Tang,
                TrangThai = p.TrangThai
            })
            .ToListAsync(cancellationToken);

        return Ok(ApiResponse<List<RoomDto>>.Ok(rooms));
    }
}

[ApiController]
[Route("api/[controller]")]
public class ShowtimesController : ControllerBase
{
    private readonly CineNowDbContext _db;

    public ShowtimesController(CineNowDbContext db)
    {
        _db = db;
    }

    [HttpGet]
    public async Task<ActionResult<ApiResponse<List<ShowtimeDto>>>> GetShowtimes(
        [FromQuery] int? movieId,
        [FromQuery] int? cinemaId,
        [FromQuery] DateOnly? date,
        CancellationToken cancellationToken)
    {
        var query = _db.SuatChieus.AsNoTracking().AsQueryable();

        if (movieId.HasValue)
        {
            query = query.Where(s => s.MaPhimNo == movieId.Value);
        }

        if (cinemaId.HasValue)
        {
            query = query.Where(s => s.PhongChieu.MaRapChieuNo == cinemaId.Value);
        }

        if (date.HasValue)
        {
            query = query.Where(s => s.NgayChieu == date.Value);
        }

        var showtimes = await query
            .OrderBy(s => s.NgayChieu)
            .ThenBy(s => s.GioBatDau)
            .Select(s => new ShowtimeDto
            {
                MaSuatChieu = s.MaSuatChieu,
                MaPhim = s.MaPhimNo,
                TenPhim = s.Phim.TenPhim,
                MaRapChieu = s.PhongChieu.MaRapChieuNo,
                TenRap = s.PhongChieu.RapChieu.TenRap,
                MaPhongChieu = s.MaPhongChieuNo,
                TenPhong = s.PhongChieu.TenPhong,
                TenDinhDang = s.PhongChieu.DinhDangChieu.TenDinhDang,
                NgayChieu = s.NgayChieu,
                GioBatDau = s.GioBatDau,
                GioKetThuc = s.GioKetThuc,
                NgonNguChieu = s.NgonNguChieu,
                GiaVeCoBan = s.GiaVeCoBan,
                GhiChu = s.GhiChu,
                TrangThai = s.TrangThai
            })
            .ToListAsync(cancellationToken);

        return Ok(ApiResponse<List<ShowtimeDto>>.Ok(showtimes));
    }
}