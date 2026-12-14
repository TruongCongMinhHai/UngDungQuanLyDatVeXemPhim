using CineNow.WebAPI.Data;
using CineNow.WebAPI.DTOs.CineMatch;
using CineNow.WebAPI.Models;
using Microsoft.EntityFrameworkCore;

namespace CineNow.WebAPI.Services;

public class CineMatchService
{
    private readonly CineNowDbContext _db;

    public CineMatchService(CineNowDbContext db)
    {
        _db = db;
    }

    public async Task<CineMatchPreferencesDto> GetPreferencesAsync(
        int userId,
        CancellationToken cancellationToken = default)
    {
        var profile = await _db.HoSoSoThiches
            .AsNoTracking()
            .Include(h => h.TamTrang)
            .Include(h => h.QuyMoNhom)
            .FirstOrDefaultAsync(h => h.MaNguoiDungNo == userId, cancellationToken);

        var genreCodes = await _db.SoThichTheLoais
            .AsNoTracking()
            .Where(s => s.MaNguoiDungNo == userId)
            .OrderBy(s => s.MaTheLoaiNo)
            .Select(s => s.TheLoai.MaCodeTheLoai)
            .Take(3)
            .ToListAsync(cancellationToken);

        var moodCode = profile?.TamTrang?.MaCodeTamTrang;
        var groupCode = profile?.QuyMoNhom?.MaCodeQuyMo;
        var hasSaved = genreCodes.Count > 0 && !string.IsNullOrWhiteSpace(moodCode) && !string.IsNullOrWhiteSpace(groupCode);

        return new CineMatchPreferencesDto
        {
            HasSaved = hasSaved,
            GenreCodes = genreCodes,
            MoodCode = moodCode,
            GroupCode = groupCode
        };
    }

    public async Task<(bool Ok, string? Error, CineMatchPreferencesDto? Data)> SavePreferencesAsync(
        int userId,
        SaveCineMatchPreferencesRequest request,
        CancellationToken cancellationToken = default)
    {
        var cleanGenreCodes = request.GenreCodes
            .Select(c => c.Trim().ToLowerInvariant())
            .Where(c => !string.IsNullOrEmpty(c))
            .Distinct()
            .Take(3)
            .ToList();

        if (cleanGenreCodes.Count == 0)
        {
            return (false, "Vui lòng chọn ít nhất 1 thể loại.", null);
        }

        var moodCode = request.MoodCode.Trim().ToLowerInvariant();
        var groupCode = request.GroupCode.Trim().ToLowerInvariant();

        var genres = await _db.TheLoais
            .AsNoTracking()
            .Where(t => cleanGenreCodes.Contains(t.MaCodeTheLoai))
            .ToListAsync(cancellationToken);

        var mood = await _db.TamTrangs
            .AsNoTracking()
            .FirstOrDefaultAsync(t => t.MaCodeTamTrang == moodCode, cancellationToken);

        var group = await _db.QuyMoNhoms
            .AsNoTracking()
            .FirstOrDefaultAsync(q => q.MaCodeQuyMo == groupCode, cancellationToken);

        if (genres.Count == 0 || mood is null || group is null)
        {
            return (false, "Mã thể loại, tâm trạng hoặc quy mô nhóm không hợp lệ.", null);
        }

        await using var tx = await _db.Database.BeginTransactionAsync(cancellationToken);

        var profile = await _db.HoSoSoThiches
            .FirstOrDefaultAsync(h => h.MaNguoiDungNo == userId, cancellationToken);

        if (profile is null)
        {
            _db.HoSoSoThiches.Add(new HoSoSoThich
            {
                MaNguoiDungNo = userId,
                MaTamTrangNo = mood.MaTamTrang,
                MaQuyMoNo = group.MaQuyMo,
                NgayCapNhat = DateTime.Now
            });
        }
        else
        {
            profile.MaTamTrangNo = mood.MaTamTrang;
            profile.MaQuyMoNo = group.MaQuyMo;
            profile.NgayCapNhat = DateTime.Now;
        }

        var oldGenres = await _db.SoThichTheLoais
            .Where(s => s.MaNguoiDungNo == userId)
            .ToListAsync(cancellationToken);

        if (oldGenres.Count > 0)
        {
            _db.SoThichTheLoais.RemoveRange(oldGenres);
            await _db.SaveChangesAsync(cancellationToken);
        }

        var now = DateTime.Now;
        foreach (var genre in genres)
        {
            _db.SoThichTheLoais.Add(new SoThichTheLoai
            {
                MaNguoiDungNo = userId,
                MaTheLoaiNo = genre.MaTheLoai,
                NgayChon = now
            });
        }

        await _db.SaveChangesAsync(cancellationToken);
        await tx.CommitAsync(cancellationToken);

        return (true, null, new CineMatchPreferencesDto
        {
            HasSaved = true,
            GenreCodes = genres.Select(g => g.MaCodeTheLoai).ToList(),
            MoodCode = mood.MaCodeTamTrang,
            GroupCode = group.MaCodeQuyMo
        });
    }

