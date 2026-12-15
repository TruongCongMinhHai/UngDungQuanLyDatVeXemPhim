using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.Home;
using CineNow.WebAPI.Models;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Services;

public class HomeService
{
    private readonly CineNowDbContext _db;
    private readonly NotificationService _notificationService;

    public HomeService(CineNowDbContext db, NotificationService notificationService)
    {
        _db = db;
        _notificationService = notificationService;
    }

    public async Task<HomeResponseDto> GetHomeAsync(
        int? khuVucId,
        int? currentUserId,
        CancellationToken cancellationToken = default)
    {
        var areas = await _db.KhuVucs
            .AsNoTracking()
            .OrderBy(k => k.MaKhuVuc)
            .Select(k => new HomeAreaDto
            {
                MaKhuVuc = k.MaKhuVuc,
                TenKhuVuc = k.TenKhuVuc
            })
            .ToListAsync(cancellationToken);

        var selectedArea = khuVucId.HasValue
            ? areas.FirstOrDefault(a => a.MaKhuVuc == khuVucId.Value) ?? areas.FirstOrDefault()
            : areas.FirstOrDefault();

        int unreadCount = 0;
        int? prefMoodId = null;
        int? prefGroupId = null;
        var prefGenreIds = new HashSet<int>();
        var remindedMovieIds = new HashSet<int>();

        if (currentUserId.HasValue)
        {
            var userId = currentUserId.Value;

            unreadCount = await _notificationService.CountUnreadAsync(userId, cancellationToken);

            var profilePref = await _db.HoSoSoThiches
                .AsNoTracking()
                .FirstOrDefaultAsync(h => h.MaNguoiDungNo == userId, cancellationToken);

            if (profilePref is not null)
            {
                prefMoodId = profilePref.MaTamTrangNo;
                prefGroupId = profilePref.MaQuyMoNo;
            }

            prefGenreIds = (await _db.SoThichTheLoais
                .AsNoTracking()
                .Where(s => s.MaNguoiDungNo == userId)
                .Select(s => s.MaTheLoaiNo)
                .ToListAsync(cancellationToken)).ToHashSet();

            remindedMovieIds = (await _db.NhacNhoPhims
                .AsNoTracking()
                .Where(n => n.MaNguoiDungNo == userId)
                .Select(n => n.MaPhimNo)
                .ToListAsync(cancellationToken)).ToHashSet();
        }

        var nowShowing = await _db.Phims
            .AsNoTracking()
            .AsSplitQuery()
            .Where(p => p.TrangThaiChieu == "DANG_CHIEU")
            .Select(p => new
            {
                p.MaPhim,
                p.TenPhim,
                p.PhanLoaiTuoi,
                p.ThoiLuongPhut,
                p.NgonNguChinh,
                p.DuongDanPoster,
                p.DiemDanhGiaTB,
                p.TyLeKhuyenNghi,
                Genres = p.PhimTheLoais.Select(pt => new { pt.MaTheLoaiNo, pt.TheLoai.TenTheLoai }).ToList(),
                Moods = p.PhimTamTrangs.Select(pm => new { pm.MaTamTrangNo, pm.TamTrang.TenTamTrang }).ToList(),
                Groups = p.PhimQuyMoNhoms.Select(pq => new { pq.MaQuyMoNo, pq.QuyMoNhom.TenQuyMo }).ToList(),
                Showtimes = p.SuatChieus
                    .Where(s => s.TrangThai == "MO_BAN")
                    .Select(s => new
                    {
                        s.GiaVeCoBan,
                        s.PhongChieu.RapChieu.MaKhuVucNo,
                        TenDinhDang = s.PhongChieu.DinhDangChieu.TenDinhDang
                    })
                    .ToList()
            })
            .ToListAsync(cancellationToken);

        var cineMatchCandidates = nowShowing
            .Select(m =>
            {
                var matchedGenres = m.Genres.Where(g => prefGenreIds.Contains(g.MaTheLoaiNo)).Select(g => g.TenTheLoai).ToList();
                var matchedMood = prefMoodId.HasValue ? m.Moods.FirstOrDefault(x => x.MaTamTrangNo == prefMoodId.Value)?.TenTamTrang : null;
                var matchedGroup = prefGroupId.HasValue ? m.Groups.FirstOrDefault(x => x.MaQuyMoNo == prefGroupId.Value)?.TenQuyMo : null;

                var score = 75 + (int)Math.Round(m.DiemDanhGiaTB * 1.5m);
                score += matchedGenres.Count * 5;
                if (matchedMood is not null) score += 4;
                if (matchedGroup is not null) score += 3;
                score = Math.Clamp(score, 65, 99);

                var reasons = new List<string>();
                if (matchedGenres.Count > 0) reasons.Add($"Thể loại: {string.Join(", ", matchedGenres.Take(2))}");
                if (matchedMood is not null) reasons.Add($"Tâm trạng: {matchedMood}");
                if (matchedGroup is not null) reasons.Add(matchedGroup);

                var reasonText = reasons.Count > 0
                    ? "Khớp " + string.Join(" + ", reasons)
                    : $"Đánh giá {m.DiemDanhGiaTB:0.0} • {m.TyLeKhuyenNghi}% khán giả khuyên xem";

                var areaShowtimes = selectedArea is not null
                    ? m.Showtimes.Where(s => s.MaKhuVucNo == selectedArea.MaKhuVuc).ToList()
                    : m.Showtimes;
                var effectiveShowtimes = areaShowtimes.Count > 0 ? areaShowtimes : m.Showtimes;

                var minPrice = effectiveShowtimes.Count > 0
                    ? effectiveShowtimes.Min(s => (decimal?)s.GiaVeCoBan)
                    : null;

                var format = effectiveShowtimes.FirstOrDefault()?.TenDinhDang ?? m.NgonNguChinh;

                return new
                {
                    Score = score,
                    m.DiemDanhGiaTB,
                    Dto = new HomeCineMatchMovieDto
                    {
                        MaPhim = m.MaPhim,
                        TenPhim = m.TenPhim,
                        MoTaGoiY = reasonText,
                        DiemKhopPhanTram = score,
                        DiemDanhGiaTB = m.DiemDanhGiaTB,
                        ThoiLuongPhut = m.ThoiLuongPhut,
                        DinhDangNoiBat = format,
                        GiaThapNhat = minPrice,
                        PhanLoaiTuoi = m.PhanLoaiTuoi,
                        DuongDanPoster = m.DuongDanPoster
                    }
                };
            })
            .OrderByDescending(x => x.Score)
            .ThenByDescending(x => x.DiemDanhGiaTB)
            .Take(3)
            .Select((x, index) =>
            {
                x.Dto.NoiBat = index == 0;
                return x.Dto;
            })
            .ToList();

        var hotMovies = nowShowing
            .OrderByDescending(m => m.DiemDanhGiaTB)
            .ThenByDescending(m => m.TyLeKhuyenNghi)
            .Select(m => new HomeHotMovieDto
            {
                MaPhim = m.MaPhim,
                TenPhim = m.TenPhim,
                TheLoais = m.Genres.Select(g => g.TenTheLoai).ToList(),
                ThoiLuongPhut = m.ThoiLuongPhut,
                DiemDanhGiaTB = m.DiemDanhGiaTB,
                PhanLoaiTuoi = m.PhanLoaiTuoi,
                DuongDanPoster = m.DuongDanPoster
            })
            .ToList();

        var upcomingMovies = await _db.Phims
            .AsNoTracking()
            .Where(p => p.TrangThaiChieu == "SAP_CHIEU")
            .OrderBy(p => p.NgayKhoiChieu)
            .Select(p => new HomeUpcomingMovieDto
            {
                MaPhim = p.MaPhim,
                TenPhim = p.TenPhim,
                TheLoais = p.PhimTheLoais.Select(pt => pt.TheLoai.TenTheLoai).ToList(),
                NgayKhoiChieu = p.NgayKhoiChieu,
                DuongDanPoster = p.DuongDanPoster,
                DaBatNhacNho = remindedMovieIds.Contains(p.MaPhim)
            })
            .ToListAsync(cancellationToken);

        return new HomeResponseDto
        {
            SelectedKhuVucId = selectedArea?.MaKhuVuc,
            SelectedKhuVucTen = selectedArea?.TenKhuVuc ?? "TP. Hồ Chí Minh",
            Areas = areas,
            UnreadNotificationCount = unreadCount,
            CineMatchMovies = cineMatchCandidates,
            HotMovies = hotMovies,
            UpcomingMovies = upcomingMovies
        };
    }

    public async Task<(bool MovieExists, ReminderStatusDto? Status)> SetReminderAsync(
        int userId,
        int movieId,
        bool turnOn,
        CancellationToken cancellationToken = default)
    {
        var movieExists = await _db.Phims.AnyAsync(p => p.MaPhim == movieId, cancellationToken);
        if (!movieExists)
        {
            return (false, null);
        }

        var existing = await _db.NhacNhoPhims
            .FirstOrDefaultAsync(n => n.MaNguoiDungNo == userId && n.MaPhimNo == movieId, cancellationToken);

        if (turnOn && existing is null)
        {
            _db.NhacNhoPhims.Add(new NhacNhoPhim
            {
                MaNguoiDungNo = userId,
                MaPhimNo = movieId,
                NgayBatNhacNho = DateTime.Now
            });
            await _db.SaveChangesAsync(cancellationToken);
        }
        else if (!turnOn && existing is not null)
        {
            _db.NhacNhoPhims.Remove(existing);
            await _db.SaveChangesAsync(cancellationToken);
        }

        return (true, new ReminderStatusDto
        {
            MaPhim = movieId,
            DaBatNhacNho = turnOn
        });
    }
}