    public async Task<CineMatchRecommendResponseDto> RecommendAsync(
        CineMatchRecommendRequest request,
        CancellationToken cancellationToken = default)
    {
        var genreCodes = request.GenreCodes
            .Select(c => c.Trim().ToLowerInvariant())
            .Where(c => !string.IsNullOrEmpty(c))
            .Distinct()
            .ToHashSet();

        if (genreCodes.Count == 0)
        {
            genreCodes.Add("scifi");
            genreCodes.Add("action");
        }

        var moodCode = string.IsNullOrWhiteSpace(request.MoodCode)
            ? "excited"
            : request.MoodCode.Trim().ToLowerInvariant();

        var groupCode = string.IsNullOrWhiteSpace(request.GroupCode)
            ? "friends"
            : request.GroupCode.Trim().ToLowerInvariant();

        var allGenres = await _db.TheLoais.AsNoTracking().ToListAsync(cancellationToken);
        var moodEntity = await _db.TamTrangs.AsNoTracking().FirstOrDefaultAsync(t => t.MaCodeTamTrang == moodCode, cancellationToken);
        var groupEntity = await _db.QuyMoNhoms.AsNoTracking().FirstOrDefaultAsync(q => q.MaCodeQuyMo == groupCode, cancellationToken);

        var movies = await _db.Phims
            .AsNoTracking()
            .AsSplitQuery()
            .Where(p => p.TrangThaiChieu != "NGUNG_CHIEU")
            .Select(p => new
            {
                p.MaPhim,
                p.TenPhim,
                p.TenGoc,
                p.PhanLoaiTuoi,
                p.ThoiLuongPhut,
                p.DiemDanhGiaTB,
                p.TyLeKhuyenNghi,
                p.DuongDanPoster,
                Genres = p.PhimTheLoais.Select(pt => new { pt.TheLoai.MaCodeTheLoai, pt.TheLoai.TenTheLoai }).ToList(),
                Moods = p.PhimTamTrangs.Select(pm => new { pm.TamTrang.MaCodeTamTrang, pm.TamTrang.TenTamTrang }).ToList(),
                Groups = p.PhimQuyMoNhoms.Select(pq => new { pq.QuyMoNhom.MaCodeQuyMo, pq.QuyMoNhom.TenQuyMo }).ToList()
            })
            .ToListAsync(cancellationToken);

        var genreNameMap = allGenres.ToDictionary(g => g.MaCodeTheLoai, g => g.TenTheLoai);

        var missingGenres = genreCodes
            .Where(code => !movies.Any(m => m.Genres.Any(g => g.MaCodeTheLoai == code)))
            .Select(code => genreNameMap.GetValueOrDefault(code, code))
            .ToList();

        var summaryParts = new List<string>();
        var selectedGenreNames = genreCodes.Select(c => genreNameMap.GetValueOrDefault(c, c)).Take(2).ToList();
        if (selectedGenreNames.Count > 0) summaryParts.Add(string.Join(", ", selectedGenreNames));
        if (moodEntity is not null) summaryParts.Add(moodEntity.TenTamTrang);
        if (groupEntity is not null) summaryParts.Add(groupEntity.TenQuyMo);

        var scored = movies.Select(m =>
        {
            var matchedGenres = m.Genres.Where(g => genreCodes.Contains(g.MaCodeTheLoai)).Select(g => g.TenTheLoai).ToList();
            var genreRatio = genreCodes.Count > 0 ? (double)matchedGenres.Count / genreCodes.Count : 0.0;
            var moodMatched = m.Moods.Any(x => x.MaCodeTamTrang == moodCode);
            var groupMatched = m.Groups.Any(x => x.MaCodeQuyMo == groupCode);

            var rawScore = 0.50 * genreRatio + 0.30 * (moodMatched ? 1.0 : 0.0) + 0.20 * (groupMatched ? 1.0 : 0.0);
            var percent = Math.Clamp(60 + (int)Math.Round(rawScore * 35.0), 60, 99);

            var reasons = new List<CineMatchReasonDto>();
            if (matchedGenres.Count > 0)
            {
                reasons.Add(new CineMatchReasonDto
                {
                    Title = "Khớp thể loại yêu thích",
                    Detail = $"Thuộc thể loại {string.Join(", ", matchedGenres)} bạn đã chọn."
                });
            }
            if (moodMatched && moodEntity is not null)
            {
                reasons.Add(new CineMatchReasonDto
                {
                    Title = "Phù hợp tâm trạng hôm nay",
                    Detail = $"Mang không khí {moodEntity.TenTamTrang.ToLowerInvariant()}."
                });
            }
            if (groupMatched && groupEntity is not null)
            {
                reasons.Add(new CineMatchReasonDto
                {
                    Title = $"Lý tưởng cho {groupEntity.TenQuyMo.ToLowerInvariant()}",
                    Detail = $"Rất phù hợp để xem cùng {groupEntity.TenQuyMo.ToLowerInvariant()}."
                });
            }
            reasons.Add(new CineMatchReasonDto
            {
                Title = $"Đánh giá {m.DiemDanhGiaTB:0.0}/10",
                Detail = m.TyLeKhuyenNghi > 0
                    ? $"{m.TyLeKhuyenNghi}% khán giả đề xuất nên xem tại rạp."
                    : "Phim nổi bật đang có lịch chiếu trên hệ thống CineNow."
            });

            var tag = matchedGenres.Count > 0
                ? $"Khớp {matchedGenres.First()}"
                : (moodMatched && moodEntity is not null ? moodEntity.TenTamTrang : "Đánh giá cao");

            return new CineMatchMovieResultDto
            {
                MaPhim = m.MaPhim,
                TenPhim = m.TenPhim,
                TenGoc = m.TenGoc,
                PhanLoaiTuoi = m.PhanLoaiTuoi,
                ThoiLuongPhut = m.ThoiLuongPhut,
                DiemDanhGiaTB = m.DiemDanhGiaTB,
                DuongDanPoster = m.DuongDanPoster,
                TheLoaiHienThi = string.Join(", ", m.Genres.Select(g => g.TenTheLoai)),
                Tag = tag,
                Percent = percent,
                Reasons = reasons.Take(3).ToList()
            };
        })
        .OrderByDescending(r => r.Percent)
        .ThenByDescending(r => r.DiemDanhGiaTB)
        .ToList();

        return new CineMatchRecommendResponseDto
        {
            Summary = string.Join(" • ", summaryParts),
            GenreNotice = missingGenres.Count > 0
                ? $"Hiện chưa có phim thuộc thể loại: {string.Join(", ", missingGenres)}."
                : null,
            Results = scored
        };
    }
}